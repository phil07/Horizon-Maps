package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.EvDrive
import com.headunit.launcher.EvReview
import com.headunit.launcher.Geo
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine

private fun use(v: Double, imperial: Boolean): String =
    if (imperial) String.format(java.util.Locale.getDefault(), "%.1f mi/kWh", 100.0 / 1.609344 / v) else String.format(java.util.Locale.getDefault(), "%.1f kWh/100 km", v)

/** Settings › Fuel: what the electric car's drives took against what was forecast, week by week and drive by drive. */
@Composable
internal fun EvReviewGroup(engine: NavEngine) {
    var drives by remember { engine.evReview.fillIn(); mutableStateOf(engine.evReview.all()) }
    var allShown by remember { mutableStateOf(false) }
    val c = LocalVw.current
    SGroup(Lang.t("Akku-Rückblick", "Battery review"), footer = Lang.t("Aus Fahrten mit Route, deren Ladestand vom Auto gelesen wurde. Die Fahrten bleiben auf dem Gerät.",
        "From drives with a route whose charge level was read from the car. The drives stay on this device.")) {
        if (drives.isEmpty()) { SNote(Lang.t("Noch keine Fahrt. Nach der nächsten Fahrt mit Route steht hier, wie gut die Schätzung war.", "No drives yet. After your next drive with a route you see here how good the estimate was.")); return@SGroup }
        EvReview.accuracy(drives)?.let { (off, lean) ->
            SItem(Lang.t("Genauigkeit der Schätzung", "How good the estimate is"), Lang.t("Im Schnitt ${Math.round(off)} Prozentpunkte daneben", "${Math.round(off)} percentage points off on average") + when {
                lean >= 1.5 -> Lang.t(", meist blieb mehr übrig als berechnet", ", mostly with more left than forecast")
                lean <= -1.5 -> Lang.t(", meist blieb weniger übrig als berechnet", ", mostly with less left than forecast")
                else -> ""
            })
        }
        val weeks = EvReview.weeks(drives)
        if (weeks.isNotEmpty()) {
            SItem(Lang.t("Verbrauch pro Woche", "Use per week"))
            val top = weeks.maxOf { it.per100 }
            val day = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT)
            Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (w in weeks) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(Lang.t("ab ", "from ") + day.format(java.util.Date(w.monday)), color = c.sub, fontSize = 13.sp, maxLines = 1, modifier = Modifier.width(92.dp))
                    Box(Modifier.weight(1f)) { Box(Modifier.fillMaxWidth((w.per100 / top).toFloat().coerceIn(0.02f, 1f)).height(14.dp).clip(RoundedCornerShape(4.dp)).background(c.accent)) }
                    Text(use(w.per100, engine.imperial), color = c.text, fontSize = 13.sp, maxLines = 1, modifier = Modifier.width(112.dp))
                }
            }
        }
        for (d in drives.take(if (allShown) 50 else 5)) DriveRow(d, engine.imperial)
        Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (drives.size > 5) SButton(if (allShown) Lang.t("Weniger", "Fewer") else Lang.t("Mehr Fahrten", "More drives")) { allShown = !allShown }
            SButton(Lang.t("Löschen", "Clear"), danger = true) { engine.evReview.clear(); drives = emptyList() }
        }
    }
}

@Composable
private fun DriveRow(d: EvDrive, imperial: Boolean) {
    val c = LocalVw.current
    val end = d.end
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(com.headunit.launcher.Clock.format("EEE d MMM, ").format(java.util.Date(d.at)) + (if (d.to.isNotBlank()) " · " + d.to else ""), color = c.text, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listOfNotNull(Geo.fmtDist(d.km * 1000.0, imperial),
            if (end == null) Lang.t("Start ${d.from} %, Ende nicht gelesen", "${d.from}% at the start, end not read") else "${d.from} % → $end %",
            d.plan?.takeIf { end != null && !d.charged }?.let { Lang.t("berechnet $it %", "forecast $it%") },
            if (d.charged) Lang.t("unterwegs geladen", "charged on the way") else null, d.per100?.let { use(it, imperial) }).joinToString(" · "), color = c.sub, fontSize = 13.sp)
    }
}
