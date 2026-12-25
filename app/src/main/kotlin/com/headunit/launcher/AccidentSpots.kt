package com.headunit.launcher

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Places in Germany where serious accidents keep happening: a small table made once a month from the statistical offices' accident atlas
 * (tools/accident_spots.py; Unfallatlas, dl-de/by-2-0). Shown shortly before each, without a voice.
 */
internal class AccidentSpots(private val n: NavEngine) {
    /** [serious]: accidents with someone killed or badly hurt in three years, [bikes] of them with a motorcycle; [all]: with anyone hurt. */
    class Spot(val pos: LL, val serious: Int, val all: Int, val bikes: Int)

    private var grid: Map<Int, List<Spot>>? = null
    private var triedAt = 0L; private var busy = false
    private val told = HashSet<LL>()

    fun check(p: Fix) {
        if (!n.prefs.b(PreferenceKeys.ACCIDENT_SPOTS, true) || n.simMode != 0 || n.quiet() || p.speed < 8.0 || p.pos !in AREA) return
        val g = grid
        if (g == null) { load(); return }
        val s = ahead(near(g, p.pos), p.pos, p.heading, Vehicle.motorbike).firstOrNull { it.pos !in told } ?: return
        told += s.pos
        n.raiseAlert("spot", if (Vehicle.motorbike && s.bikes >= BIKES) Lang.t("Unfallschwerpunkt für Motorräder", "Accident black spot for motorcycles") else Lang.t("Unfallschwerpunkt", "Accident black spot"), 6_000, force = true,
            sub = Lang.t("${s.serious} schwere Unfälle in 3 Jahren", "${s.serious} serious accidents in 3 years"))
    }

    private fun load() {
        val now = System.currentTimeMillis()
        if (busy || now - triedAt < 10 * 60_000L) return
        busy = true; triedAt = now
        n.scope.launch {
            val got = withContext(Dispatchers.IO) { try { FILE.get(n.ctx)?.useLines { grid(it.mapNotNull { l -> row(l) }) } } catch (e: Exception) { softFail(e); null } }
            busy = false
            if (!got.isNullOrEmpty()) grid = got
        }
    }

    companion object {
        /** So many at least for a car, and with a motorcycle for one of those. */
        const val SERIOUS = 3
        const val BIKES = 2
        private val AREA = MapBox(47.2, 5.8, 55.1, 15.1)
        private val FILE = FileFetch("accident_spots.tsv", "https://github.com/${BuildConfig.UPDATE_REPO}/releases/download/app/accident_spots.tsv", 30 * 24 * 3600_000L) { input, w -> input.bufferedReader().copyTo(w) }

        private fun cell(la: Double, lo: Double) = Math.floor(la * 50).toInt() * 10_000 + Math.floor(lo * 50).toInt()
        fun row(l: String): Spot? { val c = l.split('\t'); return try { Spot(LL(c[0].toDouble(), c[1].toDouble()), c[2].toInt(), c[3].toInt(), c[4].toInt()) } catch (e: Exception) { null } }
        fun grid(all: Sequence<Spot>): Map<Int, List<Spot>> = all.filter { it.serious >= SERIOUS || it.bikes >= BIKES }.groupBy { cell(it.pos.lat, it.pos.lon) }
        fun near(g: Map<Int, List<Spot>>, p: LL): List<Spot> = (-1..1).flatMap { a -> (-1..1).flatMap { b -> g[cell(p.lat + a * 0.02, p.lon + b * 0.02)].orEmpty() } }

        /** Those straight ahead of you, the nearest first: 80 to 400 m off, no more than 35 m beside your line. */
        fun ahead(list: List<Spot>, p: LL, heading: Double, bike: Boolean): List<Spot> = list.filter { if (bike) it.bikes >= BIKES || it.serious >= SERIOUS else it.serious >= SERIOUS }.mapNotNull { s ->
            val d = Geo.dist(p, s.pos); if (d !in 80.0..400.0) return@mapNotNull null
            val turn = Math.toRadians(Geo.bearing(p, s.pos) - heading)
            if (Math.cos(turn) > 0 && Math.abs(Math.sin(turn)) * d <= 35.0) d to s else null
        }.sortedBy { it.first }.map { it.second }
    }
}
