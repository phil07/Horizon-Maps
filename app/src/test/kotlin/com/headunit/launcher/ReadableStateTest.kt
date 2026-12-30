package com.headunit.launcher

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** A setting first read on another thread while a screen is being put together (the original's crash #825). */
class ReadableStateTest {
    @Test fun aScreenAlreadyBeingMadeCanReadIt() {
        val screen = Snapshot.takeMutableSnapshot()
        try {
            val plain = mutableStateOf("a")
            assertThrows("the crash as it was", IllegalStateException::class.java) { screen.enter { plain.value } }
            val s = readableState("a")
            assertEquals("a", screen.enter { s.value }); assertEquals("a", s.value)
            s.value = "b"
            assertEquals("b", s.value); assertEquals("a", screen.enter { s.value })
        } finally { screen.dispose() }
        // made while a screen is being put together, and read outside it before that is done
        val other = Snapshot.takeMutableSnapshot()
        try { val s = other.enter { readableState("c") }; assertEquals("c", s.value); assertEquals("c", other.enter { s.value }) } finally { other.dispose() }
    }
}
