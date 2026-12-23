package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class OpenTimesTest {
    private val berlin = TimeZone.getTimeZone("Europe/Berlin")
    private fun at(day: Int, h: Int, m: Int = 0) = Calendar.getInstance(berlin).apply { clear(); set(2026, Calendar.NOVEMBER, day, h, m, 0) }.timeInMillis
    private fun times(vararg r: Pair<Long, Long>) = OpenTimes(r.toList(), berlin)

    @Test fun openNowSaysUntilWhen() = assertEquals(true to "20:00", times(at(9, 8) to at(9, 20)).state(at(9, 12)))

    @Test fun closedSaysWhenItOpensToday() = assertEquals(false to "08:00", times(at(9, 8) to at(9, 20)).state(at(9, 6)))

    @Test fun closedForTheDayNamesTheNextDay() {
        val (open, at) = times(at(10, 7, 30) to at(10, 20), at(9, 8) to at(9, 20)).state(at(9, 21))
        assertFalse(open); assertEquals(OpeningHours.dayName(1) + " 07:30", at)
    }

    @Test fun roundTheClockIsOneStretch() = assertEquals(true to "", times(*Array(7) { at(9 + it, 0) to at(10 + it, 0) }).state(at(9, 12)))

    @Test fun readsTomTomsAnswerOnThePlacesOwnClock() {
        val poi = JSONObject("""{"name":"x","openingHours":{"mode":"nextSevenDays","timeRanges":[{"startTime":{"date":"2026-11-09","hour":8,"minute":0},
            "endTime":{"date":"2026-11-09","hour":20,"minute":30}}]},"timeZone":{"ianaId":"Europe/Lisbon"}}""")
        // 21:00 in Berlin is 20:00 in Lisbon
        assertEquals(true to "20:30", OpenTimes.of(poi)!!.state(at(9, 21)))
        assertFalse(OpenTimes.of(poi)!!.state(at(9, 22)).first)
    }

    @Test fun noTimesGiveNothing() {
        assertNull(OpenTimes.of(JSONObject("""{"name":"x"}""")))
        assertNull(OpenTimes.of(JSONObject("""{"openingHours":{"timeRanges":[]}}""")))
        assertTrue(OpeningHours.until(false to "").isEmpty())
    }
}
