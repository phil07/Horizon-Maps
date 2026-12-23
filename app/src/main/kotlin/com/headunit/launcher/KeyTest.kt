package com.headunit.launcher

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/**
 * Settings › Keys & accounts › Test all keys: one small request for every key you entered, so a wrong or expired one shows up here
 * instead of as missing data on the road. Each key only goes to its own service, the way the app uses it.
 */
object KeyTest {
    enum class State { OK, REFUSED, UNSURE }
    class Result(val name: String, val state: State, val note: String)

    private class Check(val name: String, val pref: String, val run: (String, Prefs) -> Pair<State, String>)

    private val CHECKS = listOf(
        Check("TomTom", PreferenceKeys.API_KEY) { k, _ ->
            verdict(ask("https://api.tomtom.com/search/2/geocode/Berlin.json?limit=1&key=${enc(k)}", "TomTom"), Lang.t("Suche funktioniert", "search works"))
        },
        Check("HERE", PreferenceKeys.HERE_KEY) { k, _ ->
            verdict(ask("https://routematching.hereapi.com/v8/match/routelinks?apikey=${enc(k)}&routeMatch=1&mode=${enc("fastest;car;traffic:disabled")}" +
                "&attributes=${enc("SPEED_LIMITS_FCn(*)")}&waypoint0=52.520000,13.405000&waypoint1=52.520500,13.406500", "HERE"), Lang.t("Tempolimits funktionieren", "speed limits work"))
        },
        Check("Mapillary", PreferenceKeys.MAPILLARY_KEY) { k, _ ->
            verdict(ask("https://graph.mapillary.com/map_features?access_token=${enc(k)}&fields=id&limit=1&bbox=13.40500,52.52000,13.40600,52.52100" +
                "&object_values=${enc("regulatory--*speed-limit*")}", "Mapillary"), Lang.t("Straßenfotos funktionieren", "street photos work"))
        },
        Check("Esri", PreferenceKeys.ESRI_KEY) { k, _ -> photos(SatelliteSources.esriTiles(k)) },
        Check("MapTiler", PreferenceKeys.MAPTILER_KEY) { k, _ -> photos(SatelliteSources.maptilerTiles(k)) },
        Check("Met Office", PreferenceKeys.METOFFICE_KEY) { k, _ ->
            verdict(ask("https://data.hub.api.metoffice.gov.uk/sitespecific/v0/point/hourly?latitude=51.5000&longitude=-0.1200", "Met Office", mapOf("apikey" to k, "accept" to "application/json")),
                Lang.t("Wetter funktioniert", "weather works"))
        },
        Check("Tankerkönig", PreferenceKeys.TANKERKOENIG_KEY) { k, _ ->
            tankerkoenig(ask("https://creativecommons.tankerkoenig.de/json/list.php?lat=52.52&lng=13.405&rad=1&sort=dist&type=all&apikey=${enc(k)}", "Tankerkönig"))
        },
        Check("FuelCheck", PreferenceKeys.NSW_FUEL_KEY) { k, prefs ->
            val basic = android.util.Base64.encodeToString("$k:${prefs.s(PreferenceKeys.NSW_FUEL_SECRET, "").trim()}".toByteArray(), android.util.Base64.NO_WRAP)
            verdict(ask("https://api.onegov.nsw.gov.au/oauth/client_credential/accesstoken?grant_type=client_credentials", "FuelCheck", mapOf("Authorization" to "Basic $basic")),
                Lang.t("Spritpreise funktionieren", "fuel prices work"))
        },
        Check("Open Charge Map", PreferenceKeys.OCM_KEY) { k, _ ->
            verdict(ask("https://api.openchargemap.io/v3/poi?output=json&key=${enc(k)}&latitude=52.52&longitude=13.405&distance=5&distanceunit=KM&maxresults=1&compact=true&verbose=false", "Open Charge Map"),
                Lang.t("Ladesäulen funktionieren", "chargers work"))
        },
    )

    /** Every key you entered, tested at the same time. Empty when there are none. */
    suspend fun all(prefs: Prefs): List<Result> = coroutineScope {
        val own = CHECKS.map { c -> async(Dispatchers.IO) { one(c, prefs) } }
        val mapbox = async(Dispatchers.IO) { if (MapLibreEngine.COMPILED_IN) null else mapbox(prefs) }
        (own + mapbox).awaitAll().filterNotNull()
    }

    /** One key's result by the setting it's kept in, or null when it isn't entered. Blocking. */
    fun of(pref: String, prefs: Prefs): Result? = CHECKS.firstOrNull { it.pref == pref }?.let { one(it, prefs) }

    private fun one(c: Check, prefs: Prefs): Result? {
        val key = prefs.s(c.pref, "").trim().ifEmpty { return null }
        val (state, note) = try { c.run(key, prefs) } catch (e: Exception) { State.UNSURE to noAnswer() }
        return Result(c.name, state, note)
    }

    private fun mapbox(prefs: Prefs): Result? {
        val token = MapboxRest.clean(prefs.s(PreferenceKeys.MAPBOX_TOKEN, "")).ifEmpty { return null }
        val code = MapboxRest.checkToken(token)?.first
        return when (code) {
            null -> Result("Mapbox", State.UNSURE, noAnswer())
            "TokenValid" -> Result("Mapbox", State.OK, Lang.t("Token funktioniert", "token works"))
            else -> Result("Mapbox", State.REFUSED, refused(401))
        }
    }

    /** (Satellite photos: a picture has to come back.) */
    private fun photos(tiles: String): Pair<State, String> = when (if (Net.offline) null else SatelliteSources.givesPhotos(tiles.replace("{z}", "2").replace("{x}", "1").replace("{y}", "1"))) {
        true -> State.OK to Lang.t("Satellitenbilder funktionieren", "satellite photos work")
        false -> State.REFUSED to Lang.t("abgelehnt: Schlüssel falsch, abgelaufen oder ohne Zugriff auf Satellitenbilder", "refused: key wrong, expired or without access to satellite photos")
        null -> State.UNSURE to noAnswer()
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    @Throws(IOException::class)
    private fun ask(url: String, what: String, headers: Map<String, String> = emptyMap()) = Http.request(url, headers = headers, connectMs = 7_000, readMs = 12_000, what = what)

    private fun noAnswer() = if (Net.offline) Lang.t("nicht geprüft: Offline-Modus ist an", "not tested: offline mode is on") else Lang.t("keine Verbindung", "no connection")

    private fun refused(code: Int) = Lang.t("abgelehnt (HTTP $code): Schlüssel falsch, abgelaufen oder nicht freigeschaltet", "refused (HTTP $code): key wrong, expired or not enabled")

    /** What the service's answer says about the key; [works] is the note for a good one. */
    internal fun verdict(r: Http.Reply, works: String): Pair<State, String> = when {
        r.ok -> State.OK to works
        // (Mapillary turns a wrong token away with a 400)
        r.code == 401 || r.code == 403 || r.code == 400 && "OAuthException" in r.body -> State.REFUSED to refused(r.code)
        r.code == 429 -> State.UNSURE to Lang.t("Limit des Schlüssels erreicht (HTTP 429), später noch einmal testen", "the key's limit is reached (HTTP 429), try again later")
        else -> State.UNSURE to Lang.t("Dienst antwortet mit Fehler (HTTP ${r.code})", "the service answers with an error (HTTP ${r.code})")
    }

    /** (Tankerkönig says in the answer itself whether it took the key.) */
    internal fun tankerkoenig(r: Http.Reply): Pair<State, String> {
        val o = try { JSONObject(r.body) } catch (e: Exception) { null }
        return when {
            o?.optBoolean("ok") == true -> State.OK to Lang.t("Spritpreise funktionieren", "fuel prices work")
            o != null && o.has("ok") -> State.REFUSED to Lang.t("abgelehnt", "refused") + o.optString("message").trim().take(80).let { if (it.isEmpty()) "" else ": $it" }
            r.ok -> State.UNSURE to Lang.t("Antwort nicht lesbar", "the answer couldn't be read")
            else -> verdict(r, "")
        }
    }
}
