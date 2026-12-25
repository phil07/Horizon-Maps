package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class KeyBackupTest {
    @Test fun thereAndBack() {
        val keys = mapOf("a" to "first example", "b" to "zweites Beispiel äöü")
        val file = KeyBackup.seal(keys, "correct horse")
        assertFalse(file.contains("example"))
        assertEquals(keys, KeyBackup.open(file, "correct horse"))
        assertThrows(KeyBackup.WrongPassword::class.java) { KeyBackup.open(file, "correct house") }
    }

    /** A file in the earlier version's format, made outside the app. */
    @Test fun filesFromBefore() = assertEquals(mapOf("mapboxtoken" to "example"), KeyBackup.open("""{"format": "horizon-nav-keys", "v": 1, "salt": "AAECAwQFBgcICQoLDA0ODw==", "iv": "AAECAwQFBgcICQoL", "data": "sgBo/RF9eJiIBHlzlEb2hyP7gE2J5GxFnz5OY+MN8IXrn4J1gQ6m0zYm"}""", "Prüfung-42"))

    /** In the ordinary backup they're one locked text beside the settings. */
    @Test fun insideABackup() {
        val file = org.json.JSONObject().put("lang", "de").put("__keys", KeyBackup.seal(mapOf("a" to "first example"), "correct horse")).toString(1)
        assertFalse(file.contains("example"))
        assertEquals(mapOf("a" to "first example"), KeyBackup.open(Backup.lockedKeys(file)!!, "correct horse"))
        org.junit.Assert.assertNull(Backup.lockedKeys("{\"lang\":\"de\"}")); org.junit.Assert.assertNull(Backup.lockedKeys("nonsense"))
    }

    @Test fun anotherFile() { assertThrows(IllegalArgumentException::class.java) { KeyBackup.open("{\"favs\": \"[]\"}", "whatever") } }
}
