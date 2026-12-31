package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class ThenTurnTest {
    @Test fun `it says how far on the turn after is, #887`() {
        assertEquals("Then turn left in 150 m · Mill Lane", ThenTurn.words("TURN_LEFT", 0, "Mill Lane", 150.0, false))
        assertEquals("Then turn left in 150 m", ThenTurn.words("TURN_LEFT", 0, "", 150.0, false))
        assertEquals("Then turn left onto Mill Lane", ThenTurn.words("TURN_LEFT", 0, "Mill Lane", 0.0, false))
        assertEquals("Then A3057 in 150 m", ThenTurn.road("A3057", 150.0, false))
    }
}
