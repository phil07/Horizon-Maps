package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * One drive of an electric car: when it ended, where to, how far, the battery (%) at the start, the arrival shown as it started
 * ([plan]; null when the trip ended somewhere else) and the car's own reading after it ([end]; null until there is one).
 * [charged]: charged on the way, so start and end say nothing about the use. [batt]: the car's usable battery then (kWh).
 */
internal data class EvDrive(val at: Long, val to: String, val km: Double, val from: Int, val plan: Int?, val end: Int?, val charged: Boolean, val batt: Double) {
    /** kWh per 100 km, or null when it can't be told: charged on the way, no reading, or too little used for whole percents to say much. */
    val per100: Double? get() = if (charged || end == null || km < 5.0 || from - end < 3) null else (from - end) / 100.0 * batt / km * 100.0
    /** How many points more (+) or less (-) was left than shown at the start. */
    val off: Int? get() = if (plan == null || end == null || charged) null else end - plan
}

/** What was forecast and what the drives really took (Settings › Fuel › Your electric car). The sums and the store, no Android. */
internal object EvReview {
    const val KEEP = 200

    fun read(s: String): List<EvDrive> = try {
        val a = JSONArray(s.ifBlank { "[]" })
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            fun n(k: String): Int? = if (o.has(k)) o.getInt(k) else null
            EvDrive(o.getLong("t"), o.optString("n"), o.getDouble("d"), o.getInt("a"), n("p"), n("e"), o.optBoolean("c"), o.getDouble("b"))
        }
    } catch (e: Exception) { softFail(e); emptyList() }

    fun write(l: List<EvDrive>): String = JSONArray(l.take(KEEP).map { d ->
        JSONObject().put("t", d.at).put("n", d.to).put("d", Math.round(d.km * 10) / 10.0).put("a", d.from).put("c", d.charged).put("b", d.batt)
            .apply { d.plan?.let { put("p", it) }; d.end?.let { put("e", it) } }
    }).toString()

    /** One week's use, by its Monday: the energy of all its drives over their distance, so long drives count for more. */
    class Week(val monday: Long, val per100: Double, val km: Double)

    /** The last [count] weeks that have drives to go by, the newest first. */
    fun weeks(l: List<EvDrive>, count: Int = 8): List<Week> = l.filter { it.per100 != null }.groupBy { monday(it.at) }.map { (m, ds) ->
        val km = ds.sumOf { it.km }
        Week(m, ds.sumOf { it.per100!! * it.km } / km, km)
    }.sortedByDescending { it.monday }.take(count)

    private fun monday(t: Long): Long = Calendar.getInstance().apply {
        timeInMillis = t
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -((get(Calendar.DAY_OF_WEEK) + 5) % 7))
    }.timeInMillis

    /** Over the last 20 drives with a forecast: how far off it was on average, and which way it leans (+: more left than shown). */
    fun accuracy(l: List<EvDrive>): Pair<Double, Double>? =
        l.mapNotNull { it.off }.take(20).takeIf { it.size >= 3 }?.let { o -> o.map { Math.abs(it) }.average() to o.average() }
}

/** Watches the trip under way for [EvReview]: the battery at the start, the first forecast, charging, and the reading after it. */
internal class EvReviewTrack(private val n: NavEngine) {
    private class Now(val from: Int, val driven: Double, var plan: Int? = null, var last: Int, var charged: Boolean = false)
    private var now: Now? = null
    private var seenAt = 0L

    /** For the arrival card: the battery shown as the trip started. */
    var planned by mutableStateOf<Int?>(null)
        private set

    fun all(): List<EvDrive> = EvReview.read(n.prefs.s(PreferenceKeys.EV_DRIVES, ""))
    fun clear() = n.prefs.put(PreferenceKeys.EV_DRIVES, "")

    /** A trip starts. Without a level read from the car there is nothing to compare. */
    fun begin() {
        now = null; planned = null
        if (!n.isEv || n.simMode != 0 || n.demoNext || !n.ev.evLearner() || n.ev.evNowPct() == null) return
        n.ev.evEnsureLoaded()
        val pct = Math.round(n.ev.evNowEstimatePct()).toInt()
        now = Now(pct, n.ev.evDriven, last = pct)
    }

    /** While driving: the first forecast (the heights and the weather are worked in within a few km) and whether it is charged on the way. */
    fun tick() {
        val t = now
        if (t != null) {
            if (n.simMode != 0) { now = null; return }
            if (t.plan == null && n.evPlanReady()) t.plan = n.evArrivalPct()
            val p = n.ev.evNowPct()
            if (p != null) { if (p > t.last + 1 || n.ev.evCharging()) t.charged = true; t.last = p }
        }
        fillIn()
    }

    /** The trip is over; [arrived] at its destination, or ended on the way. */
    fun done(arrived: Boolean) {
        val t = now ?: return
        now = null
        val km = (n.ev.evDriven - t.driven) / 1000.0
        if (km < 3.0) return
        if (arrived && !t.charged) planned = t.plan
        n.prefs.put(PreferenceKeys.EV_DRIVES, EvReview.write(listOf(EvDrive(System.currentTimeMillis(), n.dest?.name.orEmpty(), km, t.from, t.plan.takeIf { arrived }, null, t.charged,
            n.ev.evBatteryKwh())) + all()))
        seenAt = 0L
    }

    /** The first reading after the last drive is its end, unless the car has been driven or stood for long since (it may have been charged). */
    fun fillIn() {
        val at = EvWidget.readAt(n.prefs)
        if (at == seenAt) return
        seenAt = at
        val l = all()
        val d = l.firstOrNull()?.takeIf { it.end == null } ?: return
        if (at < d.at - 60_000L || at > d.at + 3 * 3_600_000L || EvWidget.droveAt > d.at + 180_000L || now != null || n.ev.evCharging()) return
        val pct = n.ev.evNowPct() ?: return
        n.prefs.put(PreferenceKeys.EV_DRIVES, EvReview.write(listOf(d.copy(end = pct)) + l.drop(1)))
    }
}
