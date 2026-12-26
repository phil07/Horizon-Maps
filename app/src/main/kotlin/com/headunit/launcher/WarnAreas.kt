package com.headunit.launcher

import android.content.Context

/**
 * Europe's and Japan's weather warning areas (assets/warnareas.txt, made by tools/warn_areas.py from MeteoAlarm's and JMA's lists): most countries only name the
 * area's code in their warnings, so its outline has to be known here.
 */
internal object WarnAreas {
    class Area(val code: String, val also: List<String>, val rings: List<List<LL>>) {
        private val s = rings.minOf { r -> r.minOf { it.lat } }; private val n = rings.maxOf { r -> r.maxOf { it.lat } }
        private val w = rings.minOf { r -> r.minOf { it.lon } }; private val e = rings.maxOf { r -> r.maxOf { it.lon } }
        operator fun contains(p: LL) = p.lat in s..n && p.lon in w..e && rings.any { WeatherSources.inside(p, it) }
    }

    private var land = ""; private var kept: List<Area> = emptyList()

    /** The codes of the areas in [country] ("IT") that [line] goes through, in every way they're written. Blocking. */
    fun along(ctx: Context, country: String, line: List<LL>): Set<String> = codes(areas(ctx, country), line)

    /** All areas of [country]. Japan's have their name in English and in Japanese where the others have more codes. Blocking. */
    @Synchronized
    fun areas(ctx: Context, country: String): List<Area> {
        if (land != country) { kept = ctx.assets.open("warnareas.txt").bufferedReader().useLines { read(it, country) }; land = country }
        return kept
    }

    fun codes(areas: List<Area>, line: List<LL>): Set<String> = areas.filter { a -> line.any { it in a } }.flatMap { it.also + it.code }.toSet()

    fun read(lines: Sequence<String>, country: String): List<Area> = lines.filter { it.startsWith(country) || (country == "IE" && it.startsWith("EI")) }
        .mapNotNull { l ->
        val t = l.split('|'); if (t.size < 3) return@mapNotNull null
        val rings = t[2].split(';').map { r ->
            val v = r.split(' ').map { it.toInt() }; var la = 0; var lo = 0
            (0 until v.size / 2).map { la += v[2 * it]; lo += v[2 * it + 1]; LL(la / 100.0, lo / 100.0) }
        }
        Area(t[0], t[1].split(',').filter { it.isNotEmpty() }, rings)
    }.toList()
}
