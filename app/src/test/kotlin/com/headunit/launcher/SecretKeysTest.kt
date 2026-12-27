package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every key, secret and password is stored encrypted and stays out of a plain-text backup. */
class SecretKeysTest {
    /** The name says "key", but it's no secret. */
    private val harmless = setOf("CAR_SCREEN_KEY")

    private val named: Map<String, String> = PreferenceKeys::class.java.declaredFields
        .filter { it.type == String::class.java }
        .associate { it.isAccessible = true; it.name to it.get(null) as String }

    @Test fun everySecretByItsNameIsEncrypted() {
        val secrets = named.filterKeys { Regex("(^|_)(KEY|PASS|TOKEN)$|SECRET$").containsMatchIn(it) && it !in harmless }
        assertTrue("found only ${secrets.keys}", secrets.size >= 12)
        assertEquals(emptySet<String>(), secrets.filterValues { it !in Prefs.SEALED_KEYS }.keys)
    }

    @Test fun everyPasswordFieldIsEncrypted() {
        val field = Regex("password = true.*?prefs\\.put\\(PreferenceKeys\\.([A-Z_0-9]+)")
        val used = File("src/main/kotlin").walk().filter { it.extension == "kt" }
            .flatMap { f -> field.findAll(f.readText()).map { it.groupValues[1] } }.toSet()
        assertTrue("found only $used", used.size >= 6)
        assertEquals(emptySet<String>(), used.filter { named.getValue(it) !in Prefs.SEALED_KEYS }.toSet())
    }

    @Test fun aBackupHoldsSettingsButNoSecrets() {
        val all = (Prefs.SEALED_KEYS + Prefs.NOT_BACKED_UP + Prefs.SECRET_KEYS).associateWith { "x" } + mapOf("units" to "km")
        assertEquals(mapOf("units" to "km"), Prefs.forBackup(all))
        assertTrue(PreferenceKeys.FFSECRET in Prefs.SECRET_KEYS && PreferenceKeys.FFID in Prefs.SECRET_KEYS)
    }
}
