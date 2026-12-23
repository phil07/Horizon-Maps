package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyTestTest {
    private fun state(code: Int) = KeyTest.verdict(Http.Reply(code, ""), "ok").first

    @Test fun onlyARefusalBlamesTheKey() {
        assertEquals(KeyTest.State.OK, state(200))
        assertEquals(KeyTest.State.REFUSED, state(401)); assertEquals(KeyTest.State.REFUSED, state(403))
        assertEquals(KeyTest.State.UNSURE, state(429)); assertEquals(KeyTest.State.UNSURE, state(503)); assertEquals(KeyTest.State.UNSURE, state(400))
        assertEquals(KeyTest.State.REFUSED, KeyTest.verdict(Http.Reply(400, """{"error":{"type":"OAuthException","code":190}}"""), "ok").first)
    }

    @Test fun tankerkoenigSaysItInTheAnswer() {
        assertEquals(KeyTest.State.OK, KeyTest.tankerkoenig(Http.Reply(200, """{"ok":true,"stations":[]}""")).first)
        val bad = KeyTest.tankerkoenig(Http.Reply(200, """{"ok":false,"message":"apikey nicht angegeben"}"""))
        assertEquals(KeyTest.State.REFUSED, bad.first); assertTrue(bad.second.contains("nicht angegeben"))
        assertEquals(KeyTest.State.UNSURE, KeyTest.tankerkoenig(Http.Reply(502, "<html>")).first)
    }
}
