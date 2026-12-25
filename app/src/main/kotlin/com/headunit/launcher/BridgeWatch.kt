package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

/** The Netherlands' bridges that are planned to open for ships (NDW, CC0): said when you'd get there while one is up. Main thread. */
internal class BridgeWatch(private val n: NavEngine) {
    /** A bridge is up from [from] to [to]; [sure]: it is certain, not just planned. */
    class Opening(val pos: LL, val from: Long, val to: Long, val sure: Boolean)
    class OnRoute(val off: Double, val from: Long, val to: Long, val pos: LL)

    private var route: Route? = null
    private var found by mutableStateOf<List<OnRoute>>(emptyList())
    private var dutch = false
    private var at = 0L; private var busy = false
    private val told = HashSet<String>()
    private val on get() = n.prefs.b(PreferenceKeys.BRIDGES, true)

    /** The countries of the chosen route are known. */
    fun looked(r: Route, countries: List<Countries.Part>) {
        dutch = on && (countries.any { it.cc == "NL" } || (countries.isEmpty() && n.detectedCountry.equals("NL", true)))
        route = r; found = emptyList(); at = 0L
        if (dutch) load()
    }

    private fun load() {
        val now = System.currentTimeMillis(); val r = route ?: return
        if (busy || now - at < 5 * 60_000L || !n.online() || n.simMode != 0) return
        busy = true; at = now
        n.scope.launch {
            val got = withContext(Dispatchers.IO) { place(r, FILE.get(), now) }
            busy = false
            if (route === r) found = got else if (dutch) { at = 0L; load() }
        }
    }

    private fun arrival(off: Double, r: Route): Long {
        val here = if (n.previewing) 0.0 else n.curProgress
        val left = (r.len - here).coerceAtLeast(1.0); val secs = (if (n.previewing) null else n.eta?.secs) ?: (r.time * left / r.len.coerceAtLeast(1.0))
        return maxOf(if (n.previewing) n.departAtMs else 0L, System.currentTimeMillis()) + ((off - here) / left * secs * 1000).toLong()
    }

    /** The bridges you'd find open on the way as it looks now. */
    private fun hits(r: Route): List<OnRoute> { val here = if (n.previewing) 0.0 else n.curProgress; return found.filter { it.off > here && hit(it, arrival(it.off, r)) } }

    fun line(): String? {
        val r = n.route?.takeIf { it === route } ?: return null
        val h = hits(r); val b = h.firstOrNull() ?: return null
        return Lang.t("Brückenöffnung geplant, ${span(b)}", "Bridge opening planned, ${span(b)}") + (if (h.size > 1) Lang.t(" und ${h.size - 1} weitere", " and ${h.size - 1} more") else "")
    }
    private fun span(b: OnRoute) = Clock.hm(b.from) + "–" + Clock.hm(b.to)

    /** On the road, with each position. */
    fun check() {
        val r = n.route ?: return
        if (!dutch || n.previewing || route !== r || n.simMode != 0 || n.quiet()) return
        load()
        val b = hits(r).firstOrNull { it.off - n.curProgress < WARN_M } ?: return
        if (!told.add("${b.pos.lat},${b.pos.lon}|${b.from}")) return
        val d = b.off - n.curProgress
        n.raiseAlert("bridge", Lang.t("Brücke in ${Geo.fmtDist(d, n.imperial)} wohl offen", "Bridge in ${Geo.fmtDist(d, n.imperial)} probably open"), 12_000, force = true, sub = Lang.t("Geplant ${span(b)}", "Planned ${span(b)}"))
        n.speak(L.spoken { Lang.t("Die Brücke in ${Geo.spoken(d, n.imperial)} öffnet wahrscheinlich gerade für Schiffe, wenn du ankommst.", "The bridge in ${Geo.spoken(d, n.imperial)} is likely to be open for ships when you get there.") }, true)
    }

    companion object {
        private const val WARN_M = 6000.0
        private val FILE = LiveFile("https://opendata.ndw.nu/planningsfeed_brugopeningen.xml.gz", 5 * 60_000L, gz = true) { p, now -> parse(p, now) }

        fun parse(p: XmlPullParser, now: Long): List<Opening> {
            val out = ArrayList<Opening>()
            Datex.read(p) { r ->
                val pos = r.point("pointByCoordinates") ?: return@read
                val from = Datex.time(r.first("overallStartTime")); val to = Datex.time(r.first("overallEndTime"))
                if (r.first("generalNetworkManagementType") == "bridgeSwingInOperation" && from > 0 && to > now && from < now + 12 * 3600_000L && to - from < 3600_000L) out += Opening(pos, from, to, r.first("probabilityOfOccurrence") == "certain")
            }
            return out
        }

        /** The openings on [r]'s line, in order. The point is the middle of the bridge, so the road is close to it. */
        fun place(r: Route, all: List<Opening>, now: Long): List<OnRoute> = all.filter { it.to > now }.groupBy { it.pos }.flatMap { (p, os) ->
            val off = RouteExtras.project(r, p, 30.0)?.first; if (off == null) emptyList() else os.map { OnRoute(off, it.from, it.to, p) }
        }.sortedWith(compareBy({ it.off }, { it.from }))

        /** Whether someone there at [arrive] stands before the open bridge (with a minute's leeway before it opens). */
        fun hit(b: OnRoute, arrive: Long): Boolean = arrive in b.from - 60_000L..b.to
    }
}
