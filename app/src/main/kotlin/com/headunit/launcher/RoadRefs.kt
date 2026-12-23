package com.headunit.launcher

/**
 * Road numbers as they are signed where you drive. A German motorway carries its national number and a European one ("A 4" and "E 40"),
 * but only the national one is on the signs people follow, so that is the one shown and spoken. In Germany the letter and the number are
 * written apart ("A 4", "B 27"); everywhere else they stay as the route service writes them.
 */
internal object RoadRefs {
    private val euro = Regex("E\\s?\\d{1,3}", RegexOption.IGNORE_CASE)
    private val refLike = Regex("[A-Za-z]{1,3}\\s?\\d{1,4}[a-zA-Z]?(\\(M\\))?")
    private val german = Regex("(A|B|L|K|S|St|Kr)\\s*(\\d{1,4}[a-z]?)")

    /** A European E-road number ("E40", "E 40"). */
    fun isEuro(s: String): Boolean = euro.matches(s.trim())

    /** Looks like a road number rather than a name ("A4", "B 27", "M25", "A34(M)", "E 40"). */
    fun isRef(s: String): Boolean = refLike.matches(s.trim())

    /** One number written the way the country [cc] signs it. */
    fun format(ref: String, cc: String): String {
        val m = (if (cc.equals("DE", true)) german.matchEntire(ref.trim()) else null) ?: return ref.trim()
        return m.groupValues[1] + " " + m.groupValues[2]
    }

    /** "A4/E40", "A 4; E 40", "A4 (E40)" into their numbers. */
    fun split(s: String): List<String> =
        s.replace(Regex("\\((?!M\\))"), ";").replace(Regex("(?<!\\(M)\\)"), "").split(';', '/', ',').map { it.trim() }.filter { it.isNotEmpty() }

    /** The number to show for a road with these: the national one before a European one. Blank when there are none. */
    fun best(refs: List<String>, cc: String): String {
        val all = refs.flatMap { split(it) }
        return format(all.firstOrNull { !isEuro(it) } ?: all.firstOrNull() ?: return "", cc)
    }

    /** The road of a route step: its [name] when it has a real one, else its number (from the name or [refs], the service's other numbers for it). */
    fun street(name: String, refs: List<String>, cc: String): String {
        val n = name.trim()
        val parts = split(n)
        if (parts.any { !isRef(it) }) return n
        return best(parts.filter { !isEuro(it) } + refs + parts.filter { isEuro(it) }, cc)
    }

    /** The number shown beside a road's name, or blank when the name is that number already (or it's too long for the badge). */
    fun beside(street: String, refs: List<String>, cc: String): String =
        best(refs, cc).takeIf { street.isNotBlank() && it.length <= 8 && !it.replace(" ", "").equals(street.replace(" ", ""), true) }.orEmpty()

    /** A number on the route line: where, what it says, and the plate's and the writing's colours. */
    data class Plate(val pos: LL, val text: String, val back: Int, val ink: Int)

    /** The plates' colours as on the signs: blue motorways and yellow B roads in Germany, blue, green and white in Britain; else white. */
    private fun colours(ref: String, cc: String): Pair<Int, Int> {
        val white = 0xFFFFFFFF.toInt(); val black = 0xFF202124.toInt()
        return when (cc.uppercase()) {
            "DE" -> if (ref.startsWith("A")) 0xFF0B4EA2.toInt() to white else if (ref.startsWith("B")) 0xFFFFCC00.toInt() to black else white to black
            "GB" -> if (ref.startsWith("M") || ref.endsWith("(M)")) 0xFF0065B3.toInt() to white else if (ref.startsWith("A")) 0xFF00703C.toInt() to 0xFFFFD200.toInt() else white to black
            else -> white to black
        }
    }

    /** The numbers to draw on route [r]: one a little after each turn onto a numbered road, not repeated while it stays the same road. */
    fun plates(r: Route, cc: String, at: (Double) -> LL): List<Plate> {
        val out = ArrayList<Plate>()
        var last = ""
        for ((i, s) in r.steps.withIndex()) {
            val no = listOf(s.street.trim(), s.ref).firstOrNull { isRef(it) && !isEuro(it) } ?: continue
            if (no == last) continue
            last = no
            // (past the junction, so the turn arrow drawn there doesn't cover it)
            val gap = (r.steps.getOrNull(i + 1)?.off ?: r.len) - s.off
            val (back, ink) = colours(no, cc)
            out += Plate(at(s.off + (gap / 2).coerceIn(0.0, 80.0)), no, back, ink)
            if (out.size >= 40) break
        }
        return out
    }
}
