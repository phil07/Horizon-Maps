package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF

/** A car park on the map: a blue P with its free spaces beside it (green, amber when filling up, red when full, grey for its size when nobody counts). */
internal object GaragePin {
    /** The P's side and half the picture's height, in dp at icon size 1 (the picture is at two pixels a dp). */
    const val H_DP = 38

    fun id(g: Garage) = "dl-gar-${g.level()}-${g.badge()}"

    fun draw(g: Garage): Bitmap {
        val txt = g.badge()
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); textSize = 34f; typeface = android.graphics.Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        val h = 64f
        val pillW = if (txt.isEmpty()) 0f else maxOf(48f, tp.measureText(txt) + 26f)
        val w = h + (if (pillW > 0) pillW - 8f else 0f)
        val bmp = Bitmap.createBitmap(w.toInt() + 4, h.toInt() + 12, Bitmap.Config.ARGB_8888)
        bmp.density = android.util.DisplayMetrics.DENSITY_XHIGH
        val c = Canvas(bmp)
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 }
        fun fill(argb: Long) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = argb.toInt() }
        if (pillW > 0) {
            val r = RectF(h - 14f, 10f, w, h - 6f)
            c.drawRoundRect(RectF(r.left, r.top + 3f, r.right, r.bottom + 3f), 22f, 22f, shadow)
            c.drawRoundRect(r, 22f, 22f, fill(0xFFFFFFFF))
            c.drawRoundRect(RectF(r.left + 3f, r.top + 3f, r.right - 3f, r.bottom - 3f), 19f, 19f, fill(g.colour()))
            tp.textSize = 28f
            c.drawText(txt, r.left + 8f + (r.width() - 8f) / 2f, r.centerY() - (tp.descent() + tp.ascent()) / 2f, tp)
        }
        val sq = RectF(2f, 2f, h - 2f, h - 2f)
        c.drawRoundRect(RectF(sq.left, sq.top + 4f, sq.right, sq.bottom + 4f), 14f, 14f, shadow)
        c.drawRoundRect(sq, 14f, 14f, fill(0xFFFFFFFF))
        c.drawRoundRect(RectF(sq.left + 4f, sq.top + 4f, sq.right - 4f, sq.bottom - 4f), 11f, 11f, fill(0xFF2E6FD8))
        tp.textSize = 40f
        c.drawText("P", sq.centerX(), sq.centerY() - (tp.descent() + tp.ascent()) / 2f, tp)
        return bmp
    }
}
