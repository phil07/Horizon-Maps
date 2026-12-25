package com.headunit.launcher

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** What a motorhome over 3.5 t pays with, by country: not with a car's vignette everywhere (as of December 2026: go-maut.at, bazg.admin.ch, dars.si, mytocz.eu, nemzetiutdij.hu, etoll.gov.pl). */
internal object CamperTolls {
    /** [allRoads]: due on every road from the border on, not only on motorways. */
    class Rule(val name: String, val allRoads: Boolean = false, val spoken: String)

    fun rule(cc: String): Rule? = when (cc) {
        "AT" -> Rule("GO-Box", spoken = Lang.t("In Österreich braucht dein Wohnmobil über dreieinhalb Tonnen auf Autobahnen und Schnellstraßen eine GO-Box.", "In Austria your motorhome over three and a half tonnes needs a GO-Box on motorways and expressways."))
        "CH" -> Rule(Lang.t("Schwerverkehrsabgabe (PSVA)", "heavy vehicle charge (PSVA)"), true, Lang.t("In der Schweiz zahlt dein Wohnmobil über dreieinhalb Tonnen auf allen Straßen die pauschale Schwerverkehrsabgabe. Bezahle sie vor der Grenze online.", "In Switzerland your motorhome over three and a half tonnes pays the flat heavy vehicle charge on all roads. Pay it online before the border."))
        "SI" -> Rule("DarsGo", spoken = Lang.t("In Slowenien braucht dein Wohnmobil über dreieinhalb Tonnen auf Autobahnen ein DarsGo-Gerät.", "In Slovenia your motorhome over three and a half tonnes needs a DarsGo unit on motorways."))
        "CZ" -> Rule("MYTO CZ", spoken = Lang.t("In Tschechien braucht dein Wohnmobil über dreieinhalb Tonnen auf Autobahnen eine Mautbox.", "In Czechia your motorhome over three and a half tonnes needs a toll unit on motorways."))
        "PL" -> Rule("e-TOLL", spoken = Lang.t("In Polen zahlt dein Wohnmobil über dreieinhalb Tonnen auf vielen Straßen Maut mit e-TOLL.", "In Poland your motorhome over three and a half tonnes pays tolls on many roads with e-TOLL."))
        "HU" -> Rule(Lang.t("Vignette D2", "vignette D2"), spoken = Lang.t("In Ungarn braucht dein Wohnmobil über dreieinhalb Tonnen auf Autobahnen die Vignette D 2.", "In Hungary your motorhome over three and a half tonnes needs the D 2 vignette on motorways."))
        // (a motorhome of any weight takes a car's vignette there)
        "SK", "BG", "RO" -> Rule("Vignette", cc != "SK", Vignette.spoken(cc))
        else -> null
    }

    class Hint(val cc: String, val off: Double, val rule: Rule)

    /** In the order they are met: [needs] are the motorways that need a vignette or a box, [countries] what the route goes through. The country it starts in ([from]) counts too. */
    fun along(needs: List<Vignette.Need>, countries: List<Countries.Part>): List<Hint> {
        val out = needs.mapNotNull { n -> rule(n.cc)?.let { Hint(n.cc, n.off, it) } }.toMutableList()
        for (c in countries) if (c.cc == "PL" || c.cc == "CH") { out.removeAll { it.cc == c.cc }; rule(c.cc)?.let { out += Hint(c.cc, c.off, it) } }
        return out.sortedBy { it.off }.distinctBy { it.cc }
    }

    fun line(l: List<Hint>): String? = if (l.isEmpty()) null else Lang.t("Über 3,5 t: ", "Over 3.5 t: ") + l.joinToString(" · ") { Countries.name(it.cc) + " " + it.rule.name }
}

/** When lorries over 7.5 t mustn't drive in Germany: Sundays and holidays (StVO § 30), and Saturdays in July and August on certain motorways (Ferienreiseverordnung). */
internal object LorryBans {
    /** [regions]: where the holiday only holds in some states. [summer]: only on some stretches of the motorways. */
    class Ban(val from: LocalDateTime, val to: LocalDateTime, val name: String, val regions: String = "", val summer: Boolean = false)

    /** Easter Sunday (Gauss, as put by Butcher). */
    fun easter(y: Int): LocalDate {
        val a = y % 19; val b = y / 100; val c = y % 100; val d = b / 4; val e = b % 4; val f = (b + 8) / 25; val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30; val i = c / 4; val k = c % 4; val l = (32 + 2 * e + 2 * i - h - k) % 7; val m = (a + 11 * h + 22 * l) / 451
        return LocalDate.of(y, (h + l - 7 * m + 114) / 31, (h + l - 7 * m + 114) % 31 + 1)
    }

    /** The holidays the law names, with the states where they aren't nationwide. */
    fun holiday(d: LocalDate): Pair<String, String>? {
        val e = easter(d.year)
        return when (d) {
            LocalDate.of(d.year, 1, 1) -> "Neujahr" to ""; e.minusDays(2) -> "Karfreitag" to ""; e.plusDays(1) -> "Ostermontag" to ""; LocalDate.of(d.year, 5, 1) -> "Tag der Arbeit" to ""
            e.plusDays(39) -> "Christi Himmelfahrt" to ""; e.plusDays(50) -> "Pfingstmontag" to ""; e.plusDays(60) -> "Fronleichnam" to "BW, BY, HE, NW, RP, SL"
            LocalDate.of(d.year, 10, 3) -> "Tag der Deutschen Einheit" to ""; LocalDate.of(d.year, 10, 31) -> "Reformationstag" to "BB, HB, HH, MV, NI, SN, ST, SH, TH"
            LocalDate.of(d.year, 11, 1) -> "Allerheiligen" to "BW, BY, NW, RP, SL"; LocalDate.of(d.year, 12, 25) -> "1. Weihnachtstag" to ""; LocalDate.of(d.year, 12, 26) -> "2. Weihnachtstag" to ""
            else -> null
        }
    }

    private fun of(d: LocalDate): Ban? {
        val h = holiday(d)
        if (d.dayOfWeek == DayOfWeek.SUNDAY) return Ban(d.atStartOfDay(), d.atTime(22, 0), Lang.t("Sonntagsfahrverbot", "Sunday driving ban"))
        return h?.let { Ban(d.atStartOfDay(), d.atTime(22, 0), Lang.t("Feiertagsfahrverbot (${it.first})", "Holiday driving ban (${it.first})"), it.second) }
    }

    /** The first ban that a drive in Germany from [from] to [to] runs into. */
    fun hit(from: LocalDateTime, to: LocalDateTime): Ban? {
        var d = from.toLocalDate()
        while (!d.isAfter(to.toLocalDate()) && ChronoUnit.DAYS.between(from.toLocalDate(), d) < 8) { of(d)?.takeIf { it.from < to && it.to > from }?.let { return it }; d = d.plusDays(1) }
        return null
    }

    /** The motorways with a stretch closed to them on summer Saturdays. */
    private val SUMMER = setOf("A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8", "A9", "A10", "A45", "A61", "A67", "A81", "A92", "A93", "A99", "A113", "A115", "A831", "A980", "A995")
    fun summer(road: String, at: LocalDateTime): Ban? {
        val d = at.toLocalDate()
        if (road !in SUMMER || d.dayOfWeek != DayOfWeek.SATURDAY || d.monthValue !in 7..8) return null
        return Ban(d.atTime(7, 0), d.atTime(20, 0), Lang.t("Ferienfahrverbot auf Teilen der ${road.replaceFirst("A", "A ")}", "Summer driving ban on parts of the ${road.replaceFirst("A", "A ")}"), summer = true).takeIf { at >= it.from && at < it.to }
    }

    fun line(b: Ban): String {
        fun hm(t: LocalDateTime) = String.format(java.util.Locale.US, "%d:%02d", t.hour, t.minute)
        val day = "${b.from.dayOfMonth}.${b.from.monthValue}."
        return b.name + Lang.t(", $day von ${hm(b.from)} bis ${hm(b.to)} Uhr", ", $day from ${hm(b.from)} to ${hm(b.to)}") + (if (b.regions.isEmpty()) "" else Lang.t(", nur in ${b.regions}", ", only in ${b.regions}"))
    }
}

/**
 * The driving time of lorry drivers (Regulation (EC) No 561/2006): 4½ hours at most, then 45 minutes' break, which can be split into 15 and then
 * 30 minutes; 9 hours a day. Only what this app sees is counted, so it is a help and no tachograph.
 */
internal object DriveClock {
    const val BLOCK = 4 * 3600 + 1800
    const val DAY = 9 * 3600

    /** [block]: seconds driven since the last full break, [day] since the last daily rest; [half]: the first 15 minutes are had; [still]: standing since (0: driving); [seen]: last heard of. */
    data class State(val block: Int = 0, val day: Int = 0, val half: Boolean = false, val still: Long = 0L, val seen: Long = 0L) {
        val left: Int get() = maxOf(0, BLOCK - block)
        fun text() = "$block,$day,${if (half) 1 else 0},$still,$seen"
    }
    fun parse(s: String): State = s.split(',').mapNotNull { it.toLongOrNull() }.takeIf { it.size == 5 }?.let { State(it[0].toInt(), it[1].toInt(), it[2] == 1L, it[3], it[4]) } ?: State()

    private fun after(s: State, pauseMs: Long): State { val min = pauseMs / 60_000L; return when {
        min >= 9 * 60 -> State(seen = s.seen)
        min >= 45 || (min >= 30 && s.half) -> s.copy(block = 0, half = false)
        min >= 15 -> s.copy(half = true)
        else -> s
    } }

    /** The state at [now], [moving] or standing. A gap (the app was off) counts as standing. */
    fun tick(s: State, now: Long, moving: Boolean): State {
        if (s.seen == 0L || now < s.seen) return State(still = if (moving) 0L else now, seen = now)
        val gap = now - s.seen
        val off = gap > 120_000L
        if (!moving) return s.copy(still = if (s.still > 0L) s.still else if (off) s.seen else now, seen = now)
        val from = if (s.still > 0L) s.still else if (off) s.seen else 0L
        // (a stop of under a minute, at a light, is driving)
        val rested = if (from == 0L) s else after(s, now - from)
        val add = if (from == 0L) (gap / 1000).toInt() else if (now - from < 60_000L) ((now - from) / 1000).toInt() else 0
        return rested.copy(block = rested.block + add, day = rested.day + add, still = 0L, seen = now)
    }

    fun hm(secs: Int): String = "${secs / 3600}:${String.format(java.util.Locale.US, "%02d", secs % 3600 / 60)}"
    fun line(s: State): String = if (s.left == 0) Lang.t("Lenkzeit: Pause von ${if (s.half) 30 else 45} Min. fällig · heute ${hm(s.day)} Std.", "Driving time: a ${if (s.half) 30 else 45} min break is due · ${hm(s.day)} h today")
        else Lang.t("Lenkzeit: noch ${hm(s.left)} Std. bis zur Pause · heute ${hm(s.day)} von 9 Std.", "Driving time: ${hm(s.left)} h until a break · ${hm(s.day)} of 9 h today")
}

/** Gusts from the side, which push a high or a light vehicle about. */
internal object SideWind {
    const val FROM_KMH = 50.0
    /** The part of a gust of [gustKmh] from [windFrom] degrees that comes across a drive towards [heading]. */
    fun across(gustKmh: Double, windFrom: Double, heading: Double): Double = gustKmh * Math.abs(Math.sin(Math.toRadians(windFrom - heading)))
}

/** Closures to motorcycles in OpenStreetMap ("motorcycle:conditional" = "no @ (Apr-Oct Sa,Su,PH)"). */
internal object BikeBans {
    private val MONTHS = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    /** Whether the road is closed to motorcycles at [now]; [holiday]: it's a public holiday. */
    fun closed(plain: String, conditional: String, now: java.util.Calendar, holiday: Boolean): Boolean {
        for (rule in ConditionalLimit.splitTop(conditional.lowercase())) {
            val at = rule.indexOf('@'); if (at < 0) continue
            val no = rule.substring(0, at).trim() == "no"; val yes = rule.substring(0, at).trim() in setOf("yes", "designated", "destination")
            if (!no && !yes) continue
            if (holds(rule.substring(at + 1).trim().removePrefix("(").removeSuffix(")"), now, holiday)) return no
        }
        return plain == "no"
    }

    private fun holds(c0: String, now: java.util.Calendar, holiday: Boolean): Boolean = c0.split(';').map { it.trim() }.filter { it.isNotEmpty() }.any { p ->
        var c = p.replace(":", ":").trim()
        Regex("^([a-z]{3})(?: \\d{1,2})?\\s*-\\s*([a-z]{3})(?: \\d{1,2})?:?\\s*").find(c)?.let { m ->
            val a = MONTHS.indexOf(m.groupValues[1]); val b = MONTHS.indexOf(m.groupValues[2])
            if (a >= 0 && b >= 0) { val x = now.get(java.util.Calendar.MONTH); if (!(if (a <= b) x in a..b else x >= a || x <= b)) return@any false; c = c.substring(m.range.last + 1).trim() }
        }
        if (c.isEmpty()) return@any true
        val onHoliday = Regex("\\bph\\b").containsMatchIn(c)
        if (onHoliday && holiday) { val times = c.split(Regex("\\s+")).filter { it.contains(':') }; if (times.isEmpty()) return@any true; return@any ConditionalLimit.opening(times.joinToString(" "), now) }
        ConditionalLimit.opening(c, now)
    }
}
