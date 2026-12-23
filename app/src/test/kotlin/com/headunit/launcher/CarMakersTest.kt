package com.headunit.launcher

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class CarMakersTest {
    private val t = java.time.Instant.parse("2026-12-20T10:00:00Z").toEpochMilli()

    @Test fun volvo() {
        fun v(value: String, unit: String = "") = """{"status":"OK","value":$value,"unit":"$unit","updatedAt":"2026-12-20T10:00:00Z"}"""
        val r = VolvoCloud.parse("""{"batteryChargeLevel":${v("50.5")},"electricRange":${v("100", "mi")},"chargingStatus":${v("\"CHARGING\"")},"estimatedChargingTimeToTargetBatteryChargeLevel":${v("40")}}""")
        assertEquals(CloudReading(51, 161, true, 40, t), r)
        assertNull(VolvoCloud.parse("""{"batteryChargeLevel":{"status":"ERROR","code":"PROPERTY_NOT_FOUND"}}"""))
    }

    @Test fun bmw() {
        val r = BmwCloud.parse("""{"telematicData":{"vehicle.drivetrain.batteryManagement.header":{"timestamp":"2026-12-20T10:00:00.000Z","unit":"%","value":"73"},
            "vehicle.drivetrain.electricEngine.kombiRemainingElectricRange":{"value":null},"vehicle.drivetrain.lastRemainingRange":{"unit":"km","value":"287"},
            "vehicle.drivetrain.electricEngine.charging.status":{"value":"NOCHARGING"},"vehicle.drivetrain.electricEngine.charging.timeRemaining":{"value":"12"}}}""")
        assertEquals(CloudReading(73, 287, false, null, t), r)
        assertNull(BmwCloud.parse("""{"telematicData":{}}"""))
    }

    @Test fun bmwTakesOnlyItsOwnLivingContainer() {
        val j = JSONObject("""{"containers":[{"name":"Other","containerId":"a"},{"name":"Horizon Nav","containerId":"b","state":"INACTIVE"},{"name":"Horizon Nav","containerId":"c","state":"ACTIVE"}]}""")
        assertEquals("c", BmwCloud.own(j))
    }

    @Test fun smartcar() {
        val level = """{"data":{"id":"x","attributes":{"code":"tractionbattery-stateofcharge","body":{"unit":"percent","value":78}},"meta":{"oemUpdatedAt":$t}}}"""
        assertEquals(CloudReading(78, 300, true, null, t), SmartcarCloud.parse(level, """{"body":{"unit":"km","value":300.2}}""", """{"value":true}"""))
        assertEquals(CloudReading(78, null, false, null, t), SmartcarCloud.parse(level, null, null))
    }

    @Test fun refusalsSayWhy() {
        val r = CloudHttp.refused("BMW", Http.Reply(400, """{"error":"invalid_grant","error_description":"Token expired"}"""))
        assertEquals("invalid_grant", r.error); assertEquals("BMW: HTTP 400 (Token expired)", r.message)
        assertEquals("", CloudHttp.refused("Volvo", Http.Reply(500, "<html>")).error)
    }

    @Test fun onlyNewsCounts() {
        val min = 60_000L; val now = 1_000 * min
        fun news(at: Long, read: Long, widget: Boolean = false, drove: Long = 0) = EvWidget.cloudIsNews(now - at * min, now - read * min, widget, if (drove == 0L) 0L else now - drove * min, now)
        assertTrue(news(at = 5, read = 30))
        assertFalse("the widget comes first", news(at = 1, read = 5, widget = true))
        assertFalse("older than what's known", news(at = 40, read = 30))
        assertFalse("from before the last stretch driven", news(at = 20, read = 30, drove = 1))
        assertTrue("better than nothing", news(at = 20, read = 500, drove = 1))
    }
}
