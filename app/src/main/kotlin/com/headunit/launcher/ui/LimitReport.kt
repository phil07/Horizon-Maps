package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine

/** The limits offered when reporting one: what the button says, and the value in km/h (0 = no general limit; miles have no such sign). */
internal fun limitChoices(imperial: Boolean): List<Pair<String, Int>> =
    if (imperial) listOf(20, 30, 40, 50, 55, 60, 65, 70).map { "$it" to Math.round(it * 1.609344).toInt() }
    else listOf(30, 50, 60, 70, 80, 100, 120, 130).map { "$it" to it } + (Lang.t("Kein Limit", "No limit") to 0)

/** The sign's value in the driver's units, for "Right (50)", or null when there's none. */
internal fun shownLimitText(engine: NavEngine): String? = engine.speedLimit?.let { "${Math.round(it * if (engine.imperial) 2.23694 else 3.6)}" }

/** "Which limit applies here?" with a button for each: a tap reports it to the other drivers. [car]: drawn on Android Auto's screen, which has its own taps. */
@Composable
internal fun LimitChooser(engine: NavEngine, car: Boolean, close: () -> Unit) {
    val c = LocalVw.current
    @Composable
    fun button(label: String, v: Int?, m: Modifier) {
        val report = { engine.reportLimit(v); close() }
        Box(m.height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (v == null) Color(0xFF2E7D32) else c.tile)
            .then(if (car) Modifier.carTap("limit-${v ?: "ok"}", report) else Modifier.clickable(onClick = report)),
            contentAlignment = Alignment.Center) {
            Text(label, color = if (v == null) Color.White else c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(Lang.t("Welches Tempolimit gilt hier?", "Which limit applies here?"), color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        shownLimitText(engine)?.let { button(Lang.t("$it stimmt", "$it is right"), null, Modifier.fillMaxWidth()) }
        val (numbers, none) = limitChoices(engine.imperial).partition { it.second > 0 }
        for (row in numbers.chunked(4)) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((label, v) in row) button(label, v, Modifier.weight(1f)) }
        for ((label, v) in none) button(label, v, Modifier.fillMaxWidth())
        Text(Lang.t("Wird anonym mit anderen Fahrern geteilt. Je mehr dasselbe melden, desto mehr zählt es.", "Shared anonymously with other drivers. The more report the same, the more it counts."),
            color = c.sub, fontSize = 13.sp)
    }
}

/** Behind the speed limit sign on the phone or head unit: what each source says, and reporting the right limit. */
@Composable
internal fun LimitPanel(engine: NavEngine, close: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.padding(12.dp).widthIn(max = 340.dp).panel(12.dp, Look.PanelShape, c.panel).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(Lang.t("Das sagen die Quellen", "What the sources say"), color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(engine.limDetails.ifBlank { Lang.t("Keine Einzelangaben", "No details") }, color = c.text, fontSize = 15.sp)
            if (engine.limitDisputed) Text(Lang.t("Die Quellen sind sich nicht einig.", "The sources don't agree."), color = LIMIT_UNSURE, fontSize = 14.sp)
        }
        if (com.headunit.launcher.SpeedReports.on(engine.prefs)) LimitChooser(engine, car = false, close)
    }
}

/** The dot on the sign, and the line in the panel, when the sources disagree. */
internal val LIMIT_UNSURE = Color(0xFFFFB300)
