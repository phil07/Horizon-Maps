package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Tour
import com.headunit.launcher.TourWish
import com.headunit.launcher.Vehicle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Asks for a round trip: how long or how far, which way and over what roads. Picking one of those found shows it on the map. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TourDialog(engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    val scope = rememberCoroutineScope()
    val unit = if (engine.imperial) 1609.344 else 1000.0
    var byTime by remember { mutableStateOf(true) }
    var hours by remember { mutableStateOf(2.0) }
    var dist by remember { mutableStateOf(100) }
    var dir by remember { mutableStateOf<Int?>(null) }
    var curvy by remember { mutableStateOf(Vehicle.isMotorbike(engine.prefs)) }
    var tours by remember { mutableStateOf<List<Tour>?>(null) }
    var note by remember { mutableStateOf("") }
    var job by remember { mutableStateOf<Job?>(null) }
    val busy = job != null
    fun changed() { job?.cancel(); job = null; tours = null; note = "" }
    fun find() {
        changed()
        job = scope.launch {
            try {
                val l = engine.findTours(TourWish(if (byTime) hours * 3600 else null, if (byTime) null else dist * unit, dir, curvy))
                tours = l
                if (l.isEmpty()) note = when {
                    engine.startFrom == null && engine.fix == null -> L.t("Waiting for GPS")
                    !engine.canPlan() -> L.t("To plan routes, add a free TomTom key in Settings, or download the offline pack")
                    else -> Lang.t("Keine passende Rundtour gefunden. Versuche es mit einer anderen Richtung oder Länge.", "No round trip like that found. Try another direction or length.")
                }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { note = L.t("Route failed: {0}", L.t(e.message ?: "")) }
            job = null
        }
    }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LookDialogTitle(Lang.t("Rundtour", "Round trip"), Icons.Rounded.Route)
            Text(Lang.t("Eine Strecke, die wieder am Start endet", "A drive that ends where it starts"), color = c.sub, fontSize = 14.sp)
            @Composable fun <T> choices(list: List<Pair<T, String>>, now: T, pick: (T) -> Unit) =
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { for ((v, label) in list) Pill(label, v == now, { if (v != now) { pick(v); changed() } }) }
            choices(listOf(true to Lang.t("Nach Dauer", "By time"), false to Lang.t("Nach Strecke", "By distance")), byTime) { byTime = it }
            if (byTime) choices(listOf(1.0, 1.5, 2.0, 3.0, 4.0).map { it to (if (it % 1.0 == 0.0) it.toInt().toString() else String.format(java.util.Locale.getDefault(), "%.1f", it)) + Lang.t(" Std.", " h") }, hours) { hours = it }
            else choices(listOf(30, 50, 75, 100, 150, 200, 300).map { it to "$it " + if (engine.imperial) "mi" else "km" }, dist) { dist = it }
            Text(Lang.t("Richtung", "Direction"), color = c.sub, fontSize = 13.sp)
            choices(listOf<Pair<Int?, String>>(null to Lang.t("Egal", "Any")) + listOf(0, 45, 90, 135, 180, 225, 270, 315).map { it to (if (Lang.de) listOf("N", "NO", "O", "SO", "S", "SW", "W", "NW") else listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW"))[it / 45] }, dir) { dir = it }
            Text(Lang.t("Straßen", "Roads"), color = c.sub, fontSize = 13.sp)
            choices(listOf(false to Lang.t("Zügig", "Quick"), true to Lang.t("Klein und kurvig", "Small and winding")), curvy) { curvy = it }
            tours?.takeIf { it.isNotEmpty() }?.let { l ->
                Column(Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (t in l) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.tile).clickable { engine.showTour(t); onClose() }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Route, null, tint = c.accent, modifier = Modifier.size(22.dp))
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(t.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(Geo.fmtDist(t.len, engine.imperial) + " · " + Geo.fmtDur(t.secs), color = c.sub, fontSize = 13.sp)
                        }
                    }
                }
                Text(Lang.t("Antippen zeigt die Tour auf der Karte, dort startest du sie mit „Navigieren“.", "Tap one to see it on the map, and start it there with \"Navigate\"."), color = c.sub, fontSize = 13.sp)
            }
            if (note.isNotBlank()) Text(note, color = c.text, fontSize = 14.sp)
            LookDialogButtons(if (busy) Lang.t("Suche …", "Searching …") else if (tours == null) Lang.t("Touren suchen", "Find round trips") else Lang.t("Neu suchen", "Search again"), { find() }, enabled = !busy, others = listOf(L.t("Close") to onClose))
        }
    }
}
