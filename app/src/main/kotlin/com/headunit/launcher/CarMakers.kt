package com.headunit.launcher

import java.io.IOException
import java.net.URLEncoder
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject

/** What a maker's server says about the battery: level, range, charging (with the minutes left), and when the car reported it (null: not said). */
internal data class CloudReading(val pct: Int, val km: Int?, val charging: Boolean, val minLeft: Int?, val at: Long?)

/** A server said no. [error] is its short name for why ("invalid_grant"), or "". */
internal class Refused(val code: Int, val error: String, message: String) : IOException(message)

/**
 * The servers a battery level can come from. Each is asked directly from the device, with the driver's own account and own (free)
 * developer keys. Blocking; they throw with a short reason when something is refused. When and whether they're asked: [CarCloud].
 */
internal enum class CarMaker(val id: String, val label: String, val needsSecret: Boolean, val needsVcc: Boolean, val everyMin: Int, val leaveAt: String) {
    /** BMW and Mini's CarData: signed in with a code, public client without a secret, 50 calls a day. */
    BMW("bmw", "BMW / Mini", false, false, 30, "My BMW"),
    /** Volvo's own Energy API, signed in with the Volvo ID. */
    VOLVO("volvo", "Volvo", true, true, 10, "Volvo ID"),
    /** Smartcar: one sign-in for many brands, free for one car. */
    SMARTCAR("smartcar", "Smartcar", true, false, 10, "mySmartcar (my.smartcar.com)");

    companion object { fun of(p: Prefs) = p.s(PreferenceKeys.CLOUD, "").let { id -> entries.firstOrNull { it.id == id } } }
}

/** Requests to the makers' servers. */
internal object CloudHttp {
    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    fun send(what: String, method: String, url: String, headers: Map<String, String> = emptyMap(), form: Map<String, String>? = null, json: String? = null): Http.Reply =
        Http.request(url, method, body = form?.entries?.joinToString("&") { (k, v) -> enc(k) + "=" + enc(v) } ?: json,
            contentType = if (form != null) "application/x-www-form-urlencoded" else if (json != null) "application/json" else null,
            headers = headers + ("Accept" to "application/json"), readMs = 15_000, what = what)

    /** The answer's text; throws [Refused] for anything but success. */
    fun ask(what: String, method: String, url: String, headers: Map<String, String> = emptyMap(), form: Map<String, String>? = null, json: String? = null): String {
        val r = send(what, method, url, headers, form, json)
        if (!r.ok) throw refused(what, r)
        return r.body
    }

    fun refused(what: String, r: Http.Reply): Refused {
        val o = try { JSONObject(r.body) } catch (e: Exception) { JSONObject() }
        val error = o.optString("error").takeIf { !it.startsWith("{") }.orEmpty()
        val why = listOf(o.optString("error_description"), error, o.optJSONObject("error")?.optString("message").orEmpty(), o.optString("exveErrorMsg"),
            o.optJSONArray("errors")?.optJSONObject(0)?.optString("detail").orEmpty()).firstOrNull { it.isNotBlank() }
        return Refused(r.code, error, "$what: HTTP ${r.code}" + (why?.let { " (${it.take(120)})" } ?: ""))
    }

    /** "2025-05-27T11:28:24Z" as milliseconds, or null. */
    fun time(s: String?): Long? = try { s?.trim('"')?.takeIf { it.isNotBlank() }?.let { Instant.parse(it).toEpochMilli() } } catch (e: Exception) { null }

    fun noCar() = IOException(Lang.t("Kein Fahrzeug im Konto", "No vehicle in the account"))
}

internal object VolvoCloud {
    private const val AUTH = "https://auth.volvocars.com/realms/volvocars/protocol/openid-connect"
    private const val API = "https://api.volvocars.com"

    fun loginUrl(clientId: String, state: String, challenge: String) =
        "$AUTH/auth?response_type=code&client_id=${CloudHttp.enc(clientId)}&redirect_uri=${CloudHttp.enc(CarCloud.REDIRECT)}" +
            "&scope=${CloudHttp.enc("openid offline_access conve:vehicle_relation energy:state:read")}&state=$state&code_challenge=$challenge&code_challenge_method=S256"

    fun token(basic: String, form: Map<String, String>) = CloudHttp.ask("Volvo ID", "POST", "$AUTH/token", mapOf("Authorization" to basic), form)

    /** Ends the sign-in (standard OAuth revocation). */
    fun revoke(basic: String, refresh: String): Boolean =
        CloudHttp.send("Volvo ID", "POST", "$AUTH/revoke", mapOf("Authorization" to basic), mapOf("token" to refresh, "token_type_hint" to "refresh_token")).ok

    fun read(p: Prefs, token: String): CloudReading? {
        val h = mapOf("Authorization" to "Bearer $token", "vcc-api-key" to p.s(PreferenceKeys.CLOUD_VCC, "").trim())
        val vin = p.s(PreferenceKeys.CLOUD_VEHICLE, "").ifBlank {
            JSONObject(CloudHttp.ask("Volvo", "GET", "$API/connected-vehicle/v2/vehicles", h)).optJSONArray("data")?.optJSONObject(0)?.optString("vin").orEmpty()
                .ifBlank { throw CloudHttp.noCar() }.also { p.put(PreferenceKeys.CLOUD_VEHICLE, it) }
        }
        return parse(CloudHttp.ask("Volvo", "GET", "$API/energy/v2/vehicles/${CloudHttp.enc(vin)}/state", h))
    }

    fun parse(body: String): CloudReading? {
        val root = JSONObject(body).let { it.optJSONObject("data") ?: it }
        // (each value says for itself whether the car has it)
        fun ok(k: String) = root.optJSONObject(k)?.takeIf { it.optString("status") == "OK" && !it.isNull("value") }
        fun num(k: String) = ok(k)?.optDouble("value")?.takeIf { !it.isNaN() }
        val pct = num("batteryChargeLevel")?.let { Math.round(it).toInt() }?.takeIf { it in 0..100 } ?: return null
        val km = num("electricRange")?.let { if (ok("electricRange")?.optString("unit") == "mi") it * 1.609344 else it }
        val charging = ok("chargingStatus")?.optString("value") == "CHARGING"
        return CloudReading(pct, km?.let { Math.round(it).toInt() }?.takeIf { it >= 1 }, charging,
            if (charging) num("estimatedChargingTimeToTargetBatteryChargeLevel")?.toInt()?.takeIf { it > 0 } else null, CloudHttp.time(ok("batteryChargeLevel")?.optString("updatedAt")))
    }
}

/**
 * BMW and Mini's CarData. A "container" names the values the driver lets this app read; the app makes one (or finds its own) and reads it.
 * BMW allows 50 calls a day, so they're counted.
 */
internal object BmwCloud {
    private const val AUTH = "https://customer.bmwgroup.com/gcdm/oauth"
    private const val API = "https://api-cardata.bmwgroup.com"
    private const val DAILY_MAX = 44
    private const val NAME = "Horizon Nav"
    private const val LEVEL = "vehicle.drivetrain.batteryManagement.header"
    private const val LEVEL_SHOWN = "vehicle.powertrain.electric.battery.stateOfCharge.displayed"
    private const val RANGE = "vehicle.drivetrain.electricEngine.kombiRemainingElectricRange"
    private const val RANGE_LAST = "vehicle.drivetrain.lastRemainingRange"
    private const val CHARGING = "vehicle.drivetrain.electricEngine.charging.status"
    private const val CHARGE_LEFT = "vehicle.drivetrain.electricEngine.charging.timeRemaining"

    fun deviceCode(clientId: String, challenge: String) = JSONObject(CloudHttp.ask("BMW", "POST", "$AUTH/device/code", form = mapOf("client_id" to clientId,
        "response_type" to "device_code", "scope" to "authenticate_user openid cardata:api:read", "code_challenge" to challenge, "code_challenge_method" to "S256")))

    fun token(clientId: String, form: Map<String, String>) = CloudHttp.ask("BMW", "POST", "$AUTH/token", form = form + ("client_id" to clientId))

    private fun headers(token: String) = mapOf("Authorization" to "Bearer $token", "x-version" to "v1")

    /** Calls made today (BMW counts by the UTC day). */
    fun callsToday(p: Prefs): Int = p.s(PreferenceKeys.CLOUD_CALLS, "").split(":").let { if (it[0] == today()) it.getOrNull(1)?.toIntOrNull() ?: 0 else 0 }
    private fun today() = (System.currentTimeMillis() / 86_400_000L).toString()

    private fun call(p: Prefs, token: String, method: String, path: String, json: String? = null): String {
        val used = callsToday(p)
        if (used >= DAILY_MAX) throw IOException(Lang.t("BMW erlaubt nur 50 Abrufe am Tag, morgen wieder", "BMW allows only 50 calls a day, again tomorrow"))
        p.put(PreferenceKeys.CLOUD_CALLS, "${today()}:${used + 1}")
        return CloudHttp.ask("BMW", method, API + path, headers(token), json = json)
    }

    /** Takes the app's container away. The driver's consent itself can only be ended in the My BMW portal. */
    fun dropContainer(p: Prefs, token: String) {
        val id = p.s(PreferenceKeys.CLOUD_CONTAINER, "")
        if (id.isNotBlank()) CloudHttp.send("BMW", "DELETE", "$API/customers/containers/${CloudHttp.enc(id)}", headers(token))
    }

    fun read(p: Prefs, token: String): CloudReading? {
        val vin = p.s(PreferenceKeys.CLOUD_VEHICLE, "").ifBlank {
            first(json(call(p, token, "GET", "/customers/vehicles/mappings")), "vin")?.also { p.put(PreferenceKeys.CLOUD_VEHICLE, it) }
                ?: throw IOException(Lang.t("Kein Fahrzeug im Konto (CarData im BMW-Portal aktivieren)", "No vehicle in the account (activate CarData in the BMW portal)"))
        }
        val container = p.s(PreferenceKeys.CLOUD_CONTAINER, "").ifBlank { container(p, token).also { p.put(PreferenceKeys.CLOUD_CONTAINER, it) } }
        return try { parse(call(p, token, "GET", "/customers/vehicles/${CloudHttp.enc(vin)}/telematicData?containerId=${CloudHttp.enc(container)}")) }
        // (the container is gone: found or made again next time)
        catch (e: Refused) { if (e.code == 403 || e.code == 404) p.put(PreferenceKeys.CLOUD_CONTAINER, ""); throw e }
    }

    private fun container(p: Prefs, token: String): String {
        val had = try { own(json(call(p, token, "GET", "/customers/containers"))) } catch (e: Refused) { null }
        if (had != null) return had
        val made = JSONObject().put("name", NAME).put("purpose", "Akkustand und Reichweite fuer die Navigation")
            .put("technicalDescriptors", JSONArray(listOf(LEVEL, LEVEL_SHOWN, RANGE, RANGE_LAST, CHARGING, CHARGE_LEFT)))
        return first(json(call(p, token, "POST", "/customers/containers", made.toString())), "containerId") ?: throw IOException(Lang.t("BMW: kein Datencontainer", "BMW: no data container"))
    }

    private fun json(s: String): Any = if (s.trimStart().startsWith("[")) JSONArray(s) else JSONObject(s)
    private fun objects(j: Any?): Sequence<JSONObject> = when (j) {
        is JSONObject -> sequenceOf(j) + j.keys().asSequence().flatMap { objects(j.opt(it)) }
        is JSONArray -> (0 until j.length()).asSequence().flatMap { objects(j.opt(it)) }
        else -> emptySequence()
    }
    private fun first(j: Any, key: String) = objects(j).map { it.optString(key) }.firstOrNull { it.isNotBlank() }
    /** This app's container among those of the account (a deleted one stays listed for a while as inactive). */
    internal fun own(j: Any): String? = objects(j).firstOrNull { it.optString("name") == NAME && !it.optString("state").equals("INACTIVE", true) && !it.optString("state").equals("DELETED", true) }
        ?.optString("containerId")?.takeIf { it.isNotBlank() }

    fun parse(body: String): CloudReading? {
        val data = JSONObject(body).optJSONObject("telematicData") ?: return null
        fun v(k: String) = data.optJSONObject(k)?.takeIf { !it.isNull("value") }?.optString("value")?.takeIf { it.isNotBlank() && !it.equals("null", true) && !it.equals("INVALID", true) }
        fun num(k: String) = v(k)?.replace(',', '.')?.toDoubleOrNull()
        val level = listOf(LEVEL, LEVEL_SHOWN).firstOrNull { num(it) != null } ?: return null
        val pct = Math.round(num(level)!!).toInt().takeIf { it in 0..100 } ?: return null
        val range = listOf(RANGE, RANGE_LAST).firstOrNull { num(it) != null }
        val km = range?.let { num(it)!! * if (data.optJSONObject(it)?.optString("unit").orEmpty().startsWith("mi", true)) 1.609344 else 1.0 }
        val charging = v(CHARGING)?.uppercase().orEmpty().let { it.contains("CHARGINGACTIVE") || it == "CHARGING" }
        return CloudReading(pct, km?.let { Math.round(it).toInt() }?.takeIf { it >= 1 }, charging, if (charging) num(CHARGE_LEFT)?.toInt()?.takeIf { it > 0 } else null,
            CloudHttp.time(data.optJSONObject(level)?.optString("timestamp")))
    }
}

/** Smartcar's version 3: the app's own token, with the driver's user ID sent along. */
internal object SmartcarCloud {
    private const val API = "https://vehicle.api.smartcar.com/v3"

    fun loginUrl(clientId: String, state: String) =
        "https://connect.smartcar.com/oauth/authorize?response_type=code&client_id=${CloudHttp.enc(clientId)}&redirect_uri=${CloudHttp.enc(CarCloud.REDIRECT)}" +
            "&scope=${CloudHttp.enc("read_vehicle_info read_battery read_charge")}&mode=live&state=$state"

    fun token(clientId: String, secret: String) = CloudHttp.ask("Smartcar", "POST", "https://iam.smartcar.com/oauth2/token",
        form = mapOf("grant_type" to "client_credentials", "client_id" to clientId, "client_secret" to secret))

    private fun headers(token: String) = mapOf("Authorization" to "Bearer $token")

    /** Finds the car the driver [user] has allowed, and keeps it. */
    fun findCar(p: Prefs, token: String, user: String) {
        val d = JSONObject(CloudHttp.ask("Smartcar", "GET", "$API/connections?filter%5BuserId%5D=${CloudHttp.enc(user)}", headers(token))).optJSONArray("data")?.optJSONObject(0) ?: throw CloudHttp.noCar()
        p.put(PreferenceKeys.CLOUD_SC_CONN, d.optString("id"))
        p.put(PreferenceKeys.CLOUD_VEHICLE, d.optJSONObject("relationships")?.optJSONObject("vehicle")?.optJSONObject("data")?.optString("id").orEmpty().ifBlank { throw CloudHttp.noCar() })
    }

    fun disconnect(p: Prefs, token: String): Boolean {
        val id = p.s(PreferenceKeys.CLOUD_SC_CONN, "")
        return id.isNotBlank() && CloudHttp.send("Smartcar", "DELETE", "$API/connections/${CloudHttp.enc(id)}", headers(token)).ok
    }

    fun read(p: Prefs, token: String): CloudReading? {
        val user = p.s(PreferenceKeys.CLOUD_SC_USER, "")
        if (p.s(PreferenceKeys.CLOUD_VEHICLE, "").isBlank()) findCar(p, token, user)
        val signals = "$API/vehicles/${CloudHttp.enc(p.s(PreferenceKeys.CLOUD_VEHICLE, ""))}/signals"
        val h = headers(token) + ("sc-user-id" to user)
        val level = CloudHttp.ask("Smartcar", "GET", "$signals/tractionbattery-stateofcharge", h)
        // (range and charging are extras: without them the level still counts)
        fun extra(name: String) = try { CloudHttp.ask("Smartcar", "GET", "$signals/$name", h) } catch (e: IOException) { null }
        return parse(level, extra("tractionbattery-range"), extra("charge-ischarging"))
    }

    fun parse(level: String, range: String?, charging: String?): CloudReading? {
        val pct = signal(level)?.opt("value")?.toString()?.toDoubleOrNull()?.let { Math.round(it).toInt() }?.takeIf { it in 0..100 } ?: return null
        val r = range?.let(::signal)
        val km = r?.opt("value")?.toString()?.toDoubleOrNull()?.let { if (r.optString("unit").startsWith("mi", true)) it * 1.609344 else it }
        return CloudReading(pct, km?.let { Math.round(it).toInt() }?.takeIf { it >= 1 }, charging?.let(::signal)?.opt("value")?.toString() == "true", null, updated(JSONObject(level)))
    }

    /** The part of an answer that holds the value: at the top, or in "body", "attributes" or "data". */
    private fun signal(s: String): JSONObject? = try { inside(JSONObject(s)) { it.has("value") } } catch (e: Exception) { null }

    private fun updated(o: JSONObject): Long? = inside(o) { it.has("oemUpdatedAt") }?.let { m ->
        m.optString("oemUpdatedAt").let { it.toLongOrNull() ?: CloudHttp.time(it) }
    }

    private fun inside(o: JSONObject, fits: (JSONObject) -> Boolean): JSONObject? =
        if (fits(o)) o else listOf("data", "attributes", "body", "meta").firstNotNullOfOrNull { k -> o.optJSONObject(k)?.let { inside(it, fits) } }
}
