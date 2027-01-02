package com.headunit.launcher

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Whether the destination is still open when you get there: a line in the route options, and a note once on the road when that gets worse. Main thread. */
internal class ClosingWatch(private val n: NavEngine) {
    private var place: Place? = null
    private var times by mutableStateOf<OpenTimes?>(null)
    /** How bad it was when last shown: 0 open, 1 closing soon after, 2 closed. */
    private var told = 0
    private var failedAt = 0L
    private var since = 0L

    private val on get() = n.prefs.b(PreferenceKeys.CLOSING_NOTE, true)

    /** The route is a new one: looks up the hours when it goes somewhere else than the last. */
    fun look() {
        val d = n.dest
        if (d == place && (failedAt == 0L || SystemClock.elapsedRealtime() - failedAt < 120_000L)) return
        if (d != place) { told = 0; since = SystemClock.elapsedRealtime() }
        place = d; times = d?.open; failedAt = 0L
        if (d == null || !on || times != null || !asks(d)) return
        if (!n.online()) { failedAt = SystemClock.elapsedRealtime(); return }
        val here = n.fix?.pos
        n.scope.launch {
            try {
                val got = withContext(Dispatchers.IO) { ask(d, here) }
                if (place == d) times = got
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { softFail(e); if (place == d) failedAt = SystemClock.elapsedRealtime() }
        }
    }

    /** Not for what has no opening hours, and nobody's home is looked up: an address, a contact, Home and Work. */
    private fun asks(d: Place): Boolean = d.name.isNotBlank() && d.addressKey.isEmpty() && !ContactPlaces.isContact(d) &&
        listOfNotNull(n.places.slot("home"), n.places.slot("work")).none { Geo.dist(it.pos, d.pos) < 60.0 }

    /** OpenStreetMap's hours of the place with this name, on its own clock. Not for the main thread. */
    private fun ask(d: Place, here: LL?): OpenTimes? {
        val hours = PlaceInfo.lookup(d.pos, d.name)?.takeIf { it.named }?.hours?.takeIf { OpeningHours.parse(it) != null } ?: return null
        val cc = Countries.at(d.pos)
        val zone = zoneOf(cc, here == null || Geo.dist(here, d.pos) > 300_000.0) ?: return null
        val now = System.currentTimeMillis()
        // (public holidays only where the place says something about them: most leave it out)
        val off = if (cc == null || !n.prefs.b(PreferenceKeys.HOLIDAY_HINT, true) || !Regex("\\bPH\\b").containsMatchIn(hours)) emptySet() else try {
            (0L..7L).map { LocalDate.now(zone.toZoneId()).plusDays(it) }.filter { PublicHolidays.on(cc, it)?.regions?.isEmpty() == true }.toSet()
        } catch (e: Exception) { emptySet() }
        return OpenTimes.ofOsm(hours, now, zone, off)
    }

    /** When you'd be there as it looks now; null: not known yet. */
    private fun arrival(): Long? {
        val now = System.currentTimeMillis()
        if (!n.previewing) return n.eta?.let { now + (it.secs * 1000).toLong() }
        val r = n.route ?: return null
        return maxOf(n.departAtMs, now) + ((r.time + n.charge.extraSecs(r)) * 1000).toLong()
    }

    private fun now(): Pair<OpenTimes.Arrival, Long>? {
        if (!on || n.dest == null || n.dest != place) return null
        val at = arrival() ?: return null
        return times?.arriving(at)?.takeIf { level(it) > 0 }?.let { it to at }
    }

    /** The route options' line. */
    fun line(): String? = now()?.let { (a, at) -> text(a, at) }
    val warns: Boolean get() = now() != null

    /** With each position. What the route options showed isn't said again on the road, unless it got worse. */
    fun check() {
        // (a new destination waits for its route, and a moment for the time to it: until then that is the old one's)
        if (n.dest != place) return
        look()
        if (n.route == null || n.simMode != 0 || n.quiet() || SystemClock.elapsedRealtime() - since < 5_000L) return
        val (a, at) = now() ?: return
        val l = level(a)
        if (l <= told) return
        told = l
        if (!n.previewing) n.raiseAlert("closing", n.dest?.name.orEmpty(), 12_000, force = true, sub = text(a, at))
    }

    /** The trip starts: what the route options showed has been seen. */
    fun started() { told = maxOf(told, now()?.let { level(it.first) } ?: 0) }

    companion object {
        /** Closing this soon after you get there is worth a word. */
        const val TIGHT_MIN = 30

        fun level(a: OpenTimes.Arrival): Int = if (!a.open) 2 else if (a.left < TIGHT_MIN) 1 else 0

        fun text(a: OpenTimes.Arrival, at: Long): String = if (a.open) {
            if (a.left < 1) Lang.t("Schließt gerade, wenn du ankommst", "Closes just as you arrive")
            else Lang.t("Schließt ${a.left} Min. nach deiner Ankunft", "Closes ${a.left} min after you arrive")
        } else Lang.t("Geschlossen bei deiner Ankunft um ${Clock.hm(at)}", "Closed when you arrive at ${Clock.hm(at)}") +
            (if (a.opens.isBlank()) "" else " · " + L.t("opens {0}", a.opens))

        /**
         * The clock the hours in country [cc] go by; null when it can't be told. The phone's own when the country has it (and, in a country with
         * several, when the place isn't [far]).
         */
        fun zoneOf(cc: String?, far: Boolean, own: TimeZone = TimeZone.getDefault(), now: Long = System.currentTimeMillis(),
                   zones: List<TimeZone> = cc?.let { zonesIn(it) }.orEmpty()): TimeZone? {
            if (zones.isEmpty()) return own.takeIf { !far }
            val offs = zones.map { it.getOffset(now) }.distinct()
            return when {
                offs.size == 1 -> if (offs[0] == own.getOffset(now)) own else zones[0]
                far || own.getOffset(now) !in offs -> null
                else -> own
            }
        }

        private fun zonesIn(cc: String): List<TimeZone> = try {
            android.icu.util.TimeZone.getAvailableIDs(android.icu.util.TimeZone.SystemTimeZoneType.CANONICAL_LOCATION, cc, null).map { TimeZone.getTimeZone(it) }
        } catch (e: Throwable) { emptyList() }
    }
}
