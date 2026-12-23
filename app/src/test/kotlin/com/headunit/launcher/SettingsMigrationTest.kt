package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class SettingsMigrationTest {
    private fun run(vararg p: Pair<String, String>) = SettingsMigration.run(mapOf("arrowmerged" to "true") + p)

    @Test fun oldNamesAndValuesBecomeTodays() {
        val n = run("cam_warn_mode" to "chime", "voiceOut" to "speaker", "junction_zoom" to "further", "turnCardWidth" to "150", "car_hide_search" to "true")
        assertEquals("chime", n["camhow"]); assertEquals("phone", n["voiceout"]); assertEquals("-1", n["junctionzoom"])
        assertEquals("130", n["turnwidth"]); assertEquals("false", n["car_mapui"])
        assertNull(n["cam_warn_mode"])
    }

    @Test fun unitsAreConverted() {
        val n = run("evmpk" to "5.5", "fuelmpg" to "7,0", "avoid_motorway_mode" to "short", "avoid_motorway_km" to "30")
        assertEquals(1.0 / 5.5, 1.0 / (n["evmpk"]!!.toDouble() * 1.609344), 1e-3)
        assertEquals(7.0, 282.481 / n["fuelmpg"]!!.toDouble(), 1e-2)
        assertEquals("30000", n["avoid_motorway_under"]); assertEquals("true", n["avoid_motorway_short"]); assertEquals("false", n["avoid_motorway"])
    }

    @Test fun theBatteryWidgetAndTheKeysStayAsTheyAre() {
        val keep = mapOf("evwidget" to "12", "evwidgetat" to "1700000000000", "evwidgetprov" to "a/b", "evnow" to "63", "apikey" to "x", "evcharge" to "80")
        val n = SettingsMigration.run(keep + ("arrowmerged" to "true"))
        for ((k, v) in keep) assertEquals(v, n[k])
    }

    @Test fun theSecondRunChangesNothing() {
        val once = run("evmpk" to "5.5", "savedicon" to "200", "evlearn" to "{\"a\":1}")
        assertFalse(SettingsMigration.needed(once))
        assertSame(once, SettingsMigration.run(once))
        assertEquals("100", once["savediconsize"]); assertEquals("{\"a\":1}", once["evlearned"]); assertNull(once["evlearn"])
    }

    @Test fun theTickedNetworksStayTicked() {
        val n = SettingsMigration.run(mapOf("charger_only_ops" to "tesla,ionity"))
        assertEquals(setOf("ionity", "tesla"), n["evprefops"]!!.split(',').toSet())
        assertEquals("true", n["evprovidersonly"]); assertEquals("", n["evproviders"].orEmpty()); assertNull(n["charger_only_ops"])
        assertNull(SettingsMigration.run(mapOf("charger_only_ops" to ""))["evprovidersonly"])
    }

    @Test fun typedNetworksAreSortedOnce() {
        val once = SettingsMigration.run(mapOf("evproviders" to "Ionity, Stadtwerke Musterstadt"))
        assertEquals("ionity", once["evprefops"]); assertEquals("Stadtwerke Musterstadt", once["evproviders"]); assertEquals("true", once["evprovidersonly"])
        assertEquals(once, SettingsMigration.run(once))
        val off = mapOf("evproviders" to "Ionity", "evprovidersonly" to "false")
        assertEquals(off, SettingsMigration.run(off))
    }

    @Test fun sunTimesOnAndroidAutoCarryOver() {
        assertEquals("sun", run("carsun" to "true")["cartheme"]); assertEquals("sun", run("carsun" to "true", "cartheme" to "car")["cartheme"])
        assertEquals("night", run("carsun" to "true", "cartheme" to "night")["cartheme"])
        assertNull(run("carsun" to "false")["cartheme"]); assertNull(run("carsun" to "true")["carsun"])
    }

    @Test fun theMapsChargerFilterCarriesOver() {
        assertEquals("150", run("chgfilterkw" to "300")["evminkw"])
        assertNull(run("chgfilterkw" to "0")["evminkw"])
        assertEquals("50", run("chgfilterkw" to "22", "evminkw" to "50")["evminkw"])
    }

    @Test fun aValueSavedUnderTodaysNameWins() = assertEquals("both", run("camhow" to "both", "cam_warn_mode" to "chime")["camhow"])
}
