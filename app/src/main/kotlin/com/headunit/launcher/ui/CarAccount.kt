package com.headunit.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.headunit.launcher.BmwCloud
import com.headunit.launcher.CarCloud
import com.headunit.launcher.CarMaker
import com.headunit.launcher.Lang
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.VehicleProfiles

/** Settings › Fuel › Your electric car: the battery level from the maker's account, with the driver's own sign-in and keys (CarCloud.kt). */
@Composable
internal fun CarAccountItems(prefs: Prefs) {
    val ctx = LocalContext.current
    val m = CarMaker.of(prefs)
    SChoice(Lang.t("Hersteller-Konto", "Car maker's account"),
        listOf("none" to Lang.t("Aus", "Off")) + CarMaker.entries.map { it.id to it.label }, m?.id ?: "none",
        Lang.t("Akkustand vom Server des Herstellers, wenn ihn weder Widget noch Auto liefern. Smartcar geht mit vielen Marken und ist für ein Auto kostenlos",
            "The battery level from the maker's server, when neither the widget nor the car gives it. Smartcar works with many brands and is free for one car")) { id ->
        CarCloud.choose(prefs, CarMaker.entries.firstOrNull { it.id == id })
    }
    if (m == null) return
    SNote(when (m) {
        CarMaker.BMW -> Lang.t("So geht's: auf bmw-cardata.bmwgroup.com CarData aktivieren, einen Client erstellen, die CarData API dafür freigeben und die Client-ID hier einfügen.",
            "How to: turn on CarData at bmw-cardata.bmwgroup.com, create a client, allow it the CarData API and paste the client ID here.")
        CarMaker.VOLVO -> Lang.t("So geht's: auf developer.volvocars.com eine Anwendung mit Energy API, Connected Vehicle API und der Redirect-URI ${CarCloud.REDIRECT} anlegen und die Schlüssel hier einfügen.",
            "How to: at developer.volvocars.com, create an application with the Energy API, the Connected Vehicle API and the redirect URI ${CarCloud.REDIRECT}, and paste its keys here.")
        CarMaker.SMARTCAR -> Lang.t("So geht's: auf dashboard.smartcar.com eine Anwendung mit der Redirect-URI ${CarCloud.REDIRECT} anlegen und die Schlüssel hier einfügen.",
            "How to: at dashboard.smartcar.com, create an application with the redirect URI ${CarCloud.REDIRECT}, and paste its keys here.")
    })
    @Composable fun key(title: String, name: String, hidden: Boolean = true) =
        SFieldItem(title, prefs.s(name, ""), placeholder = Lang.t("Aus dem Entwicklerportal", "From the developer portal"), password = hidden) { prefs.put(name, it.trim()) }
    key(Lang.t("Client-ID", "Client ID"), PreferenceKeys.CLOUD_ID, hidden = false)
    if (m.needsSecret) key(Lang.t("Client-Secret", "Client secret"), PreferenceKeys.CLOUD_SECRET)
    if (m.needsVcc) key(Lang.t("VCC-API-Schlüssel", "VCC API key"), PreferenceKeys.CLOUD_VCC)
    SChoice(Lang.t("Abrufen alle", "Ask every"), listOf(5, 10, 20, 30, 60).map { it.toString() to "$it min" }, CarCloud.everyMin(prefs).toString(),
        Lang.t("Nur solange die App offen ist, eine Route läuft oder Android Auto verbunden ist", "Only while the app is open, a route is running or Android Auto is connected") +
            if (m == CarMaker.BMW) Lang.t(". BMW erlaubt 50 Abrufe am Tag, heute: ${BmwCloud.callsToday(prefs)}", ". BMW allows 50 calls a day, today: ${BmwCloud.callsToday(prefs)}") else "") {
        prefs.put(PreferenceKeys.CLOUD_RATE + m.id, it)
    }
    val signed = CarCloud.signedIn(prefs)
    if (signed && !VehicleProfiles.cloudIsHere(prefs)) SNote(Lang.t("Das Konto gehört zu „${VehicleProfiles.cloudCarName(prefs)}“ und wird für dieses Auto nicht abgefragt.",
        "The account belongs to \"${VehicleProfiles.cloudCarName(prefs)}\" and isn't asked for this car."))
    SItem(Lang.t("Anmeldung", "Sign-in"), CarCloud.status.ifBlank { if (signed) Lang.t("Angemeldet", "Signed in") else Lang.t("Nicht angemeldet", "Not signed in") })
    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (signed) {
            SButton(Lang.t("Abrufen", "Ask now"), primary = true) { CarCloud.refreshNow(prefs) }
            SButton(Lang.t("Abmelden", "Sign out"), danger = true) { CarCloud.signOut(prefs) }
        } else SButton(Lang.t("Anmelden", "Sign in"), primary = true) { CarCloud.signIn(ctx, prefs) }
    }
}
