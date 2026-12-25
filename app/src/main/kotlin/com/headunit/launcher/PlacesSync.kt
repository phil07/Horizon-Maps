package com.headunit.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URI

/**
 * Keeps the saved places (Home, Work, your own, favourites with their tags) the same on several devices, through one file in a WebDAV
 * folder of your own (Nextcloud, ownCloud, a NAS). What changed since the last time, here and there, is brought together place by place;
 * nothing is lost when both changed.
 */
internal object PlacesSync {
    const val FILE = "horizon-nav-places.json"
    private const val FORMAT = "horizon-nav-places"

    /** What went wrong, in words for the settings page. */
    class Failed(message: String) : IOException(message)

    /** What both sides had after the last time, for which address, and when that was. */
    private class Before(val id: String, val at: Long, val items: Map<String, String>)
    private fun file(ctx: Context) = File(ctx.filesDir, "places_sync.json")
    private fun before(ctx: Context, id: String): Before? = try {
        val o = JSONObject(file(ctx).readText())
        Before(o.getString("id"), o.getLong("at"), items(o.getJSONObject("items"))).takeIf { it.id == id }
    } catch (e: IOException) { null } catch (e: org.json.JSONException) { null }

    /** After a backup was restored: what it hasn't got wasn't deleted by you, so it must not go from the other devices. */
    fun forget(ctx: Context) { file(ctx).delete() }

    fun configured(p: Prefs) = address(p.s(PreferenceKeys.SYNC_URL, ""), p.s(PreferenceKeys.SYNC_USER, "")) != null && p.s(PreferenceKeys.SYNC_PASS, "").isNotEmpty()
    fun lastAt(ctx: Context, p: Prefs): Long = before(ctx, id(p))?.at ?: 0L
    private fun id(p: Prefs) = address(p.s(PreferenceKeys.SYNC_URL, ""), p.s(PreferenceKeys.SYNC_USER, "")).orEmpty() + "|" + p.s(PreferenceKeys.SYNC_USER, "").trim()

    /** The file's address from what was typed: a server alone is taken for a Nextcloud. Null when it can't be one, or isn't encrypted. */
    fun address(typed: String, user: String): String? {
        val t = typed.trim()
        if (t.isEmpty() || t.startsWith("http://", true)) return null
        val u = try { URI((if (t.startsWith("https://", true)) t else "https://$t").replace(" ", "%20")) } catch (e: java.net.URISyntaxException) { return null }
        if (u.host.isNullOrBlank() || u.userInfo != null) return null
        // (what the browser shows for a Nextcloud: /index.php/apps/files/..., or /apps/files/...)
        val page = Regex("(/index\\.php.*|/apps/.*|/login.*)$")
        var path = u.rawPath.orEmpty().replace(page, "").trimEnd('/')
        if (path.isEmpty() || path != u.rawPath.orEmpty().trimEnd('/')) {
            if (user.isBlank()) return null
            path += "/remote.php/dav/files/" + java.net.URLEncoder.encode(user.trim(), "UTF-8").replace("+", "%20")
        }
        return "https://" + u.rawAuthority + path + "/" + FILE
    }

    // ---- the places as one list of entries ----

    /** The same entry always as the same text, whatever order its parts are in. */
    private fun plain(o: JSONObject): String = o.keys().asSequence().toList().sorted().joinToString(",", "{", "}") { k -> JSONObject.quote(k) + ":" + o.get(k).let { if (it is String) JSONObject.quote(it) else if (it is Number) JSONObject.numberToString(it) else it.toString() } }
    private fun spot(o: JSONObject) = String.format(java.util.Locale.US, "%.4f,%.4f", o.getDouble("la"), o.getDouble("lo"))
    private fun list(s: String): List<JSONObject> = try { JSONArray(s.ifBlank { "[]" }).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter { it.has("la") && it.has("lo") } } } catch (e: org.json.JSONException) { emptyList() }
    private fun items(o: JSONObject): Map<String, String> = LinkedHashMap<String, String>().also { m -> o.keys().forEach { k -> o.optJSONObject(k)?.takeIf { !it.optDouble("la").isNaN() && !it.optDouble("lo").isNaN() }?.let { m[k] = plain(it) } } }

    fun read(home: String, work: String, own: String, favs: String, tags: String): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        for ((k, s) in listOf("home" to home, "work" to work)) if (s.isNotBlank()) try { m[k] = plain(JSONObject(s)) } catch (e: org.json.JSONException) { }
        for (o in list(own)) m["own:" + o.optString("l").lowercase()] = plain(o)
        val t = try { JSONObject(tags.ifBlank { "{}" }) } catch (e: org.json.JSONException) { JSONObject() }
        for (o in list(favs)) { t.optString(spot(o)).takeIf { it.isNotBlank() }?.let { o.put("t", it) }; m["fav:" + spot(o)] = plain(o) }
        return m
    }

    /** The five settings again: home, work, own places, favourites, tags. [m]'s order is kept. */
    fun parts(m: Map<String, String>): List<String> {
        val own = JSONArray(); val favs = JSONArray(); val tags = JSONObject()
        for ((k, v) in m) {
            if (k.startsWith("own:")) own.put(JSONObject(v))
            else if (k.startsWith("fav:")) JSONObject(v).let { o -> o.optString("t").takeIf { it.isNotBlank() }?.let { tags.put(spot(o), it) }; o.remove("t"); favs.put(o) }
        }
        fun text(a: JSONArray) = if (a.length() == 0) "" else a.toString()
        return listOf(m["home"].orEmpty(), m["work"].orEmpty(), text(own), text(favs), if (tags.length() == 0) "" else tags.toString())
    }

    /**
     * What both should have: what changed on one side since [base] counts, also that it's gone. Changed on both sides, the one here stays
     * and the other one is kept beside it under a name of its own ([label]: what Home and Work are called).
     */
    fun merge(base: Map<String, String>, here: Map<String, String>, there: Map<String, String>, label: (String) -> String): Map<String, String> {
        val out = LinkedHashMap<String, String>(); val spare = ArrayList<Pair<String, JSONObject>>()
        for (k in LinkedHashSet(here.keys + there.keys)) {
            val h = here[k]; val t = there[k]; val b = base[k]
            val v = if (h == t || t == b) h else if (h == b) t else h ?: t
            if (v != null) out[k] = v
            if (h != null && t != null && v == h && t != h && t != b && h != b && !k.startsWith("fav:")) {
                val o = JSONObject(t); val mine = JSONObject(h)
                if (Geo.dist(LL(o.getDouble("la"), o.getDouble("lo")), LL(mine.getDouble("la"), mine.getDouble("lo"))) > 60.0) spare += (if (k.startsWith("own:")) o.optString("l") else label(k)) to o
            }
        }
        for ((name, o) in spare) {
            var n = 2; while ("own:" + "$name $n".lowercase() in out) n++
            o.put("l", "$name $n"); out["own:" + "$name $n".lowercase()] = plain(o)
        }
        return out
    }

    // ---- the round ----

    private fun local(p: Prefs) = read(p.s("place_home", ""), p.s("place_work", ""), p.s(PreferenceKeys.PLACES_CUSTOM, ""), p.s(PreferenceKeys.PLACES_FAVOURITES, ""), p.s(PreferenceKeys.FAV_TAGS, ""))
    private fun store(p: Prefs, m: Map<String, String>) {
        for ((k, v) in listOf("place_home", "place_work", PreferenceKeys.PLACES_CUSTOM, PreferenceKeys.PLACES_FAVOURITES, PreferenceKeys.FAV_TAGS).zip(parts(m))) if (p.s(k, "") != v) p.put(k, v)
    }

    @Volatile private var triedAt = 0L

    /** By itself, when the app is opened (at most every ten minutes) or, with something changed here, when it's put away. Blocking, never throws. */
    fun maybe(ctx: Context, p: Prefs, leaving: Boolean) {
        if (Net.offline || !configured(p)) return
        val now = android.os.SystemClock.elapsedRealtime()
        if (leaving) { if (before(ctx, id(p))?.items == local(p)) return } else if (triedAt != 0L && now - triedAt < 600_000L) return
        triedAt = now
        try { run(ctx, p) } catch (e: Exception) { softFail(e) }
    }

    /** Brings both sides together. Blocking; throws [Failed] with the reason. Returns how many places there are now. */
    @Synchronized fun run(ctx: Context, p: Prefs): Int {
        val user = p.s(PreferenceKeys.SYNC_USER, "").trim(); val id = id(p)
        val url = address(p.s(PreferenceKeys.SYNC_URL, ""), user) ?: throw Failed(Lang.t("Die Adresse stimmt nicht. Sie muss mit https:// beginnen", "That address isn't right. It has to start with https://"))
        val auth = "Basic " + java.util.Base64.getEncoder().encodeToString("$user:${p.s(PreferenceKeys.SYNC_PASS, "")}".toByteArray())
        val all = round(url, auth, before(ctx, id)?.items.orEmpty(), { local(p) }, { store(p, it) })
        file(ctx).writeText(JSONObject().put("id", id).put("at", System.currentTimeMillis()).put("items", together(all)).toString())
        return all.size
    }

    private fun together(m: Map<String, String>) = JSONObject().also { o -> m.forEach { (k, v) -> o.put(k, JSONObject(v)) } }

    /** Reads the file at [url], merges it with [local] and writes what's new on either side. */
    fun round(url: String, auth: String, base: Map<String, String>, local: () -> Map<String, String>, store: (Map<String, String>) -> Unit): Map<String, String> {
        // (unpacked: some servers give a packed answer another mark, which they then don't take back)
        val head = mapOf("Authorization" to auth, "Accept-Encoding" to "identity")
        repeat(4) {
            val got = Http.request(url, headers = head, what = "WebDAV")
            val there = when {
                got.ok -> try { JSONObject(got.body).also { require(it.optString("format") == FORMAT) }.getJSONObject("items").let(::items) } catch (e: Exception) { throw Failed(Lang.t("Unter dieser Adresse liegt etwas anderes", "There's something else at that address")) }
                got.code == 404 -> emptyMap()
                else -> throw refused(got.code)
            }
            val here = local()
            // (nothing at all here: more likely lost than all deleted by hand)
            val all = merge(if (here.isEmpty()) emptyMap() else base, here, there) { if (it == "home") L.t("Home") else L.t("Work") }
            if (all != there || !got.ok) {
                val body = JSONObject().put("format", FORMAT).put("v", 1).put("items", together(all)).toString(1)
                // (only over what was just read: another device may be writing at this moment)
                val only = if (!got.ok) mapOf("If-None-Match" to "*") else if (got.etag.isBlank() || got.etag.startsWith("W/")) emptyMap() else mapOf("If-Match" to got.etag)
                val put = Http.request(url, "PUT", body, "application/json", head + only, what = "WebDAV")
                if (put.code == 412) return@repeat
                if (!put.ok) throw refused(put.code)
            }
            // (changed here meanwhile: once more, with that)
            if (local() != here) return@repeat
            if (all != here) store(all)
            return all
        }
        throw Failed(Lang.t("Ein anderes Gerät schreibt gerade. Versuche es gleich noch einmal", "Another device is writing just now. Try again in a moment"))
    }

    private fun refused(code: Int) = Failed(when (code) {
        401, 403 -> Lang.t("Benutzername oder App-Passwort stimmt nicht", "The user name or app password is wrong")
        404, 409 -> Lang.t("Diesen Ordner gibt es dort nicht", "That folder isn't there")
        507 -> Lang.t("Dort ist kein Platz mehr", "There's no room left there")
        else -> Lang.t("Der Server antwortet mit Fehler $code", "The server answers with error $code")
    })
}
