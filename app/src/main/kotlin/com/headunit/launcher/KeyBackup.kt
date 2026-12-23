package com.headunit.launcher

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

/**
 * The API keys in a backup file of their own, locked with a password: the lock comes from the password (PBKDF2, 200 000 rounds), the
 * contents are sealed with AES-GCM. The same file as the app from before wrote, so its backups open here too. Slow: off the main thread.
 */
internal object KeyBackup {
    private const val FORMAT = "horizon-nav-keys"
    private const val ROUNDS = 200_000
    const val MIN_PASSWORD = 8

    class WrongPassword : Exception()

    fun save(prefs: Prefs, password: String): String = seal(prefs.keyNames.associateWith { prefs.s(it, "") }.filterValues { it.isNotBlank() }, password)

    /** Puts the keys back; returns how many. A wrong password changes nothing. */
    fun restore(prefs: Prefs, text: String, password: String): Int {
        // (only the known keys: a file can't write other settings through this)
        val got = open(text, password).filter { (k, v) -> k in prefs.keyNames && v.isNotBlank() }
        got.forEach { (k, v) -> prefs.put(k, v) }
        return got.size
    }

    private fun lock(password: String, salt: ByteArray) = SecretKeySpec(
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(password.toCharArray(), salt, ROUNDS, 256)).encoded, "AES")

    fun seal(keys: Map<String, String>, password: String): String {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also(rnd::nextBytes); val iv = ByteArray(12).also(rnd::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, lock(password, salt), GCMParameterSpec(128, iv))
        val b = Base64.getEncoder()
        return JSONObject().put("format", FORMAT).put("v", 1).put("salt", b.encodeToString(salt)).put("iv", b.encodeToString(iv))
            .put("data", b.encodeToString(c.doFinal(JSONObject(keys).toString().toByteArray()))).toString(2)
    }

    /** Throws [WrongPassword], or something else when [text] isn't such a file. */
    fun open(text: String, password: String): Map<String, String> {
        val o = JSONObject(text)
        require(o.optString("format") == FORMAT)
        val b = Base64.getDecoder()
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, lock(password, b.decode(o.getString("salt"))), GCMParameterSpec(128, b.decode(o.getString("iv"))))
        val plain = try { c.doFinal(b.decode(o.getString("data"))) } catch (e: GeneralSecurityException) { throw WrongPassword() }
        val keys = JSONObject(String(plain))
        return keys.keys().asSequence().associateWith { keys.optString(it) }
    }
}
