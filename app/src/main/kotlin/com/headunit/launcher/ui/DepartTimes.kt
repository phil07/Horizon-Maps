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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Clock
import com.headunit.launcher.Geo
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine

/** How long the drive takes when you leave now or later, as bars from the shortest to the longest: tapping one leaves then ([pick], in minutes). */
@Composable
internal fun DepartTimes(engine: NavEngine, pick: (Int) -> Unit) {
    val c = LocalVw.current
    val dest = engine.dest; val via = engine.via
    var times by remember(dest, via) { mutableStateOf<List<Pair<Int, Double>>?>(null) }
    val now = remember(dest, via) { System.currentTimeMillis() }
    LaunchedEffect(dest, via) { times = engine.departTimes() }
    val l = times
    when {
        l == null -> Text(Lang.t("Fahrzeiten werden verglichen …", "Comparing driving times …"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
        l.size < 2 -> Text(Lang.t("Keine Vorhersage für diese Strecke", "No forecast for this trip"), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
        else -> {
            val best = l.minBy { it.second }; val longest = l.maxOf { it.second }; val low = best.second * 0.85
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val saved = Math.round((l[0].second - best.second) / 60.0).toInt()
                Text(if (saved < 3) Lang.t("Jetzt losfahren ist eine gute Zeit", "Now is a good time to leave")
                    else Lang.t("Um ${Clock.hm(now + best.first * 60_000L)} dauert es $saved Min. weniger als jetzt", "At ${Clock.hm(now + best.first * 60_000L)} it takes $saved min less than now"), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    for ((min, secs) in l) {
                        val at = Clock.hm(now + min * 60_000L)
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable { pick(min) }.semantics { contentDescription = "$at, ${Geo.fmtDur(secs)}" }.padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${Math.round(secs / 60.0)}", color = c.text, fontSize = 12.sp, maxLines = 1)
                            Box(Modifier.fillMaxWidth().height((14 + 50 * ((secs - low) / (longest - low).coerceAtLeast(1.0))).dp).clip(RoundedCornerShape(6.dp)).background(if (min == best.first) Good else c.accent.copy(alpha = 0.55f)))
                            Text(at, color = c.sub, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
