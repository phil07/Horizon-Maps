package com.headunit.launcher

import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/**
 * A place's opening times for the next seven days as TomTom's search gives them, so the list of results can say whether a shop is open.
 * [ranges] are (opens, closes) in milliseconds; [zone] is where the place is (its times are shown on its own clock).
 */
class OpenTimes(ranges: List<Pair<Long, Long>>, private val zone: TimeZone = TimeZone.getDefault()) {
    /** In order, with back-to-back ones (closing at midnight, opening again at midnight) as one stretch. */
    private val stretches: List<Pair<Long, Long>> = ArrayList<Pair<Long, Long>>().also { out ->
        for (r in ranges.sortedBy { it.first }) {
            val l = out.lastOrNull()
            if (l != null && r.first <= l.second + 60_000L) out[out.size - 1] = l.first to maxOf(l.second, r.second) else out += r
        }
    }

    /** Open at [now], and the time it next closes or opens, in the form of [OpeningHours.state]. */
    fun state(now: Long = System.currentTimeMillis()): Pair<Boolean, String> {
        stretches.firstOrNull { now >= it.first && now < it.second }?.let { return true to (if (it.second - now > 36 * 3_600_000L) "" else hm(it.second)) }
        val next = stretches.firstOrNull { it.first > now } ?: return false to ""
        val day = at(next.first)
        val today = at(now).let { it.get(Calendar.YEAR) == day.get(Calendar.YEAR) && it.get(Calendar.DAY_OF_YEAR) == day.get(Calendar.DAY_OF_YEAR) }
        return false to (if (today) "" else OpeningHours.dayName((day.get(Calendar.DAY_OF_WEEK) + 5) % 7) + " ") + hm(next.first)
    }

    private fun at(ms: Long) = Calendar.getInstance(zone).apply { timeInMillis = ms }
    private fun hm(ms: Long) = at(ms).let { String.format(java.util.Locale.US, "%02d:%02d", it.get(Calendar.HOUR_OF_DAY), it.get(Calendar.MINUTE)) }

    companion object {
        /** What a search has to ask for to get them. */
        const val ASK = "&openingHours=nextSevenDays&timeZone=iana"

        /** The times in a search result's "poi" object, or null when it has none. */
        fun of(poi: JSONObject): OpenTimes? {
            val arr = poi.optJSONObject("openingHours")?.optJSONArray("timeRanges") ?: return null
            val zone = poi.optJSONObject("timeZone")?.optString("ianaId")?.takeIf { it.isNotBlank() }?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
            val out = (0 until arr.length()).mapNotNull { i ->
                val r = arr.optJSONObject(i) ?: return@mapNotNull null
                val a = time(r.optJSONObject("startTime"), zone) ?: return@mapNotNull null
                val b = time(r.optJSONObject("endTime"), zone) ?: return@mapNotNull null
                if (b > a) a to b else null
            }
            return if (out.isEmpty()) null else OpenTimes(out, zone)
        }

        private fun time(o: JSONObject?, zone: TimeZone): Long? {
            val d = o?.optString("date").orEmpty().split("-").mapNotNull { it.toIntOrNull() }
            if (o == null || d.size != 3) return null
            return Calendar.getInstance(zone).apply { clear(); set(d[0], d[1] - 1, d[2], o.optInt("hour", 0), o.optInt("minute", 0), 0) }.timeInMillis
        }
    }
}
