package com.headunit.launcher

import com.headunit.launcher.ui.CameraStrip
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraStripTest {
    @Test fun usedOnlyWhenSwitchedOffAndOnlyOverTheMap() {
        assertTrue(CameraStrip.wanted(keep = false, overMap = true))
        assertFalse(CameraStrip.wanted(keep = true, overMap = true))
        assertFalse(CameraStrip.wanted(keep = false, overMap = false))
    }
}
