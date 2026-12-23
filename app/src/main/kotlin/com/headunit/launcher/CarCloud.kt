package com.headunit.launcher

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/**
 * The battery level from the car maker's account, for when neither the widget nor Android Auto gives one: before the drive, while
 * parked, while charging. The driver signs in on the maker's page with their own account and own (free) developer keys, which stay on
 * the device; there's no server of ours in between. The servers themselves: CarMakers.kt.
 */
internal object CarCloud {
    /** Where the sign-in page comes back to (also in the manifest). */
    const val REDIRECT = "horizonnav://cloud"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    /** One thing at a time: a refresh token works only once with some makers, so two requests must never use the same one. */
    private val busy = Mutex()
    private var signingIn: Job? = null

    /** For Settings: what's going on or went wrong ("" before anything happened). */
    var status by mutableStateOf("")
        private set

    fun signedIn(p: Prefs): Boolean = when (CarMaker.of(p)) {
        null -> false
        CarMaker.SMARTCAR -> p.s(PreferenceKeys.CLOUD_SC_USER, "").isNotBlank()
        else -> p.s(PreferenceKeys.CLOUD_REFRESH, "").isNotBlank()
    }

    private fun id(p: Prefs) = p.s(PreferenceKeys.CLOUD_ID, "").trim()
    private fun secret(p: Prefs) = p.s(PreferenceKeys.CLOUD_SECRET, "").trim()
    private fun basic(p: Prefs) = "Basic " + Base64.encodeToString("${id(p)}:${secret(p)}".toByteArray(), Base64.NO_WRAP)
    private fun keysOk(p: Prefs, m: CarMaker) = id(p).isNotEmpty() && (!m.needsSecret || secret(p).isNotEmpty()) && (!m.needsVcc || p.s(PreferenceKeys.CLOUD_VCC, "").isNotBlank())

    /** Another maker (null: none). The keys and the sign-in belong to the one before, and must never be sent to the new one. */
    fun choose(p: Prefs, m: CarMaker?) {
        if (m == CarMaker.of(p)) return
        leave(p) {
            for (k in listOf(PreferenceKeys.CLOUD_ID, PreferenceKeys.CLOUD_SECRET, PreferenceKeys.CLOUD_VCC)) p.put(k, "")
            p.put(PreferenceKeys.CLOUD, m?.id ?: "none")
        }
    }

    // ---- signing in and out ----

    private fun random(bytes: Int) = b64(ByteArray(bytes).also { SecureRandom().nextBytes(it) })
    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    private fun challenge(verifier: String) = b64(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))

    /** Opens the maker's sign-in page in the browser. */
    fun signIn(ctx: Context, p: Prefs) {
        val m = CarMaker.of(p) ?: return
        if (!keysOk(p, m)) { status = Lang.t("Bitte erst alle Felder ausfüllen", "Please fill in all the fields first"); return }
        signingIn?.cancel()
        if (m == CarMaker.BMW) { signingIn = scope.launch { trySignIn(ctx, p) { bmwSignIn(ctx, p) } }; return }
        val state = random(16); val verifier = random(48)
        p.put(PreferenceKeys.CLOUD_STATE, state); p.put(PreferenceKeys.CLOUD_VERIFIER, verifier)
        status = Lang.t("Anmeldung im Browser …", "Signing in in the browser …")
        if (!browse(ctx, if (m == CarMaker.VOLVO) VolvoCloud.loginUrl(id(p), state, challenge(verifier)) else SmartcarCloud.loginUrl(id(p), state)))
            status = Lang.t("Kein Browser gefunden", "No browser found")
    }

    private fun browse(ctx: Context, url: String): Boolean =
        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e: Exception) { false }

    /** Does [signIn], then reads the battery for the first time; says so when it fails. */
    private suspend fun trySignIn(ctx: Context, p: Prefs, signIn: suspend () -> Unit) {
        try {
            signIn()
            p.put(PreferenceKeys.CLOUD_CAR, VehicleProfiles.activeId(p))
            refresh(p, force = true)
            start(ctx)
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: Exception) { status = Lang.t("Anmeldung fehlgeschlagen: ", "Sign-in failed: ") + e.message.orEmpty() }
    }

    /** The browser came back to [REDIRECT]. True when [i] was that (also when the sign-in failed). */
    fun handle(ctx: Context, p: Prefs, i: Intent?): Boolean {
        val u = i?.data ?: return false
        if (u.scheme != "horizonnav" || u.host != "cloud") return false
        val m = CarMaker.of(p) ?: return true
        val asked = p.s(PreferenceKeys.CLOUD_STATE, ""); val verifier = p.s(PreferenceKeys.CLOUD_VERIFIER, "")
        // (an old link opened again, or one this app never asked for)
        if (asked.isBlank() || u.getQueryParameter("state") != asked) return true
        p.put(PreferenceKeys.CLOUD_STATE, ""); p.put(PreferenceKeys.CLOUD_VERIFIER, "")
        val code = u.getQueryParameter("code"); val user = u.getQueryParameter("userId") ?: u.getQueryParameter("user_id")
        if (code == null) { status = Lang.t("Anmeldung abgebrochen", "Sign-in cancelled"); return true }
        status = Lang.t("Anmeldung läuft …", "Signing in …")
        signingIn = scope.launch {
            trySignIn(ctx.applicationContext, p) {
                busy.withLock {
                    forget(p)
                    if (m == CarMaker.SMARTCAR) {
                        if (user.isNullOrBlank()) throw java.io.IOException(Lang.t("Keine Nutzer-ID von Smartcar", "No user ID from Smartcar"))
                        SmartcarCloud.findCar(p, token(p, m), user)
                        p.put(PreferenceKeys.CLOUD_SC_USER, user)
                    } else keep(p, VolvoCloud.token(basic(p), mapOf("grant_type" to "authorization_code", "code" to code, "redirect_uri" to REDIRECT, "code_verifier" to verifier)))
                }
            }
        }
        return true
    }

    /** BMW gives a short code, which the driver enters on BMW's page; meanwhile the app keeps asking whether that has happened. */
    private suspend fun bmwSignIn(ctx: Context, p: Prefs) {
        status = Lang.t("Verbinde mit BMW …", "Connecting to BMW …")
        val verifier = random(48)
        val o = BmwCloud.deviceCode(id(p), challenge(verifier))
        val until = System.currentTimeMillis() + o.optLong("expires_in", 300L) * 1000L
        var waitS = o.optLong("interval", 5L).coerceAtLeast(3L)
        status = Lang.t("Diesen Code im Browser eingeben: ", "Enter this code in the browser: ") + o.getString("user_code")
        browse(ctx, o.optString("verification_uri_complete").ifBlank { o.optString("verification_uri") })
        while (System.currentTimeMillis() < until) {
            delay(waitS * 1000L)
            val got = try {
                BmwCloud.token(id(p), mapOf("grant_type" to "urn:ietf:params:oauth:grant-type:device_code", "device_code" to o.getString("device_code"), "code_verifier" to verifier))
            } catch (e: Refused) {
                when {
                    e.error == "authorization_pending" || (e.error.isEmpty() && e.code == 400) -> continue
                    e.error == "slow_down" -> { waitS += 5; continue }
                    else -> throw e
                }
            } catch (e: java.io.IOException) { continue }   // (no signal for a moment)
            busy.withLock { forget(p); keep(p, got) }
            return
        }
        throw java.io.IOException(Lang.t("Der Code ist abgelaufen", "The code has expired"))
    }

    fun signOut(p: Prefs) = leave(p) { }

    /** Ends the sign-in at the maker's too where that's possible, forgets it here, and then does [after]. */
    private fun leave(p: Prefs, after: () -> Unit) {
        signingIn?.cancel()
        val m = CarMaker.of(p)
        val was = signedIn(p)
        if (was) status = Lang.t("Abmelden …", "Signing out …")
        scope.launch {
            busy.withLock {
                val ended = !was || try {
                    when (m) {
                        CarMaker.VOLVO -> VolvoCloud.revoke(basic(p), p.s(PreferenceKeys.CLOUD_REFRESH, ""))
                        CarMaker.SMARTCAR -> SmartcarCloud.disconnect(p, token(p, m))
                        CarMaker.BMW -> { BmwCloud.dropContainer(p, token(p, m)); false }
                        null -> true
                    }
                } catch (e: Exception) { false }
                forget(p)
                after()
                status = when {
                    !was -> ""
                    ended -> Lang.t("Abgemeldet", "Signed out")
                    else -> Lang.t("Abgemeldet. Entferne die Freigabe bitte noch unter ${m?.leaveAt}", "Signed out. Please also remove the access under ${m?.leaveAt}")
                }
            }
        }
    }

    private fun forget(p: Prefs) {
        for (k in listOf(PreferenceKeys.CLOUD_ACCESS, PreferenceKeys.CLOUD_REFRESH, PreferenceKeys.CLOUD_EXPIRES, PreferenceKeys.CLOUD_VEHICLE, PreferenceKeys.CLOUD_CONTAINER,
            PreferenceKeys.CLOUD_SC_USER, PreferenceKeys.CLOUD_SC_CONN, PreferenceKeys.CLOUD_CHARGING, PreferenceKeys.CLOUD_CHARGE_MIN, PreferenceKeys.CLOUD_AT, PreferenceKeys.CLOUD_CAR)) p.put(k, "")
    }

    // ---- tokens (only inside [busy]) ----

    private fun keep(p: Prefs, answer: String) {
        val o = JSONObject(answer)
        // (the refresh token first: the old one may be used up already)
        o.optString("refresh_token").takeIf { it.isNotBlank() }?.let { p.put(PreferenceKeys.CLOUD_REFRESH, it) }
        p.put(PreferenceKeys.CLOUD_ACCESS, o.getString("access_token"))
        p.put(PreferenceKeys.CLOUD_EXPIRES, (System.currentTimeMillis() + o.optLong("expires_in", 3600L) * 1000L).toString())
    }

    /** An access token that still works for a while. Throws when none can be had. */
    private fun token(p: Prefs, m: CarMaker): String {
        val left = (p.s(PreferenceKeys.CLOUD_EXPIRES, "").toLongOrNull() ?: 0L) - System.currentTimeMillis()
        p.s(PreferenceKeys.CLOUD_ACCESS, "").let { if (it.isNotBlank() && left > 60_000L) return it }
        val form = mapOf("grant_type" to "refresh_token", "refresh_token" to p.s(PreferenceKeys.CLOUD_REFRESH, ""))
        try {
            keep(p, when (m) {
                CarMaker.SMARTCAR -> SmartcarCloud.token(id(p), secret(p))
                CarMaker.VOLVO -> VolvoCloud.token(basic(p), form)
                CarMaker.BMW -> BmwCloud.token(id(p), form)
            })
        } catch (e: Refused) {
            // the sign-in has run out or was ended at the maker's
            if (e.error == "invalid_grant") { forget(p); throw java.io.IOException(Lang.t("Bitte neu anmelden", "Please sign in again")) }
            throw e
        }
        return p.s(PreferenceKeys.CLOUD_ACCESS, "")
    }

    // ---- reading ----

    /** Asks for the battery now (from the button in Settings). */
    fun refreshNow(p: Prefs) { status = Lang.t("Wird abgerufen …", "Asking …"); scope.launch { refresh(p, force = true) } }

    /** Asks for the battery, unless the widget or the car itself has just given it (some makers count the calls) and it isn't [force]d. */
    private suspend fun refresh(p: Prefs, force: Boolean = false) = busy.withLock {
        val m = CarMaker.of(p)
        if (m == null || !signedIn(p) || !keysOk(p, m)) return@withLock
        // (the account's car isn't the one in use: its battery says nothing about this one)
        if (!VehicleProfiles.cloudIsHere(p)) { status = ""; return@withLock }
        if (!force && EvWidget.source(p) != "cloud" && System.currentTimeMillis() - EvWidget.readAt(p) < 10 * 60_000L) return@withLock
        lastTry = System.currentTimeMillis()
        status = try {
            val t = token(p, m)
            val r = when (m) { CarMaker.VOLVO -> VolvoCloud.read(p, t); CarMaker.BMW -> BmwCloud.read(p, t); CarMaker.SMARTCAR -> SmartcarCloud.read(p, t) }
            if (r == null) Lang.t("Das Auto meldet keinen Akkustand", "The car sends no battery level") else { if (VehicleProfiles.cloudIsHere(p)) take(p, r); describe(r) }
        } catch (e: Exception) { Lang.t("Abruf fehlgeschlagen: ", "Request failed: ") + e.message.orEmpty() }
    }

    private fun take(p: Prefs, r: CloudReading) {
        p.put(PreferenceKeys.CLOUD_CHARGING, if (r.charging) "1" else "")
        p.put(PreferenceKeys.CLOUD_CHARGE_MIN, r.minLeft?.toString() ?: "")
        p.put(PreferenceKeys.CLOUD_AT, System.currentTimeMillis().toString())
        EvWidget.cloudReading(p, r.pct, r.km, r.at)
    }

    private fun describe(r: CloudReading) = listOfNotNull("${r.pct} %", r.km?.let { "$it km" }, if (r.charging) Lang.t("lädt", "charging") else null,
        r.at?.let { Lang.t("vom Auto gemeldet ", "reported by the car ") + java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT, java.text.DateFormat.SHORT).format(java.util.Date(it)) }).joinToString(" · ")

    /** The maker says the car is charging, asked in the last 30 minutes. */
    fun charging(p: Prefs): Boolean = VehicleProfiles.cloudIsHere(p) && p.s(PreferenceKeys.CLOUD_CHARGING, "") == "1" && System.currentTimeMillis() - (p.s(PreferenceKeys.CLOUD_AT, "").toLongOrNull() ?: 0L) in 0..30 * 60_000L

    /** The minutes of charging left, as the maker said, less those gone by since. */
    fun chargeMinLeft(p: Prefs): Int? = if (!charging(p)) null else p.s(PreferenceKeys.CLOUD_CHARGE_MIN, "").toIntOrNull()
        ?.let { it - ((System.currentTimeMillis() - (p.s(PreferenceKeys.CLOUD_AT, "").toLongOrNull() ?: 0L)) / 60_000L).toInt() }?.takeIf { it > 0 }

    // ---- when to read: only while the app is in use ----

    /** The app is open on the device, or on a route in the background (set by the activity). */
    @Volatile var phoneInUse: () -> Boolean = { false }
    /** Android Auto shows the app (set by the car screen). */
    @Volatile var carConnected = false
    @Volatile private var lastTry = 0L
    private var loop: Job? = null

    /** How often to ask, in minutes. */
    fun everyMin(p: Prefs): Int = CarMaker.of(p)?.let { m -> p.i(PreferenceKeys.CLOUD_RATE + m.id, m.everyMin).coerceIn(5, 240) } ?: 10

    /** The app came to the front, or the car connected: asks now if the last time is a while ago, and then regularly until the app is no longer used. */
    @Synchronized
    fun start(ctx: Context) {
        val p = Prefs(ctx.applicationContext)
        if (loop?.isActive == true || !signedIn(p) || !p.isEv()) return
        loop = scope.launch {
            // (the widget gets a moment to answer first)
            delay(5_000L)
            while (signedIn(p) && (carConnected || phoneInUse())) {
                if (System.currentTimeMillis() - lastTry !in 0..everyMin(p) * 60_000L) refresh(p)
                delay(30_000L)
            }
        }
    }

    private fun Prefs.isEv() = s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
}
