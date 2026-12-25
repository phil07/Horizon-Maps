package com.headunit.launcher

import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Charging prices, tolls, the car with a trailer, steep roads and an old battery level. */
class PricesTest {
    private val size = listOf(Vehicle.heightCm, Vehicle.widthCm, Vehicle.lengthCm, Vehicle.weightT10, Vehicle.axleT10)
    @After fun back() { Vehicle.trailer = false; Vehicle.heightCm = size[0]; Vehicle.widthCm = size[1]; Vehicle.lengthCm = size[2]; Vehicle.weightT10 = size[3]; Vehicle.axleT10 = size[4]; Vehicle.topSpeedMs = 0.0 }

    private fun point(watts: Int, type: String, prices: String) = """{"aegiElectricChargingPoint":{"currentType":{"value":"$type"},"availableChargingPower":[$watts],"electricEnergy":[{"energyRate":[{"ratePolicy":{"value":"adHoc"},"applicableCurrency":["EUR"],"energyPrice":[$prices]}]}]}}"""
    private fun feed(vararg p: String) = """{"payload":{"aegiEnergyInfrastructureTablePublication":{"energyInfrastructureTable":[{"energyInfrastructureSite":[{"energyInfrastructureStation":[{"refillPoint":[${p.joinToString(",")}]}]}]}]}}}"""

    @Test fun publishedPricesAreReadWithTax() {
        val l = ChargePrices.parse(feed(
            point(300000, "dc", """{"priceType":{"value":"pricePerKWh"},"value":0.64705882,"taxIncluded":false,"taxRate":19.0},{"priceType":{"value":"pricePerMinute"},"value":0.2,"taxIncluded":false,"timeBasedApplicability":{"fromMinute":30}}"""),
            point(22000, "ac", """{"priceType":{"value":"flatRate"},"value":1.0},{"priceType":{"value":"pricePerKWh"},"value":0.39}"""),
            point(22000, "ac", """{"priceType":{"value":"pricePerMinute"},"value":0.1}""")))
        assertEquals(2, l.size)
        val fast = ChargePrices.pick(l, 300)!!
        assertEquals(0.77, fast.perKwh, 1e-4)
        // 20 cents a minute without tax from the 30th minute on
        assertEquals(0.0, fast.byTime(30), 1e-9); assertEquals(10 * 0.238, fast.byTime(40), 1e-6); assertEquals(50 * 0.77 + 2.38, fast.total(50.0, 40), 1e-3)
        assertEquals(0.39, ChargePrices.pick(l, 22)!!.perKwh, 1e-9); assertEquals(1.0, ChargePrices.pick(l, 22)!!.fee, 1e-9)
        assertNull(ChargePrices.pick(l.filter { it.dc }, 11)); assertTrue(ChargePrices.parse("""{"payload":{}}""").isEmpty())
    }

    @Test fun ownPricesByNetwork() {
        val t = "EnBW 0,39; Ionity: 49 ct;Kaputt; Aral pulse=0.59"
        assertEquals(listOf("EnBW" to 0.39, "Ionity" to 0.49, "Aral pulse" to 0.59), ChargePrices.networks(t))
        assertEquals(0.39, ChargePrices.byNetwork(t, "ENBW Ladepark Rutesheim")!!.perKwh, 1e-9); assertNull(ChargePrices.byNetwork(t, "Tesla"))
    }

    private fun charger(km: Int, kw: Int = 150) = Nearby(Place("c$km", "", LL(48.0, 11.0 + km / 100.0)), km * 1000.0, "", detourMin = 0, kw = kw)
    private fun planner() = EvPlanner(DoubleArray(401) { it * 0.2 }, 400_000.0, 0.0, 60.0, 60.0, 5.0, 5.0) { a, b, _, _ -> ((b - a) / 2).toInt() }

    @Test fun cheaperChargersWithoutAnExtraStop() {
        val l = listOf(charger(200), charger(240), charger(270))
        val base = planner().plan(l)
        assertEquals(270_000.0, base.stops.single().n.dist, 1.0)
        val price = mapOf(200_000.0 to 0.2, 240_000.0 to 0.39, 270_000.0 to 0.79)
        assertEquals(240_000.0, planner().cheaper(base, l, { false }, 10) { price[it.dist] }.stops.single().n.dist, 1.0)
        // (a price that isn't known, or none cheaper: as it was)
        assertSame(base, planner().cheaper(base, l, { false }, 10) { null })
        assertSame(base, planner().cheaper(base, l, { false }, 10) { 0.5 })
    }

    @Test fun tollPricesOfTheDay() {
        val p = TollPrices.Prices(java.io.File("src/main/assets/tolls.json").readText())
        assertEquals(12.80, p.vignette("AT", LocalDate.of(2026, 12, 31))!!.value, 1e-9); assertEquals(13.0, p.vignette("AT", LocalDate.of(2027, 1, 1))!!.value, 1e-9)
        assertEquals(15.5, p.section("A 10 Tauern", LocalDate.of(2027, 7, 1))!!.value, 1e-9); assertNull(p.vignette("RO", LocalDate.of(2027, 1, 1)))
        // a year the list has no price for yet: the last one, and which year it is from
        assertEquals(null, p.vignette("SI", LocalDate.of(2027, 5, 1))!!.old); assertTrue(TollPrices.text(p.vignette("SI", LocalDate.of(2028, 5, 1))!!).endsWith("2027"))
        val t = Vignette.summary(Vignettes(listOf(Vignette.Need("AT", 0.0)), listOf("A 13 Brenner")), p, LocalDate.of(2027, 1, 1))
        assertTrue(t, Regex("13[.,]00 €").findAll(t).count() == 2)
        assertFalse(Vignette.summary(Vignettes(listOf(Vignette.Need("AT", 0.0)))).contains("€"))
    }

    @Test fun tollsFromHere() {
        fun fare(v: Double, more: String = "") = """{"price":{"type":"value","currency":"EUR","value":$v}$more}"""
        val (len, sum) = TollPrices.parseHere("""{"routes":[{"sections":[{"summary":{"length":10000},"tolls":[{"fares":[${fare(14.16)},${fare(19.0)}]},{"fares":[${fare(12.8, ""","pass":{"validityPeriod":{"period":"days","count":10}}""")}]}]},{"summary":{"length":5000}}]}]}""")!!
        assertEquals(15000.0, len, 0.1); assertEquals(14.16, sum, 1e-9)
        assertNull(TollPrices.parseHere("""{"notices":[]}""")); assertTrue(TollPrices.sameWay(101_000.0, 100_000.0)); assertFalse(TollPrices.sameWay(120_000.0, 100_000.0))
    }

    @Test fun aTrailerIsPlannedAsACarWithItsSize() {
        Vehicle.trailer = true; Vehicle.heightCm = 260; Vehicle.widthCm = 230; Vehicle.lengthCm = 1200; Vehicle.weightT10 = 35; Vehicle.axleT10 = 15; Vehicle.topSpeedMs = 80 / 3.6
        assertEquals("&vehicleHeight=2.60&vehicleWidth=2.30&vehicleLength=12.00&vehicleWeight=3500&vehicleAxleWeight=1500&vehicleMaxSpeed=80", Vehicle.tomtom())
        val req = JSONObject().also { Vehicle.valhalla(it) }; val o = req.getJSONObject("costing_options").getJSONObject("auto")
        assertEquals(2.6, o.getDouble("height"), 1e-9); assertEquals(80, o.getInt("top_speed")); assertTrue(Vehicle.sized); assertFalse(Vehicle.heavy)
        // (the old app's "trailer" is still today's lorry)
        assertEquals("towing", SettingsMigration.run(mapOf("vehicle" to "towing"))["vehicle"])
    }

    @Test fun gradients() {
        assertEquals(12.0, LorryLimits.parseIncline("12%")!!, 0.0); assertEquals(14.0, LorryLimits.parseIncline("-14 %")!!, 0.0); assertEquals(13.0, LorryLimits.parseIncline("1:8")!!, 0.0)
        assertNull(LorryLimits.parseIncline("up")); assertNull(LorryLimits.parseIncline("80%"))
    }

    @Test fun pitchFiltersAndOldBatteryLevel() {
        assertEquals("", Overpass.campNeeds(false, false, false)); assertEquals("[\"fee\"=\"no\"][\"power_supply\"][\"power_supply\"!=\"no\"]", Overpass.campNeeds(true, true, false))
        assertEquals(0.6, EvEstimate.staleKwh(1.0, 60.0), 1e-9); assertEquals(1.5, EvEstimate.staleKwh(10.0, 60.0), 1e-9); assertEquals(3.0, EvEstimate.staleKwh(50.0, 60.0), 1e-9)
    }

    @Test fun minutePricesThatStopAgain() {
        val p = ChargePrices.parse(feed(point(150000, "dc", listOf("0" to 0.0, "45" to 0.2, "345" to 0.0).joinToString(",") { (m, v) -> """{"priceType":{"value":"pricePerMinute"},"value":$v,"timeBasedApplicability":{"fromMinute":$m}}""" } +
            ""","{"priceType":{"value":"pricePerKWh"},"value":0.5}""".replaceFirst(",\"", ",")))).single().price
        assertEquals(0.0, p.byTime(45), 1e-9); assertEquals(3.0, p.byTime(60), 1e-9); assertEquals(60.0, p.byTime(600), 1e-9)
        assertEquals(0.0, ChargePrices.Price(0.5).byTime(100), 0.0)
    }
}
