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

    @Test fun aMotorhomeKeepsItsSizes() {
        val n = run("vehicle" to "camper", "veh_camper_h" to "3,15", "veh_camper_kg" to "4250", "veh_camper_axlekg" to "2300", "veh_camper_max" to "90")
        assertEquals("camper", n["vehicle"]); assertEquals("315", n["camperh"]); assertEquals("43", n["campert"]); assertEquals("23", n["camperaxle"])
        assertEquals("230", n["camperw"]); assertEquals("700", n["camperl"]); assertEquals("90", n["top_speed"]); assertEquals("kmh", n["top_speed_unit"])
        assertFalse(n.keys.any { it.startsWith("veh_") }); assertSame(n, SettingsMigration.run(n))
        // sizes left over from an update that dropped the motorhome: kept for it, and the vehicle chosen since stays
        val late = SettingsMigration.run(mapOf("vehicle" to "car", "veh_camper_h" to "2.9"))
        assertEquals(mapOf("vehicle" to "car", "camperh" to "290"), late)
        // a trailer was a lorry, with the smaller sizes of then
        assertEquals("260", run("vehicle" to "trailer")["lorryh"]); assertEquals("lorry", run("vehicle" to "trailer")["vehicle"])
        assertNull(run("vehicle" to "car")["top_speed"])
    }

    /** Leftovers of the motorhome in settings that are today's already: the numbers beside them stay as they are. */
    @Test fun leftoversDoNotConvertAnythingTwice() {
        val now = mapOf("evmpk" to "3.418", "fuelmpg" to "40.35", "evlearn" to "false", "evlearned" to "1.0,1.1", "evwidget" to "12", "evcharge" to "80", "vehicle" to "car")
        assertEquals(now + ("camperaxle" to "21"), SettingsMigration.run(now + ("veh_camper_axlekg" to "2100") + ("veh_camper_max" to "100")))
        assertEquals(now + ("cartheme" to "sun"), SettingsMigration.run(now + ("carsun" to "true")))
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

    /** The phone's road name size is in % of what suits the screen now. */
    @Test fun theRoadNameSizeIsConvertedOnce() {
        try {
            SettingsMigration.density = 2.625f
            assertEquals(mapOf("vehicle" to "car", "evmpk" to "3.5", "roadnamepct" to "95"), SettingsMigration.run(mapOf("vehicle" to "car", "evmpk" to "3.5", "roadnamesize" to "200")))
            assertEquals(emptyMap<String, String>(), SettingsMigration.run(mapOf("roadnamesize" to "100")))
            val now = mapOf("roadnamepct" to "95"); assertSame(now, SettingsMigration.run(now))
        } finally { SettingsMigration.density = 1f }
    }
}
