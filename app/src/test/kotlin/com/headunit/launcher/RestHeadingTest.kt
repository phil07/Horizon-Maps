package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RestHeadingTest {
    @Test fun onlyWhereTheCarStopped() {
        val kept = RestHeading.parse("50.0,8.0,123.5")
        assertEquals(123.5, RestHeading.near(kept, LL(50.0002, 8.0))!!, 0.01)
        assertNull(RestHeading.near(kept, LL(50.002, 8.0)))
        assertNull(RestHeading.near(RestHeading.parse(null), LL(50.0, 8.0))); assertNull(RestHeading.parse("50.0,x,1"))
    }
}
