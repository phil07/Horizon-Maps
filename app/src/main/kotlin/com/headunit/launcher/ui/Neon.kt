package com.headunit.launcher.ui

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Typography
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import com.headunit.launcher.R
import com.headunit.launcher.neon

/**
 * The neon look (Settings › Screen & theme › Look): a dark city at night with glowing lines, cut corners and a sharp, technical typeface. Only a
 * style: the same screens and settings with other colours, shapes and map colours ([com.headunit.launcher.mapColours]). No pictures,
 * logos or fonts of any film or game are used (the typeface is Rajdhani, SIL Open Font License).
 */
internal object Neon {
    /** The accent colour while the neon look is on, else null (the usual look). Screens that read it follow the setting. */
    val accent: Color? get() = AppLook.prefs?.neon()?.let { Color(android.graphics.Color.parseColor(it.hex)) }
    val on: Boolean get() = AppLook.prefs?.neon() != null

    /** Text on the accent colour: near-black on the bright ones. */
    val onAccent = Color(0xFF05060B)

    /** The neon palette on [c]: near-black blue with the accent [a] for lines, highlights and choices. */
    fun vw(c: Vw, a: Color): Vw = c.copy(
        dark = true,
        bg = Color(0xFF05060B), panel = Color(0xFF0B0E16),
        surface = Color(0xFF0D1018), surface2 = Color(0xFF151A26), tile = Color(0xFF141926),
        text = Color(0xFFEAF4FF), sub = Color(0xFF8C98AE), accent = a, line = a.copy(alpha = 0.42f),
        onBg = Color(0xFFEAF4FF), onBgSub = Color(0xFF8C98AE),
    )

    private val font = FontFamily(
        Font(R.font.rajdhani_medium, FontWeight.Normal), Font(R.font.rajdhani_medium, FontWeight.Medium),
        Font(R.font.rajdhani_semibold, FontWeight.SemiBold), Font(R.font.rajdhani_bold, FontWeight.Bold), Font(R.font.rajdhani_bold, FontWeight.ExtraBold),
    )

    /** Material's type scale in the neon typeface (a little larger: the face is narrow and small). */
    val typography: Typography by lazy {
        val d = Typography()
        fun s(t: TextStyle) = t.copy(fontFamily = font, fontSize = t.fontSize * 1.06f)
        Typography(
            s(d.displayLarge), s(d.displayMedium), s(d.displaySmall), s(d.headlineLarge), s(d.headlineMedium), s(d.headlineSmall),
            s(d.titleLarge), s(d.titleMedium), s(d.titleSmall), s(d.bodyLarge), s(d.bodyMedium), s(d.bodySmall), s(d.labelLarge), s(d.labelMedium), s(d.labelSmall),
        )
    }

    /** How far a corner of [r] is cut. */
    internal fun cut(r: Dp): Dp = if (r.value <= 0f) 0.dp else (r.value * 0.75f).coerceIn(5f, 16f).dp
}

// The app's cards, buttons and pills are all drawn with [RoundedCornerShape]. In this package the name means these: the usual rounded
// shape, or in the neon look cut corners (two long cuts on opposite corners, two short ones), a pill becoming a hexagon.

fun RoundedCornerShape(size: Dp): CornerBasedShape {
    if (!Neon.on || size.value < 5f) return androidx.compose.foundation.shape.RoundedCornerShape(size)
    val c = Neon.cut(size)
    return CutCornerShape(topStart = c * 0.3f, topEnd = c, bottomEnd = c * 0.3f, bottomStart = c)
}

/** A pill or circle ([percent] of the shorter side). */
fun RoundedCornerShape(percent: Int): CornerBasedShape =
    if (!Neon.on || percent < 20) androidx.compose.foundation.shape.RoundedCornerShape(percent) else CutCornerShape((percent * 0.6f).toInt().coerceIn(10, 30))

/** Corners of their own size each (a sheet at the bottom of the screen has only its top ones). */
fun RoundedCornerShape(topStart: Dp = 0.dp, topEnd: Dp = 0.dp, bottomEnd: Dp = 0.dp, bottomStart: Dp = 0.dp): CornerBasedShape =
    if (!Neon.on) androidx.compose.foundation.shape.RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)
    else CutCornerShape(Neon.cut(topStart), Neon.cut(topEnd), Neon.cut(bottomEnd), Neon.cut(bottomStart))

/** Four corner brackets round a box (a selection frame), drawn in [color]. */
internal fun Modifier.neonBrackets(color: Color, len: Dp = 12.dp, width: Dp = 2.dp): Modifier = drawBehind {
    val l = len.toPx(); val w = width.toPx(); val x = size.width; val y = size.height
    fun corner(cx: Float, cy: Float, dx: Float, dy: Float) { drawLine(color, Offset(cx, cy), Offset(cx + dx, cy), w); drawLine(color, Offset(cx, cy), Offset(cx, cy + dy), w) }
    corner(0f, 0f, l, l); corner(x, 0f, -l, l); corner(0f, y, l, -l); corner(x, y, -l, -l)
}

/** A faint dashed grid over the map. */
internal fun Modifier.neonGrid(color: Color): Modifier = drawBehind {
    val step = 56.dp.toPx(); val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))
    var x = step / 2
    while (x < size.width) { drawLine(color, Offset(x, 0f), Offset(x, size.height), 1f, pathEffect = dash); x += step }
    var y = step / 2
    while (y < size.height) { drawLine(color, Offset(0f, y), Offset(size.width, y), 1f, pathEffect = dash); y += step }
}
