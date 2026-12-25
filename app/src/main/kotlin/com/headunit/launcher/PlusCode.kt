package com.headunit.launcher

/**
 * Plus codes, the free short addresses for places without one ("8FWH4HX8+9C", or shorter with a town: "4HX8+9C München"), worked out
 * here without asking anyone. After Google's Open Location Code (Apache 2.0).
 */
internal object PlusCode {
    private const val DIGITS = "23456789CFGHJMPQRVWX"
    private val FULL = Regex("(?<![\\p{L}\\p{N}+])([23456789CFGHJMPQRVWX]{4,8})\\+([23456789CFGHJMPQRVWX]{2,7})(?![\\p{L}\\p{N}+])", RegexOption.IGNORE_CASE)

    /** [short]: only right near a place, [town] when one was written with it. */
    class Code(val before: String, val after: String, val town: String) { val short: Boolean get() = before.length < 8; val text: String get() = "$before+$after" }

    /** The code in what was typed, or null. */
    fun find(q: String): Code? {
        val m = FULL.find(q) ?: return null
        val before = m.groupValues[1].uppercase()
        if (before.length % 2 != 0) return null
        return Code(before, m.groupValues[2].uppercase(), q.removeRange(m.range).trim(' ', ',', '\n', '\t'))
    }

    /** The middle of the area a whole code stands for. */
    fun decode(before: String, after: String): LL? {
        val d = (before + after).map { DIGITS.indexOf(it) }
        if (before.length != 8 || d.any { it < 0 }) return null
        var lat = -90.0; var lon = -180.0; var h = 400.0; var w = 400.0
        for (i in 0 until minOf(10, d.size) step 2) {
            h /= 20; w /= 20
            if (i + 1 >= d.size) return null
            lat += d[i] * h; lon += d[i + 1] * w
        }
        // (from the eleventh on, each splits the area into five rows of four)
        for (i in 10 until d.size) { h /= 5; w /= 4; lat += (d[i] / 4) * h; lon += (d[i] % 4) * w }
        val p = LL(lat + h / 2, lon + w / 2)
        return p.takeIf { it.lat <= 90.0 && it.lon <= 180.0 }
    }

    private fun encode8(p: LL): String {
        var la = (p.lat + 90.0).coerceIn(0.0, 179.9999); var lo = ((p.lon + 180.0) % 360.0 + 360.0) % 360.0
        var s = 20.0; val sb = StringBuilder()
        repeat(4) { val a = (la / s).toInt(); val b = (lo / s).toInt(); sb.append(DIGITS[a]).append(DIGITS[b]); la -= a * s; lo -= b * s; s /= 20 }
        return sb.toString()
    }

    /** Where [c] is; a short one is the nearest of its kind to [near]. */
    fun at(c: Code, near: LL?): LL? {
        if (!c.short) return decode(c.before, c.after)
        val ref = near ?: return null
        val missing = 8 - c.before.length
        val p = decode(encode8(ref).take(missing) + c.before, c.after) ?: return null
        // (the same code comes again every step: the one before or after may be nearer)
        val step = 20.0 / Math.pow(20.0, missing / 2.0 - 1)
        fun close(x: Double, r: Double) = if (x - r > step / 2) x - step else if (r - x > step / 2) x + step else x
        return LL(close(p.lat, ref.lat), close(p.lon, ref.lon))
    }
}
