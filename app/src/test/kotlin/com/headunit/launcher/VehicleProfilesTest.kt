package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleProfilesTest {
    private fun car(id: String, vararg d: Pair<String, String>, full: Boolean = true) = VehicleProfiles.Car(id, id, emptyList(), mapOf(*d), full)
    private fun changes(target: VehicleProfiles.Car, others: List<VehicleProfiles.Car>, vararg now: Pair<String, String>) =
        mapOf(*now).let { n -> VehicleProfiles.changes(target, others) { n[it].orEmpty() } }

    @Test fun nothingOfTheCarBeforeIsLeftOver() {
        val petrol = car("b", "fuel_type_of_test" to "x", PreferenceKeys.FUEL_TYPE to "E10")
        val now = arrayOf(PreferenceKeys.FUEL_TYPE to "EV", PreferenceKeys.EV_CAR to "ID.3", PreferenceKeys.EV_LEARNED to "1,2", "evwidget" to "7", PreferenceKeys.EV_NOW_PCT to "63")
        val c = changes(petrol, listOf(car("a", *now)), *now)
        assertEquals("E10", c[PreferenceKeys.FUEL_TYPE])
        for (k in listOf(PreferenceKeys.EV_CAR, PreferenceKeys.EV_LEARNED, "evwidget", PreferenceKeys.EV_NOW_PCT)) assertEquals("", c[k])
    }

    @Test fun switchingThereAndBackGivesTheSameSettings() {
        val a = mapOf(PreferenceKeys.FUEL_TYPE to "EV", "evwidget" to "7", "evwidgetat" to "1700", PreferenceKeys.EV_STATE to "{\"refPct\":60}")
        val b = car("b", PreferenceKeys.FUEL_TYPE to "Diesel", PreferenceKeys.VEHICLE to "lorry")
        val now = HashMap(a)
        val kept = VehicleProfiles.Car("a", "a", emptyList(), VehicleProfiles.snapshot { now[it].orEmpty() })
        now.putAll(VehicleProfiles.changes(b, listOf(kept)) { now[it].orEmpty() })
        now.putAll(VehicleProfiles.changes(kept, listOf(b)) { now[it].orEmpty() })
        assertEquals(a, now.filterValues { it.isNotEmpty() })
    }

    @Test fun aWidgetNoCarHasKeptIsNotLost() {
        val now = arrayOf("evwidget" to "7", PreferenceKeys.EV_NOW_PCT to "63")
        assertTrue(changes(car("b"), emptyList(), *now).isEmpty())
        // (unless the car has one of its own)
        assertEquals("9", changes(car("b", "evwidget" to "9"), emptyList(), *now)["evwidget"])
    }

    @Test fun carsOfTheAppFromBeforeGetTodaysNames() {
        val old = """[{"id":"car1","name":"Golf","bt":["AA:BB"],"data":{"evlearn":"1.0,1.1","evcar":"ID.3","vehicle":"camper","veh_camper_h":"3.1"}}]"""
        val c = VehicleProfiles.read(old).single()
        assertFalse(c.full)
        assertEquals("1.0,1.1", c.data[PreferenceKeys.EV_LEARNED]); assertEquals("camper", c.data[PreferenceKeys.VEHICLE]); assertEquals("310", c.data[PreferenceKeys.CAMPER_HEIGHT]); assertNull(c.data["evlearn"]); assertNull(c.data["veh_camper_h"])
        assertEquals(listOf("AA:BB"), c.bt)
        // what it doesn't say stays as it is, and being kept again unchanged it is still a car from before
        assertNull(changes(c, emptyList(), PreferenceKeys.EV_BATTERY_KWH to "58")[PreferenceKeys.EV_BATTERY_KWH])
        assertEquals(c, VehicleProfiles.read(VehicleProfiles.write(listOf(c))).single())
    }

    @Test fun aCarFromBeforeIsConvertedOnlyOnce() {
        val once = VehicleProfiles.read("""[{"id":"car1","name":"Golf","bt":[],"data":{"evmpk":"5.5","fuelmpg":"7.0"}}]""")
        assertEquals("3.418", once.single().data[PreferenceKeys.EVMPK])
        val again = VehicleProfiles.read(VehicleProfiles.write(VehicleProfiles.read(VehicleProfiles.write(once))))
        assertEquals(once, again); assertFalse(again.single().full)
    }

    @Test fun aLorryAlreadyConvertedKeepsTheSizesSetSince() {
        // (as the versions before the motorhome came back kept it: no sizes of its own, so switching to it must not bring any)
        val c = VehicleProfiles.read("""[{"id":"car1","name":"MAN","bt":[],"data":{"vehicle":"lorry"},"v":1}]""").single()
        assertEquals(mapOf(PreferenceKeys.VEHICLE to "lorry"), c.data)
        assertTrue(changes(c, emptyList(), PreferenceKeys.VEHICLE to "lorry", PreferenceKeys.LORRY_HEIGHT to "400").isEmpty())
    }

    @Test fun todaysCarsAreReadAsWritten() {
        val c = car("a", PreferenceKeys.EV_LEARN to "false", PreferenceKeys.EV_LEARNED to "1,2")
        assertEquals(listOf(c), VehicleProfiles.read(VehicleProfiles.write(listOf(c))))
        assertTrue(VehicleProfiles.read("broken").isEmpty())
    }

    @Test fun eachCarKeepsItsAndroidAutoSizes() {
        val small = car("a", PreferenceKeys.CARSCALE to "140", PreferenceKeys.CAR_TRIP_POS to "right")
        val c = changes(small, emptyList(), PreferenceKeys.CARSCALE to "80", PreferenceKeys.CAR_TEXT_SIZE to "120")
        assertEquals("140", c[PreferenceKeys.CARSCALE]); assertEquals("right", c[PreferenceKeys.CAR_TRIP_POS]); assertEquals("", c[PreferenceKeys.CAR_TEXT_SIZE])
        assertEquals(listOf(small), VehicleProfiles.read(VehicleProfiles.write(listOf(small))))
    }

    @Test fun aCarKeptBeforeTheSizesWereItsOwnDoesNotResetThem() {
        val c = VehicleProfiles.read("""[{"id":"car1","name":"Golf","bt":[],"data":{"fuel_type":"E10"},"v":2}]""").single()
        assertTrue(c.full); assertFalse(c.screen)
        val ch = changes(c, emptyList(), PreferenceKeys.CARSCALE to "80", PreferenceKeys.EV_CAR to "ID.3")
        assertFalse(PreferenceKeys.CARSCALE in ch); assertEquals("", ch[PreferenceKeys.EV_CAR])
        assertEquals(c, VehicleProfiles.read(VehicleProfiles.write(listOf(c))).single())
    }

    @Test fun onlyCarsAreAskedAboutAndOnlyFreshPlacesKept() {
        assertTrue(CarBluetooth.isCarClass(0x400, 0x420)); assertTrue(CarBluetooth.isCarClass(0x400, 0x408))
        assertFalse(CarBluetooth.isCarClass(0x400, 0x418))   // headphones
        assertTrue(CarBluetooth.usable(0.5f, 1_000L, 200_000L))
        assertFalse(CarBluetooth.usable(8f, 1_000L, 2_000L)); assertFalse(CarBluetooth.usable(0f, 1_000L, 400_000L))
    }

    @Test fun eachCarKeepsItsArrowOrModel() {
        val own = car("a", PreferenceKeys.LOCATOR to "model", PreferenceKeys.MODEL_SHAPE to "own", PreferenceKeys.OWN_MODEL to "17|900|4.2|golf.glb")
        val c = changes(own, emptyList(), PreferenceKeys.LOCATOR to "arrow", PreferenceKeys.ARROW_COLOUR to "#FF0000")
        assertEquals("model", c[PreferenceKeys.LOCATOR]); assertEquals("", c[PreferenceKeys.ARROW_COLOUR])
        assertEquals(listOf(own), VehicleProfiles.read(VehicleProfiles.write(listOf(own))))
        // one kept before that leaves the arrow as it is
        val before = VehicleProfiles.read("""[{"id":"car1","name":"Golf","bt":[],"data":{"fuel_type":"E10"},"v":4}]""").single()
        assertTrue(before.screen); assertFalse(before.look)
        assertNull(changes(before, emptyList(), PreferenceKeys.LOCATOR to "arrow")[PreferenceKeys.LOCATOR])
    }
}
