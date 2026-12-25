package com.headunit.launcher

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Calendar
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rules for motorhomes over 3.5 t, lorries and motorcycles. */
class HeavyRulesTest {
    @After fun back() { Vehicle.trailer = false; Vehicle.heightCm = 400 }

    @Test fun tollsForAHeavyMotorhome() {
        val l = CamperTolls.along(listOf(Vignette.Need("AT", 120_000.0), Vignette.Need("SI", 400_000.0), Vignette.Need("CH", 60_000.0)), listOf(Countries.Part("DE", 0.0), Countries.Part("CH", 40_000.0), Countries.Part("AT", 100_000.0), Countries.Part("IT", 300_000.0)))
        assertEquals(listOf("CH", "AT", "SI"), l.map { it.cc }); assertEquals(40_000.0, l[0].off, 0.0); assertEquals(120_000.0, l[1].off, 0.0)
        assertTrue(CamperTolls.line(l)!!.contains("GO-Box")); assertNull(CamperTolls.line(emptyList())); assertNull(CamperTolls.rule("IT"))
    }

    @Test fun easterAndTheHolidaysOfTheLaw() {
        assertEquals(LocalDate.of(2027, 3, 28), LorryBans.easter(2027)); assertEquals(LocalDate.of(2026, 4, 5), LorryBans.easter(2026)); assertEquals(LocalDate.of(2028, 4, 16), LorryBans.easter(2028))
        assertEquals("Karfreitag", LorryBans.holiday(LocalDate.of(2027, 3, 26))!!.first); assertEquals("Fronleichnam", LorryBans.holiday(LocalDate.of(2027, 5, 27))!!.first)
        // Epiphany isn't one of them
        assertNull(LorryBans.holiday(LocalDate.of(2027, 1, 6)))
    }

    @Test fun drivingBans() {
        // Saturday evening into Sunday
        val b = LorryBans.hit(LocalDateTime.of(2027, 2, 6, 20, 0), LocalDateTime.of(2027, 2, 7, 1, 0))!!
        assertEquals(LocalDateTime.of(2027, 2, 7, 0, 0), b.from); assertEquals(22, b.to.hour)
        assertNull(LorryBans.hit(LocalDateTime.of(2027, 2, 7, 22, 0), LocalDateTime.of(2027, 2, 8, 6, 0))); assertNull(LorryBans.hit(LocalDateTime.of(2027, 2, 9, 6, 0), LocalDateTime.of(2027, 2, 9, 18, 0)))
        assertTrue(LorryBans.line(LorryBans.hit(LocalDateTime.of(2027, 11, 1, 6, 0), LocalDateTime.of(2027, 11, 1, 8, 0))!!).contains("NW"))
        val sat = LocalDateTime.of(2027, 7, 10, 9, 0)
        assertTrue(LorryBans.summer("A7", sat)!!.summer); assertNull(LorryBans.summer("A20", sat)); assertNull(LorryBans.summer("A7", sat.withHour(20))); assertNull(LorryBans.summer("A7", sat.plusDays(2))); assertNull(LorryBans.summer("A7", sat.minusMonths(2)))
    }

    private val min = 60_000L
    private fun drive(s: DriveClock.State, minutes: Int): DriveClock.State { var x = s; val t = s.seen; for (i in 1..minutes) x = DriveClock.tick(x, t + i * min, true); return x }
    private fun rest(s: DriveClock.State, minutes: Int): DriveClock.State { var x = s; val t = s.seen; for (i in 1..minutes) x = DriveClock.tick(x, t + i * min, false); return x }

    @Test fun drivingTime() {
        var s = DriveClock.tick(DriveClock.State(), 1_000 * min, true)
        s = drive(s, 240); assertEquals(30 * 60, s.left)
        // a quarter of an hour, then half an hour: a full break in two parts
        s = drive(rest(s, 17), 10); assertTrue(s.half); assertEquals(249 * 60.0, s.block.toDouble(), 90.0)
        s = drive(rest(s, 32), 5); assertFalse(s.half); assertTrue(s.block < 6 * 60); assertEquals(254 * 60.0, s.day.toDouble(), 180.0)
        // half an hour first isn't one: it only counts as the first part
        var t = drive(DriveClock.tick(DriveClock.State(), 1_000 * min, true), 100); t = drive(rest(t, 32), 1); assertTrue(t.half); assertTrue(t.block > 99 * 60)
        assertEquals(0, drive(rest(t, 46), 1).block / 120)
        // the app was off over night
        val next = DriveClock.tick(t, t.seen + 10 * 60 * min, true); assertEquals(0, next.day)
        assertEquals(t, DriveClock.parse(t.text())); assertEquals(DriveClock.State(), DriveClock.parse("x"))
    }

    @Test fun gustsAcrossTheRoad() {
        assertEquals(60.0, SideWind.across(60.0, 270.0, 0.0), 1e-6); assertEquals(0.0, SideWind.across(60.0, 180.0, 0.0), 1e-6); assertEquals(42.4, SideWind.across(60.0, 45.0, 0.0), 0.1)
    }

    @Test fun roadsClosedToMotorcycles() {
        fun at(y: Int, m: Int, d: Int, h: Int) = Calendar.getInstance().apply { set(y, m - 1, d, h, 0, 0) }
        val sunday = at(2027, 5, 9, 12); val tuesday = at(2027, 5, 11, 12); val winter = at(2027, 1, 10, 12)
        val rule = "no @ (Apr-Oct Sa,Su,PH 08:00-20:00)"
        assertTrue(BikeBans.closed("", rule, sunday, false)); assertFalse(BikeBans.closed("", rule, tuesday, false)); assertFalse(BikeBans.closed("", rule, winter, false)); assertFalse(BikeBans.closed("", rule, at(2027, 5, 9, 21), false))
        assertTrue(BikeBans.closed("", rule, tuesday, true)); assertTrue(BikeBans.closed("", "no @ (Sa,Su,PH)", sunday, false)); assertTrue(BikeBans.closed("no", "", tuesday, false))
        assertFalse(BikeBans.closed("no", "yes @ (Mo-Fr)", tuesday, false)); assertFalse(BikeBans.closed("yes", "", tuesday, false)); assertTrue(BikeBans.closed("", "no @ (22:00-06:00)", at(2027, 5, 11, 23), false))
        assertTrue(BikeBans.closed("", "no @ (Apr 01-Oct 31: Sa,Su)", sunday, false))
    }

    @Test fun freeLorryBays() {
        val now = ParkingLive.parseIso("2026-12-25T13:46:00Z")
        fun site(id: Int, lat: Double, free: String, at: String) = """{"id":$id,"name":"Rast $id","lat":$lat,"lon":8.6,"capacity":50,"realtime_free_capacity":$free,"realtime_data_updated_at":"$at"}"""
        val l = LorryParking.parse("""{"items":[${site(1, 50.0, "12", "2026-12-25T13:36:00Z")},${site(2, 50.1, "0", "2026-12-25T09:00:00Z")},${site(3, 50.2, "null", "2026-12-25T13:36:00Z")},${site(4, 50.3, "0", "2026-12-25T13:36:00Z")}]}""", now)
        assertEquals(listOf(12, null, null, 0), l.map { it.free }); assertEquals("about 12 free", l[0].label()); assertTrue(l[3].full)
        val out = LorryParking.enrich(listOf(Nearby(Place("Autohof", "", LL(50.001, 8.6)), 10.0, "")), l) { p -> Nearby(Place("", "", p), 99.0, "") }
        assertEquals(listOf("Autohof", "Rast 4"), out.map { it.place.name }); assertEquals(12, out[0].garage!!.free)
    }

    @Test fun carParksThatAreTooLow() {
        val g = Garage("a", "A", LL(48.0, 9.0), 100, 20, maxCm = 200)
        assertFalse(g.tooLow); assertTrue(g.heightText().startsWith("max."))
        Vehicle.trailer = true; Vehicle.heightCm = 260
        assertTrue(g.tooLow); assertTrue(g.heightText().startsWith("Too low")); assertEquals("", Garage("b", "B", LL(48.0, 9.0), 100, 20).heightText())
        assertEquals(listOf("x", "low"), ParkingLive.fullLast(listOf(Nearby(Place("low", "", g.pos), 1.0, "", garage = g), Nearby(Place("x", "", g.pos), 2.0, ""))).map { it.place.name })
    }

    @Test fun whatAPitchHas() {
        val t = JSONObject("""{"capacity":"12","drinking_water":"yes","shower":"no","toilets":"yes","dog":"leashed","maxstay":"3 nights","internet_access":"wlan"}""")
        assertEquals(listOf("12 pitches", "Water", "WC", "Dogs allowed", "at most 3 nights", "Wi-Fi"), Overpass.pitchExtras(t)); assertTrue(Overpass.pitchExtras(JSONObject()).isEmpty())
    }
}
