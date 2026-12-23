package com.headunit.launcher.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Clock
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.ParkTimer

/** The parking time on the arrival card: tap one to start it, tap it again to stop it. */
@Composable
internal fun ParkTimeRow(engine: NavEngine) {
    val running = ParkTimer.running(engine.prefs)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(if (running != null) Lang.t("Bis ", "Until ") + Clock.hm(running.end) else Lang.t("Parkzeit", "Parking"), color = LocalVw.current.sub, fontSize = 13.sp)
        for ((m, label) in listOf(30 to Lang.t("30 Min.", "30 min"), 60 to Lang.t("1 Std.", "1 h"), 120 to Lang.t("2 Std.", "2 h"), 180 to Lang.t("3 Std.", "3 h")))
            Pill(label, running?.minutes == m, { ParkTimer.tap(engine, m) }, if (engine.isCar) Modifier.carTap("arr-pk$m") { ParkTimer.tap(engine, m) } else Modifier)
    }
}
