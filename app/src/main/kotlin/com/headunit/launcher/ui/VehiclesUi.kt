package com.headunit.launcher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.CarBluetooth
import com.headunit.launcher.Lang
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.VehicleProfiles

/** Settings › Routes & vehicle › Your cars: each keeps its own settings, and is picked here or by its Bluetooth. */
@Composable
internal fun VehiclesGroup(prefs: Prefs) {
    val ctx = LocalContext.current
    val cars = VehicleProfiles.cars(prefs)
    val active = VehicleProfiles.activeId(prefs)
    SGroup(Lang.t("Deine Autos", "Your cars"), footer = Lang.t("Jedes Auto behält Kraftstoff, Fahrzeugmaße, Elektroauto-Daten, Akku-Widget, die gelernten Werte und die Anzeige in Android Auto (Größen, Kartenpositionen, Tag und Nacht) für sich.",
        "Each car keeps its own fuel, vehicle size, electric car data, battery widget, learned values and Android Auto display (sizes, card positions, day and night).")) {
        var allowed by remember { mutableStateOf(CarBluetooth.allowed(ctx)) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it; if (it) prefs.put(PreferenceKeys.PARK_BLUETOOTH, true) }
        val on = allowed && prefs.b(PreferenceKeys.PARK_BLUETOOTH, true)
        val flip = { if (!on && !allowed) CarBluetooth.PERMISSION?.let { ask.launch(it) } else prefs.put(PreferenceKeys.PARK_BLUETOOTH, !on) }
        SItem(Lang.t("Autos über Bluetooth erkennen", "Recognise cars by Bluetooth"),
            Lang.t("Wählt beim Verbinden das Auto und merkt sich beim Trennen, wo du geparkt hast", "Picks the car when it connects, and remembers where you parked when it disconnects"),
            onClick = { flip() }) { Switch(on, { flip() }) }
        if (cars.isEmpty()) SNote(Lang.t("Noch kein Auto angelegt: Die Einstellungen gelten für alle.", "No cars yet: the settings are for all of them."))
        for (car in cars) {
            val used = car.id == active
            SItem(car.name, (if (used) Lang.t("In Benutzung", "In use") else Lang.t("Antippen zum Wechseln", "Tap to switch")) +
                (if (car.bt.isNotEmpty()) Lang.t(" · mit Bluetooth", " · with Bluetooth") else ""), onClick = { VehicleProfiles.switchTo(prefs, car.id) }) {
                if (!used || cars.size == 1) SButton(Lang.t("Löschen", "Delete"), danger = true) { VehicleProfiles.delete(ctx, prefs, car.id) }
            }
            if (used) SFieldItem(Lang.t("Name", "Name"), car.name) { VehicleProfiles.rename(prefs, car.id, it) }
        }
        SItem(Lang.t("Auto hinzufügen", "Add a car"), if (cars.isEmpty()) Lang.t("Mit den Einstellungen von jetzt", "With the settings as they are now")
            else Lang.t("Danach Kraftstoff, Maße und Akku-Widget für das neue Auto einstellen", "Then set the fuel, size and battery widget for the new car")) {
            SButton(Lang.t("Hinzufügen", "Add"), primary = true) { VehicleProfiles.create(prefs, "", null) }
        }
    }
}

/** "Which car is this?" for a car's Bluetooth device that isn't known yet; on the car screen ([car]) it goes away by itself after a minute. */
@Composable
internal fun WhichCarCard(prefs: Prefs, car: Boolean, modifier: Modifier = Modifier) {
    val (addr, name) = VehicleProfiles.pending(prefs) ?: return
    var shown by remember(addr) { mutableStateOf(true) }
    LaunchedEffect(addr, car) { if (car) { kotlinx.coroutines.delay(60_000); shown = false } }
    if (!shown) return
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.widthIn(max = 480.dp).clip(shape).background(Color(0xFF121922)).border(1.dp, Color(0xFF2A3440), shape).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(Lang.t("Welches Auto ist das?", "Which car is this?"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(Lang.t("„$name“ hat sich über Bluetooth verbunden. Beim nächsten Mal wählt die App das Auto von selbst.", "\"$name\" has connected by Bluetooth. Next time the app picks the car by itself."),
            color = Color(0xFFC9D3DE), fontSize = 15.sp, lineHeight = 20.sp)
        @Composable fun answer(id: String, text: String, main: Boolean, act: () -> Unit) {
            val s = RoundedCornerShape(16.dp)
            Box(Modifier.fillMaxWidth().height(if (car) 56.dp else 50.dp).clip(s).background(if (main) Color(0xFF4DA3FF) else Color(0xFF243140))
                .then(if (car) Modifier.carTap("which-$id", act) else Modifier.clickable(onClick = act)), contentAlignment = Alignment.Center) {
                Text(text, color = if (main) Color(0xFF06121F) else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 12.dp))
            }
        }
        // (a few at most, so the card fits a small car screen; the others are in Settings)
        for (c in VehicleProfiles.cars(prefs).take(if (car) 2 else 6)) answer(c.id, c.name, true) { VehicleProfiles.answerCar(prefs, c.id) }
        answer("new", Lang.t("Neues Auto", "A new car"), VehicleProfiles.cars(prefs).isEmpty()) { VehicleProfiles.answerCar(prefs, null) }
        answer("later", Lang.t("Nicht jetzt", "Not now"), false) { VehicleProfiles.answerLater(prefs) }
        answer("never", Lang.t("Nicht mein Auto, nicht mehr fragen", "Not my car, don't ask again"), false) { VehicleProfiles.answerNever(prefs) }
    }
}
