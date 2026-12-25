package com.headunit.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.headunit.launcher.Clock
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.PlacesSync
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.softFail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings › Places & trips: the saved places on several devices, through a WebDAV folder of your own ([PlacesSync]). */
@Composable
internal fun PlacesSyncGroup(prefs: Prefs) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }; var said by remember { mutableStateOf("") }
    SGroup(Lang.t("Orte auf mehreren Geräten", "Places on several devices"), footer = Lang.t("Zuhause, Arbeit, eigene Orte und Favoriten liegen als eine Datei in deinem eigenen Speicher. Die App gleicht sie beim Öffnen und beim Verlassen ab.",
        "Home, Work, your places and favourites are kept as one file in your own storage. The app brings them together when it's opened and when it's left.")) {
        SFieldItem(Lang.t("Adresse des Speichers", "Address of the storage"), prefs.s(PreferenceKeys.SYNC_URL, ""),
            Lang.t("Nextcloud: die Adresse aus dem Browser. Sonst die WebDAV-Adresse eines Ordners, den es schon gibt", "Nextcloud: the address from the browser. Otherwise the WebDAV address of a folder that is there already"), placeholder = "https://cloud.example.com") { prefs.put(PreferenceKeys.SYNC_URL, it.trim()) }
        SFieldItem(Lang.t("Benutzername", "User name"), prefs.s(PreferenceKeys.SYNC_USER, "")) { prefs.put(PreferenceKeys.SYNC_USER, it.trim()) }
        SFieldItem(Lang.t("App-Passwort", "App password"), prefs.s(PreferenceKeys.SYNC_PASS, ""),
            Lang.t("In Nextcloud unter Einstellungen > Sicherheit anlegen, nicht dein normales Passwort nehmen", "Make one in Nextcloud under Settings > Security, rather than using your usual password"), password = true) { prefs.put(PreferenceKeys.SYNC_PASS, it.trim()) }
        val on = PlacesSync.configured(prefs)
        val last = remember(said, on) { PlacesSync.lastAt(ctx, prefs) }
        if (on) SItem(Lang.t("Abgleichen", "Bring together"), said.ifBlank { if (last > 0) Lang.t("Zuletzt ", "Last ") + Clock.format("EEE d MMM, ").format(java.util.Date(last)) else Lang.t("Noch nicht abgeglichen", "Not done yet") }) {
            SButton(if (busy) Lang.t("Läuft …", "Running …") else Lang.t("Jetzt", "Now"), primary = true) {
                if (!busy) {
                    busy = true
                    scope.launch {
                        said = withContext(Dispatchers.IO) {
                            try { val n = PlacesSync.run(ctx.applicationContext, prefs); Lang.t("Fertig, $n Orte", "Done, $n places") }
                            catch (e: PlacesSync.Failed) { e.message.orEmpty() }
                            catch (e: Exception) { softFail(e); Lang.t("Der Speicher ist nicht erreichbar", "Can't reach the storage") }
                        }
                        busy = false
                    }
                }
            }
            SButton(L.t("Turn off"), danger = true) { prefs.put(PreferenceKeys.SYNC_PASS, ""); PlacesSync.forget(ctx); said = "" }
        }
    }
}

/** Settings › Routes: the roads shut off by yourself. */
@Composable
internal fun RoadBlocksGroup(engine: com.headunit.launcher.NavEngine) {
    val prefs = engine.prefs
    val raw = prefs.s(PreferenceKeys.ROAD_BLOCKS, "")
    val list = remember(raw) { com.headunit.launcher.RoadBlocks.active(prefs) }
    SGroup(Lang.t("Gesperrte Straßen", "Roads you shut off"), footer = Lang.t("Halte auf der Karte auf eine Straße und tippe auf „Straße sperren“. Deine Routen führen dann nicht mehr darüber.",
        "Hold on a road on the map and tap \"Shut the road off\". Your routes then no longer go over it.")) {
        if (list.isEmpty()) SNote(Lang.t("Keine", "None"))
        for (b in list) SItem(b.name.ifBlank { String.format(java.util.Locale.getDefault(), "%.4f, %.4f", b.pos.lat, b.pos.lon) },
            if (b.until == 0L) Lang.t("Dauerhaft", "For good") else Lang.t("Bis ", "Until ") + java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, L.locale).format(java.util.Date(b.until))) {
            SButton(Lang.t("Aufheben", "Open again")) { com.headunit.launcher.RoadBlocks.remove(prefs, b); engine.blocksChanged() }
        }
    }
}
