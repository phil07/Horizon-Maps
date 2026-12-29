package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportLinkTest {
    private fun inLink(s: String) = java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20").length

    @Test fun aLongReportStillFitsIntoTheLink() {
        val long = "26 Dec 14:48 · on the route · phone · guidance at 0.00 of 52.12 km\nStraße: für Ämter 🚗\n".repeat(120)
        val cut = ReportLink.fit(long)
        assertTrue("${inLink(cut)}", inLink(cut) in ReportLink.MOST - 60..ReportLink.MOST + 40)
        assertTrue(long.startsWith(cut)); assertTrue("it used to be too long", inLink(long.take(5000)) > 8000)
    }

    @Test fun aShortOneIsLeftAlone() { assertEquals("Hallo Welt\n", ReportLink.fit("Hallo Welt\n")); assertEquals("", ReportLink.fit("")) }

    @Test fun anEmojiIsNeverCutInHalf() { assertEquals("ab", ReportLink.fit("ab🚗", 13)); assertEquals("ab🚗", ReportLink.fit("ab🚗", 14)) }
}
