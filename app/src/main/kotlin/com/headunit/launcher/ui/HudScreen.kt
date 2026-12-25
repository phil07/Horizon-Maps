package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/**
 * For the phone lying under the windscreen in the dark: the next turn, the speed and the limit in bright writing on black, mirrored so
 * the glass shows it the right way round. A tap shows the two buttons (turn the picture round, close).
 */
@Composable
internal fun HudScreen(engine: NavEngine, onClose: () -> Unit) {
    BackHandler { onClose() }
    val window = findActivity(LocalContext.current)?.window
    DisposableEffect(window) {
        val was = window?.attributes?.screenBrightness
        fun set(v: Float) { window?.attributes = window?.attributes?.also { it.screenBrightness = v } }
        set(1f)
        onDispose { if (was != null) set(was) }
    }
    val mirror = engine.prefs.b(PreferenceKeys.HUD_MIRROR, true)
    var tapped by remember { mutableStateOf(1) }
    LaunchedEffect(tapped) { if (tapped > 0) { kotlinx.coroutines.delay(6_000); tapped = 0 } }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { MutableInteractionSource() }, null) { tapped++ }) {
        BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer { scaleX = if (mirror) -1f else 1f }.padding(20.dp)) {
            val wide = maxWidth > maxHeight
            // (everything as large as the screen allows)
            val k = (if (wide) minOf(maxWidth.value / 640f, maxHeight.value / 300f) else minOf(maxWidth.value / 340f, maxHeight.value / 620f)).coerceIn(0.5f, 3f)
            if (wide) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) { HudTurn(engine, k, Modifier.weight(1.3f)); HudSpeed(engine, k, Modifier.weight(1f)) }
            else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) { HudTurn(engine, k, Modifier.fillMaxWidth()); HudSpeed(engine, k, Modifier.fillMaxWidth()) }
        }
        if (tapped > 0) Row(Modifier.align(Alignment.BottomCenter).padding(24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ImmPill(if (mirror) Lang.t("Nicht spiegeln", "Don't mirror") else Lang.t("Spiegeln", "Mirror"), { engine.prefs.put(PreferenceKeys.HUD_MIRROR, !mirror); tapped++ })
            ImmPill(com.headunit.launcher.L.t("Close"), onClose, filled = true)
        }
    }
}

@Composable
private fun HudTurn(engine: NavEngine, k: Float, modifier: Modifier) {
    val t = engine.turn?.takeIf { engine.route != null && !engine.previewing } ?: return
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        ManeuverArrow(t.maneuver, Geo.maneuverAngle(t.maneuver), Modifier.size(130.dp * k), roundaboutExit = t.exit, roundaboutClockwise = engine.roundaboutClockwise,
            exitAngle = roundaboutTurn(t.rbIn, t.rbOut), exitNumber = t.exit)
        Text(Geo.fmtNear(t.dist, engine.imperial), color = Color.White, fontSize = (54 * k).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (t.street.isNotBlank()) Text(t.street, color = Color.White, fontSize = (22 * k).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        engine.eta?.let { Text("${it.arrive} · ${Geo.fmtDist(it.dist, engine.imperial)}", color = Color(0xFFB8C4D0), fontSize = (18 * k).sp, maxLines = 1) }
    }
}

@Composable
private fun HudSpeed(engine: NavEngine, k: Float, modifier: Modifier) {
    val per = if (engine.imperial) 2.23694 else 3.6
    val speed = Math.round((shownSpeed(engine) ?: 0.0) * per); val limit = engine.speedLimit?.let { Math.round(it * per) }?.takeIf { it > 0 }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$speed", color = if (limit != null && speed > limit) Color(0xFFFF5A5A) else Color(0xFF5CFF9D), fontSize = (110 * k).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(if (engine.imperial) "mph" else "km/h", color = Color(0xFFB8C4D0), fontSize = (18 * k).sp)
        if (limit != null) Box(Modifier.padding(top = 8.dp * k).size(68.dp * k).border(7.dp * k, Color(0xFFFF3B3B), CircleShape), contentAlignment = Alignment.Center) {
            Text("$limit", color = Color.White, fontSize = ((if (limit >= 100) 24 else 30) * k).sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
