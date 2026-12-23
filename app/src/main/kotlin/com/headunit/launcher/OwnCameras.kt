package com.headunit.launcher

/**
 * Fixed speed cameras you added because the map didn't have them (original #630). Kept on this device until you take them off; they are
 * drawn and warned about like the map's own.
 */
internal object OwnCameras {
    /** [dir]: the way you were driving past it, or null when standing still (then it counts for both directions). [t]: when you added it. */
    class Cam(val pos: LL, val dir: Double?, val t: Long)

    const val KIND = "fixedcam"
    private const val MAX = 500
    private var text: String? = null
    private var list: List<Cam> = emptyList()

    fun parse(s: String): List<Cam> = s.split(';').mapNotNull { r ->
        val q = r.split(',')
        val la = q.getOrNull(0)?.toDoubleOrNull(); val lo = q.getOrNull(1)?.toDoubleOrNull(); val t = q.getOrNull(3)?.toLongOrNull()
        if (la == null || lo == null || t == null) null else Cam(LL(la, lo), q[2].toDoubleOrNull(), t)
    }
    fun write(l: List<Cam>): String = l.joinToString(";") { "${it.pos.lat},${it.pos.lon},${it.dir?.let { d -> Math.round(d) } ?: ""},${it.t}" }

    /** The cameras, read again only when they changed. */
    @Synchronized fun all(prefs: Prefs): List<Cam> {
        val s = prefs.s(PreferenceKeys.OWN_CAMERAS, "")
        if (s != text) {
            text = s; list = parse(s)
            for (c in list) c.dir?.let { Overpass.camDir[Overpass.camKey(c.pos)] = it }
        }
        return list
    }

    fun add(prefs: Prefs, c: Cam) = prefs.put(PreferenceKeys.OWN_CAMERAS, write((all(prefs) + c).takeLast(MAX)))
    fun remove(prefs: Prefs, t: Long) {
        all(prefs).firstOrNull { it.t == t }?.let { Overpass.camDir.remove(Overpass.camKey(it.pos)) }
        prefs.put(PreferenceKeys.OWN_CAMERAS, write(all(prefs).filter { it.t != t }))
    }
}
