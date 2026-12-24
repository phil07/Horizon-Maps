package com.headunit.launcher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.CalendarTrips
import com.headunit.launcher.Clock
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.TravelTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings › Places and trips › Appointments: whether the calendar is read (Android asks when it's switched on). */
@Composable
internal fun CalendarGroup(engine: NavEngine) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = engine.prefs
    var allowed by remember { mutableStateOf(CalendarTrips.allowed(ctx)) }
    fun put(on: Boolean) {
        prefs.put(PreferenceKeys.CALENDAR, on)
        scope.launch(Dispatchers.IO) { CalendarTrips.check(ctx.applicationContext, prefs); CalendarTrips.refresh(ctx.applicationContext, prefs, engine.fix?.pos) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        allowed = ok
        if (ok) put(true) else engine.toast(Lang.t("Ohne Zugriff auf den Kalender geht das nicht. Du kannst ihn in den Android-Einstellungen der App erlauben.", "It needs access to the calendar. You can allow it in the app's Android settings."), 6000)
    }
    val on = allowed && prefs.b(PreferenceKeys.CALENDAR, false)
    val flip = { if (on) put(false) else if (allowed) put(true) else ask.launch(android.Manifest.permission.READ_CALENDAR) }
    SGroup(Lang.t("Termine", "Appointments"), footer = Lang.t("Der Kalender wird nur auf dem Gerät gelesen. Nur die Adresse eines Termins geht an die Ortssuche und für die Fahrzeit an TomTom.",
        "The calendar is only read on this device. Only an entry's address goes to the place search, and to TomTom for the driving time.")) {
        SItem(Lang.t("Termine als Ziel vorschlagen", "Suggest appointments as destinations"), Lang.t("Der nächste Termin mit Adresse steht bis zu 3 Stunden vorher auf der Karte, und ein Hinweis sagt dir, wann du losfahren solltest",
            "The next entry with an address is on the map up to 3 hours before, and a notification says when to leave"), onClick = { flip() }) { Switch(on, { flip() }) }
    }
}

/** Keeps the entry offered on the map fresh while the app is open. */
@Composable
internal fun CalendarPoll(engine: NavEngine) {
    val ctx = LocalContext.current.applicationContext
    LaunchedEffect(Unit) {
        while (true) {
            if (engine.appVisible && engine.route == null) try { withContext(Dispatchers.IO) { CalendarTrips.refresh(ctx, engine.prefs, engine.fix?.pos) } }
                catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { com.headunit.launcher.softFail(e) }
            delay(if (engine.fix == null) 5_000L else 60_000L)
        }
    }
}

/** On the map: the next appointment, how long the drive takes and when to leave. */
@Composable
internal fun EventCard(engine: NavEngine) {
    val t = CalendarTrips.next ?: return
    if (engine.route != null) return
    val c = LocalVw.current
    val late = t.leave <= System.currentTimeMillis()
    Row(Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, c.surface).padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PlaceBadge(Icons.Rounded.Event, c.accent, 38.dp, 21.dp, 0.18f)
        Column(Modifier.weight(1f)) {
            Text(Clock.hm(t.e.begin) + " · " + t.e.title.ifBlank { t.e.where }, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(TravelTime.text(t.drive) + " · " + if (late) Lang.t("jetzt losfahren", "leave now") else Lang.t("um ${Clock.hm(t.leave)} losfahren", "leave at ${Clock.hm(t.leave)}"),
                color = if (late) Warn else c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ImmPill(L.t("Go"), { engine.goTo(com.headunit.launcher.Place(t.e.title.ifBlank { t.e.where }, t.e.where, t.place.pos)); CalendarTrips.hide() }, filled = true)
        Box(Modifier.size(40.dp).clip(CircleShape).clickable { CalendarTrips.hide() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, L.t("Close"), tint = c.sub, modifier = Modifier.size(20.dp)) }
    }
}
