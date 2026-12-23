package com.headunit.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.SatTileCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Settings › Map look › Satellite photos: where they come from, the roads over them, and the ones kept on the phone. */
@Composable
internal fun SatelliteGroup(prefs: Prefs) {
    val names = listOf("auto" to L.t("Auto"), "landesamt" to Lang.t("Landesämter", "State surveys"), "tomtom" to "TomTom", "esri" to "Esri", "maptiler" to "MapTiler", "eox" to "EOX")
    val keys = mapOf("tomtom" to PreferenceKeys.API_KEY, "esri" to PreferenceKeys.ESRI_KEY, "maptiler" to PreferenceKeys.MAPTILER_KEY)
    val picked = prefs.s(PreferenceKeys.SAT_SOURCE, "auto").let { p -> if (names.any { it.first == p }) p else "auto" }
    SGroup(L.t("Satellite photos"), footer = Lang.t("Auto nimmt die Quelle, für die du einen Schlüssel hast (TomTom, Esri, MapTiler). Ohne Schlüssel kommen die kostenlosen Bilder von EOX, in Deutschland darüber die scharfen Luftbilder der Landesämter. Diese brauchen viel Datenvolumen.",
        "Auto uses the source you have a key for (TomTom, Esri, MapTiler). Without a key you get EOX's free photos, and in Germany the state surveying offices' sharp aerial photos over them. Those use a lot of data.")) {
        SChoice(Lang.t("Bildquelle", "Photo source"), names, picked,
            Lang.t("Landesämter: amtliche Luftbilder, nur Deutschland", "State surveys: official aerial photos, Germany only"), wrap = true) { prefs.put(PreferenceKeys.SAT_SOURCE, it) }
        if (keys[picked]?.let { prefs.s(it, "").isBlank() } == true)
            SNote(Lang.t("Dafür fehlt der Schlüssel (Einstellungen › Schlüssel und Konten). Bis dahin zeigt die Karte die Bilder von EOX.", "This needs a key (Settings › Keys & accounts). Until then the map shows EOX's photos."))
        SChoice(Lang.t("Straßen über dem Luftbild", "Roads over the photos"), listOf("subtle" to Lang.t("Dezent", "Subtle"), "normal" to Lang.t("Normal", "Normal"), "strong" to Lang.t("Kräftig", "Strong")),
            prefs.s(PreferenceKeys.SAT_HYBRID, "normal")) { prefs.put(PreferenceKeys.SAT_HYBRID, it) }
        SChoice(Lang.t("Luftbilder der Route vorab laden", "Download a route's photos ahead"), listOf("wifi" to Lang.t("Nur WLAN", "Wi-Fi only"), "always" to Lang.t("Immer", "Always"), "off" to Lang.t("Aus", "Off")),
            prefs.s(PreferenceKeys.SAT_PREFETCH, "wifi"), Lang.t("Für Funklöcher unterwegs, bei eingeschaltetem Satellit. Nur Bilder der Landesämter und von EOX", "For dead spots on the way, with Satellite on. State survey and EOX photos only")) { prefs.put(PreferenceKeys.SAT_PREFETCH, it) }
        StoredPhotosItem()
    }
}

/** The photo store's size, a route being fetched ahead, and a button to empty it. */
@Composable
private fun StoredPhotosItem() {
    val ctx = LocalContext.current
    var mb by remember { mutableStateOf<Long?>(null) }
    var route by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        while (true) {
            mb = withContext(Dispatchers.IO) { SatTileCache.sizeBytes(ctx) } / 1_048_576
            val all = SatTileCache.prefetchTotal
            route = if (all > 0) Lang.t(" · Route: ${SatTileCache.prefetchDone} von $all", " · Route: ${SatTileCache.prefetchDone} of $all") else ""
            delay(2000)
        }
    }
    SItem(Lang.t("Gespeicherte Luftbilder", "Stored satellite photos"), (mb?.let { Lang.t("$it MB von höchstens ${SatTileCache.MAX_BYTES / 1_048_576} MB", "$it MB of at most ${SatTileCache.MAX_BYTES / 1_048_576} MB") } ?: "…") + route) {
        SButton(Lang.t("Leeren", "Clear"), danger = true) { SatTileCache.clear(ctx); mb = 0 }
    }
}

/** Settings › Keys & accounts: the keys for sharper satellite photos. */
@Composable
internal fun SatelliteKeysGroup(prefs: Prefs) {
    SGroup(L.t("Satellite photos")) {
        SFieldItem(Lang.t("Esri API-Schlüssel", "Esri API key"), prefs.s(PreferenceKeys.ESRI_KEY, ""),
            Lang.t("Freiwillig, für scharfe Satellitenbilder. Von location.arcgis.com, mit Zugriff auf Basemaps", "Optional, for sharp satellite photos. From location.arcgis.com, with access to basemaps"),
            placeholder = L.t("Paste a key")) { prefs.put(PreferenceKeys.ESRI_KEY, it.trim()) }
        SFieldItem(Lang.t("MapTiler API-Schlüssel", "MapTiler API key"), prefs.s(PreferenceKeys.MAPTILER_KEY, ""),
            Lang.t("Freiwillig, für scharfe Satellitenbilder. Von cloud.maptiler.com", "Optional, for sharp satellite photos. From cloud.maptiler.com"),
            placeholder = L.t("Paste a key")) { prefs.put(PreferenceKeys.MAPTILER_KEY, it.trim()) }
    }
}
