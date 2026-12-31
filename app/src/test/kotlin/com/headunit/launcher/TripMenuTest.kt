package com.headunit.launcher

import com.headunit.launcher.car.CarHands
import com.headunit.launcher.car.TripMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripMenuTest {
    @Test fun aKnobCarThatOncePassedOnATapStillGetsAndroidAutosLists() {
        assertFalse(CarHands.touch(tapsSeen = true, cardsOnMap = false))
        assertFalse(CarHands.touch(tapsSeen = false, cardsOnMap = true))
        assertTrue(CarHands.touch(tapsSeen = true, cardsOnMap = true))
    }

    @Test fun theStopsOfferedSuitTheVehicleAndLeaveRoomForSearch() {
        assertEquals(listOf("fuel", "services", "charging", "food", "parking"), TripMenu.kinds(noFuel = false, lorry = false, camps = false))
        assertEquals(listOf("services", "charging", "food", "parking"), TripMenu.kinds(noFuel = true, lorry = false, camps = false))
        assertEquals("lorrypark", TripMenu.kinds(noFuel = false, lorry = true, camps = false).last())
        assertEquals("camp", TripMenu.kinds(noFuel = false, lorry = false, camps = true).last())
        // (Android Auto allows six rows while driving, and Search is the last of them)
        assertTrue(TripMenu.kinds(noFuel = false, lorry = false, camps = false).size <= 5)
    }
}
