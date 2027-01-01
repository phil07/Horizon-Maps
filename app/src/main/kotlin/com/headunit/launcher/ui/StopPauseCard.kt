package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.FuelStop
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.StopPause
import com.headunit.launcher.car.TripMenu

/** In the turn card's place while you rest at a stop on the way: which one it is, what comes next, and the button to carry on. */
@Composable
internal fun StopPauseCard(engine: NavEngine, at: StopPause.Reached, car: Boolean) {
    val c = LocalVw.current
    val next = engine.via.firstOrNull() ?: engine.dest
    Column(Modifier.fillMaxWidth().panel(10.dp, Look.CardShape, c.surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.Flag, null, tint = Good, modifier = Modifier.size(30.dp))
            Column(Modifier.weight(1f)) {
                Text(Lang.t("Stopp erreicht", "Stop reached") + (if (at.of > 1) " · " + Lang.t("${at.no} von ${at.of}", "${at.no} of ${at.of}") else ""), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(at.place.name, color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // (the time to it: a line of its own to be read, so only this is redrawn)
                val secs by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { if (engine.via.isNotEmpty()) engine.stopEtas.firstOrNull()?.secs else engine.eta?.secs } }
                if (next != null) Text(Lang.t("Danach: ", "Next: ") + next.name + (secs?.let { " · " + com.headunit.launcher.Geo.fmtDur(it) } ?: ""), color = c.sub, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        engine.fuelStop.shown?.takeIf { it.place.pos == at.place.pos }?.let {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.tile).padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.LocalGasStation, null, tint = Good, modifier = Modifier.size(24.dp))
                FitText(it.price, c.text, 19f, Modifier.weight(1f), lines = 2, weight = FontWeight.Bold, center = false)
            }
        }
        val go = { engine.goOn() }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp)).background(c.accent).then(if (car) Modifier.carTap("stop-go", go) else Modifier.clickable(onClick = go))
            .padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(TripMenu.goOnLabel(engine), color = onAccent(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** On the turn card, for the last kilometre to a petrol station that is a stop: your fuel's price there. */
@Composable
internal fun FuelStopLine(f: FuelStop.Shown, below: androidx.compose.ui.unit.Dp) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = below), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.LocalGasStation, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text(f.place.name, color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text(f.price, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}
