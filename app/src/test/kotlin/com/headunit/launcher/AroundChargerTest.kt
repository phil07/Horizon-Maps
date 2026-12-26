package com.headunit.launcher

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Around a charging stop, the Dutch prices, driving slower, and a place for the car's app. */
class AroundChargerTest {
    private val a = LL(48.0, 11.0); private val b = LL(49.0, 11.0)

    @Test fun whatThereIsWithinAWalk() {
        val got = AroundCharger.parse(JSONArray("""[{"lat":48.001,"lon":11.0,"tags":{"amenity":"toilets"}},{"center":{"lat":48.0005,"lon":11.0},"tags":{"amenity":"fast_food","name":"Nordsee"}},
            {"lat":48.0008,"lon":11.0,"tags":{"shop":"bakery","name":"Backwerk"}},{"lat":48.0001,"lon":11.0,"tags":{"amenity":"cafe","name":"Kantine","access":"private"}},
            {"lat":49.0001,"lon":11.0,"tags":{"shop":"supermarket"}},{"lat":49.0002,"lon":11.0,"tags":{"leisure":"playground"}},{"lat":50.0,"lon":11.0,"tags":{"amenity":"toilets"}}]"""), listOf(a, b))
        assertEquals("Toilets · Food: Nordsee, Backwerk", got[a]); assertEquals("Shop · Playground", got[b])
        assertTrue("(around:300,48.00000,11.00000)" in AroundCharger.query(listOf(a, b)))
    }

    @Test fun dutchPrices() {
        val t = "48.00050\t11.00000\t150\t1\t0.770\t0.35\t60:0.100 120:0.000\n48.00000\t11.00100\t43\t0\t0.560\t0.00\t\n52.0\t5.0\t300\t1\t0.8\t0\t\nbroken"
        val got = ChargePrices.table(t.lineSequence(), listOf(a, b))
        assertEquals(setOf(a), got.keys); assertEquals(2, got[a]!!.size)
        val p = ChargePrices.pick(got[a]!!, 150)!!
        assertEquals(0.77, p.perKwh, 1e-9); assertEquals(0.35, p.fee, 1e-9); assertEquals(6.0, p.byTime(300), 1e-9)
    }

    @Test fun drivingSlower() {
        val l = listOf(LimitSec(0.0, 50_000.0, 100 / 3.6), LimitSec(50_000.0, 100_000.0, 0.0))
        // 50 km with no limit at 110 instead of 150 km/h
        assertEquals(50 * 60 * (60.0 / 110 - 60.0 / 150), EvModel.capSecs(l, 110.0, 1.0, 150.0), 0.5)
        assertEquals(0.0, EvModel.capSecs(l, 160.0, 1.0, 150.0), 0.0)
        assertEquals(90.0, EvModel.capped(l, 90.0, 1.1)[0].ms * 3.6 * 1.1, 1e-6); assertEquals(0.0, EvModel.capped(l, 90.0, 1.1)[1].ms, 0.0)
    }

    @Test fun aPlaceForTheCar() = assertEquals("Ladepark\nhttps://www.google.com/maps/search/?api=1&query=48.000000,11.000000", CarApp.text(Place("Ladepark", "", a)))
}
