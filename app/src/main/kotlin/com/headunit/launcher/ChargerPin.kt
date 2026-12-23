package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/**
 * A charging site on the map: its free and total points in a pin (green: some are free, red: none, blue: nobody says) and the power in a
 * dark box above it. The pin's tip, at the bottom of the picture, is the place itself.
 */
internal object ChargerPin {
    private const val W = 200; private const val H = 168
    /** The picture's size on the map in dp, at icon size 1. */
    const val W_DP = W / 2; const val H_DP = H / 2

    fun power(s: ChargerSite) = s.kw?.let { "$it kW" } ?: "?"
    fun id(s: ChargerSite) = "dl-chg-${s.kw ?: 0}-${s.count.replace('/', '_')}"

    fun draw(s: ChargerSite): Bitmap {
        val b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        b.density = android.util.DisplayMetrics.DENSITY_XHIGH
        val c = Canvas(b)
        val cx = W / 2f; val r = 46f; val cy = 58f + r
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = when (s.free) { null -> 0xFF1A73E8.toInt(); 0 -> 0xFFD93025.toInt(); else -> 0xFF188038.toInt() } }
        c.drawPath(Path().apply { moveTo(cx - r * 0.55f, cy + r * 0.6f); lineTo(cx, H.toFloat()); lineTo(cx + r * 0.55f, cy + r * 0.6f); close() }, fill)
        c.drawCircle(cx, cy, r, fill)
        c.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 5f })
        fun text(t: String, size: Float, y: Float): Float {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = size; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
            c.drawText(t, cx, y, p)
            return p.measureText(t)
        }
        text(s.count, if (s.count.length > 4) 24f else 32f, cy + 11f)
        // (measured first, for the box behind it)
        val half = text(power(s), 28f, 40f) / 2f + 12f
        c.drawRoundRect(RectF(cx - half, 4f, cx + half, 52f), 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xF0202124.toInt() })
        text(power(s), 28f, 40f)
        return b
    }
}
