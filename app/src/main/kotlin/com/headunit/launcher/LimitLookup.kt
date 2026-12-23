package com.headunit.launcher

import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * The speed limit of the road you're on. On Auto every source is asked at once and a weighted vote decides ([SpeedVote]): OpenStreetMap,
 * the route's own limits, TomTom, HERE and Mapbox with a key, Rijkswaterstaat in the Netherlands, the Autobahn GmbH's roadworks, and
 * the last sign passed on Mapillary's photos, and what other drivers reported ([SpeedReports]). With TomTom or Mapbox picked in Settings, only that one, and OpenStreetMap where it has none.
 */
internal class LimitLookup(private val n: NavEngine) {
    /** [limit] to show, where it's from, what each source said, and whether it goes against the route's own limit. */
    class Answer(val limit: Overpass.Limit?, val source: String, val details: String = "", val against: Boolean = false, val disputed: Boolean = false)

    private val trail = ArrayList<LL>()
    private val tomtom = LimitMemo<TomTomRest.RoadLimit>(2_500, 15_000, 200.0)
    private val mapbox = LimitMemo<Double>(4_000, 20_000, 250.0)
    private val here = LimitMemo<Double>(4_000, 20_000, 250.0)
    private val rws = LimitMemo<List<RwsLimits.Part>>(4_000, 600_000, 100.0)

    /** [routeMs]: the route's own limit here, from the service [routeFrom]. */
    suspend fun look(p: LL, heading: Double, pick: String, routeMs: Double?, routeFrom: String): Answer {
        // the country you're in (from where you are), not the head unit's language setting, which is often US English anywhere
        val cc = if (Overpass.countryAt(p) == "GB") "GB" else n.detectedCountry.ifBlank { Overpass.countryAt(p) }.uppercase()
        val osm = Overpass.speedLimit(p, heading, cc)
        val osmName = if (Overpass.lastLocal) "the downloaded area" else "OpenStreetMap"
        // your last few positions, for HERE and Mapbox to match to their roads
        val way0 = synchronized(trail) {
            if (trail.isEmpty() || Geo.dist(trail.last(), p) > 15.0) { trail.add(p); while (trail.size > 5) trail.removeAt(0) }
            if (Geo.dist(trail.first(), p) > 600.0) { trail.clear(); trail.add(p) }
            trail.toList()
        }
        // (a limit for these hours only, "30 @ 22:00-06:00", the other services don't know)
        if (!n.online() || osm?.timed == true) return Answer(osm, osmName, against = routeMs != null && osm?.timed == true && SpeedVote.key(osm.ms) != SpeedVote.key(routeMs))
        val way = osm?.wayId ?: 0L
        fun tomtom() = if (n.hasKey && !n.ttDown()) tomtom.get(p, way) { TomTomRest.speedLimit(n.apiKey, p, heading) }?.ms else null
        fun mapbox() = if (n.hasMapbox && way0.size >= 2) mapbox.get(p, way) { MapboxRest.speedLimit(n.mbToken, way0) } else null
        if (pick != "auto") {
            if (routeMs != null) return Answer(osm, osmName)
            val v = (if (pick == "mapbox") mapbox() else tomtom())?.takeIf { it > 0.0 } ?: return Answer(osm, osmName)
            return Answer(of(osm, v), if (pick == "mapbox") "Mapbox" else "TomTom")
        }
        val hereKey = n.prefs.s(PreferenceKeys.HERE_KEY, "").trim()
        val photoToken = n.prefs.s(PreferenceKeys.MAPILLARY_KEY, "").trim()
        val autobahn = if (cc == "DE" && osm != null) (osm.names + osm.road).firstNotNullOfOrNull { Autobahn.roadOf(it) } else null
        val heard = coroutineScope {
            // (the route's limits are its own service's: that one isn't asked, or counted, twice)
            val tt = async(Dispatchers.IO) { if (routeMs != null && routeFrom == "tomtom") null else tomtom() }
            val mb = async(Dispatchers.IO) { if (routeMs != null && routeFrom == "mapbox") null else mapbox() }
            val hr = async(Dispatchers.IO) { if (hereKey.isEmpty() || way0.size < 2) null else here.get(p, way) { HereLimits.at(hereKey, way0) } }
            val nl = async(Dispatchers.IO) {
                if (cc != "NL" || osm?.major != true) null
                else rws.get(p, 0L) { RwsLimits.around(p) }?.let { RwsLimits.at(it, p, heading, java.time.LocalTime.now(java.time.ZoneId.of("Europe/Amsterdam")).hour) }
            }
            val ab = async(Dispatchers.IO) { autobahn?.let { Autobahn.limitAt(it, p, heading) } }
            val ph = async(Dispatchers.IO) { if (photoToken.isEmpty()) null else sign(MapillarySigns.around(photoToken, p, cc == "GB" || cc == "US"), p, heading, osm) }
            val dr = async(Dispatchers.IO) { SpeedReports.around(n.prefs, p) }
            Heard(osm, routeMs, tt.await(), hr.await(), hereSilent = hereKey.isNotEmpty() && here.answered, mapbox = mb.await(), rws = nl.await(), roadworks = ab.await(), sign = ph.await(),
                drivers = SpeedReports.votes(dr.await(), p, heading, System.currentTimeMillis(), roadworks = ab.await() != null))
        }
        val won = SpeedVote.decide(votes(heard, System.currentTimeMillis()), n.imperial) ?: return Answer(osm, osmName)
        val limit = if (won.ms == SpeedVote.NONE) Overpass.Limit(-1.0, false, osm?.road ?: "", way, osm?.names ?: emptyList(), true, noLimit = true) else of(osm, won.ms, won.estimated)
        // (only OpenStreetMap for it: as sure as the road was matched)
        val sure = if (won.winners == setOf("OSM") && osm != null && !osm.sure) Overpass.Limit(limit.ms, limit.estimated, limit.road, way, limit.names, false, noLimit = limit.noLimit) else limit
        return Answer(sure, won.winners.sorted().joinToString(", ") { if (it == "OSM") osmName else it }, won.details, routeMs != null && SpeedVote.key(won.ms) != SpeedVote.key(routeMs), won.disputed)
    }

    private fun of(osm: Overpass.Limit?, ms: Double, estimated: Boolean = false) = Overpass.Limit(ms, estimated, osm?.road ?: "", osm?.wayId ?: 0L, osm?.names ?: emptyList(), true)

    // ---- the last sign passed ----

    /** It counts while you stay on its road, 10 minutes at most. */
    private class Seen(val sign: PhotoSign, val way: Long, val road: String, val at: LL, val t: Long)
    private var seen: Seen? = null

    @Synchronized
    private fun sign(signs: List<PhotoSign>, p: LL, heading: Double, osm: Overpass.Limit?): PhotoSign? {
        val now = System.currentTimeMillis()
        val way = osm?.wayId ?: 0L; val road = osm?.road.orEmpty()
        MapillarySigns.passed(signs, p, heading)?.let { if (seen?.sign != it) seen = Seen(it, way, road, p, now) }
        val s = seen ?: return null
        val same = (way != 0L && way == s.way) || (road.isNotBlank() && road == s.road && Geo.dist(s.at, p) < 2500.0) || (way == 0L && road.isBlank() && Geo.dist(s.at, p) < 400.0)
        if (!same || now - s.t > 600_000L) { seen = null; return null }
        // (the end of a limit says nothing about what comes)
        return s.sign.takeIf { it.ms > 0 }
    }

    /** What each source said (m/s; negative: no limit; null: nothing). [hereSilent]: HERE answered, but may have named no limit. */
    class Heard(val osm: Overpass.Limit?, val route: Double? = null, val tomtom: Double? = null, val here: Double? = null, val hereSilent: Boolean = false,
        val mapbox: Double? = null, val rws: Double? = null, val roadworks: Pair<Double, Boolean>? = null, val sign: PhotoSign? = null,
        val drivers: List<SpeedVote.Vote> = emptyList())

    companion object {
        fun votes(h: Heard, now: Long): List<SpeedVote.Vote> {
            val osm = h.osm
            val posted = osm != null && !osm.estimated && osm.ms > 0.0
            val out = ArrayList<SpeedVote.Vote>()
            if (osm != null && osm.noLimit) out += SpeedVote.Vote("OSM", SpeedVote.NONE, SpeedVote.W_OSM)
            else if (osm != null && osm.ms > 0.0) out += SpeedVote.Vote("OSM", osm.ms, if (osm.estimated) SpeedVote.W_GUESS else SpeedVote.W_OSM, osm.estimated)
            fun map(name: String, v: Double?, weight: Double) {
                if (v == null) return
                // OpenStreetMap knows this value as one for other hours ("30 @ (22:00-06:00)" in the afternoon): it counts like a guess
                val otherHours = posted && abs(v - osm!!.ms) > 0.6 && osm.idle.any { abs(it - v) < 0.6 }
                out += SpeedVote.Vote(name, if (v <= 0.0) SpeedVote.NONE else v, if (otherHours) SpeedVote.W_GUESS else weight)
            }
            map("HERE", h.here, SpeedVote.W_HERE)
            // HERE knows this motorway but names no number, and nothing is posted in OpenStreetMap: no general limit
            if (h.here == null && h.hereSilent && osm != null && osm.major && !posted) map("HERE", -1.0, SpeedVote.W_HERE)
            // (TomTom has no way of saying "no limit": where OpenStreetMap does, its number is from the stretch before)
            if (osm?.noLimit != true) map("TomTom", h.tomtom, SpeedVote.W_TOMTOM)
            // Mapbox's limits are largely OpenStreetMap's: where the two agree it's one source, not two
            if (h.mapbox != null && !(osm != null && !osm.estimated && SpeedVote.key(h.mapbox) == SpeedVote.key(osm.ms))) map("Mapbox", h.mapbox, SpeedVote.W_MAPBOX)
            map("RWS", h.rws, SpeedVote.W_RWS)
            if (h.route != null && h.route > 0.0) map(Lang.t("Route", "Route"), h.route, SpeedVote.W_ROUTE)
            h.roadworks?.let { (ms, named) ->
                // maps don't know roadworks: what they say above the limit there doesn't count (a sign on a photo may be as old)
                out.removeAll { it.ms == SpeedVote.NONE || it.ms > ms + 0.5 }
                out += h.drivers
                out += SpeedVote.Vote(if (named) Lang.t("Baustelle", "Roadworks") else Lang.t("Baustelle (üblich)", "Roadworks (usual)"), ms, SpeedVote.W_ROADWORKS)
                return out
            }
            h.sign?.let { s -> SpeedVote.signWeight(if (s.seenAt > 0) now - s.seenAt else 0L).let { w -> if (w > 0.0) out += SpeedVote.Vote(Lang.t("Schild", "Sign"), s.ms, w) } }
            out += h.drivers
            return out
        }
    }
}
