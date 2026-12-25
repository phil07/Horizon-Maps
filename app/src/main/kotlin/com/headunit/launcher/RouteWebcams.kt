package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** The motorway cameras along the Brenner motorway (A22, Brennero to Modena; Open Data Hub, CC0), to look at the road before you set off. */
internal class RouteWebcams(private val n: NavEngine) {
    /** [towards]: which way it looks ("Brennero"), where it says. */
    class Cam(val name: String, val towards: String, val pos: LL, val image: String)

    var list by mutableStateOf<List<Cam>>(emptyList()); private set
    private var route: Route? = null

    fun looked(r: Route, countries: List<Countries.Part>) {
        route = r; list = emptyList()
        if (!n.previewing || !n.online() || (countries.isNotEmpty() && countries.none { it.cc == "IT" }) || r.pts.none { it in AREA }) return
        n.scope.launch {
            val got = withContext(Dispatchers.IO) { try { along(r, all()) } catch (e: Exception) { softFail(e); emptyList() } }
            if (route === r) list = got
        }
    }

    companion object {
        private val AREA = MapBox(44.6, 10.7, 47.1, 11.6)
        private var kept: List<Cam> = emptyList(); private var at = 0L

        @Synchronized private fun all(): List<Cam> {
            val now = System.currentTimeMillis()
            if (kept.isEmpty() || now - at > 24 * 3600_000L) { kept = parse(Http.text("https://tourism.api.opendatahub.com/v1/WebcamInfo?source=a22&active=true&pagesize=100", what = "Open Data Hub")); at = now }
            return kept
        }

        fun parse(body: String): List<Cam> {
            val a = JSONObject(body).optJSONArray("Items") ?: return emptyList()
            return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o ->
                val g = o.optJSONArray("GpsInfo")?.optJSONObject(0) ?: return@mapNotNull null
                val d = o.optJSONObject("Detail")?.let { x -> x.optJSONObject("de") ?: x.optJSONObject("it") } ?: return@mapNotNull null
                // (only the motorway's own pictures)
                val url = o.optJSONObject("WebCamProperties")?.optString("WebcamUrl").orEmpty().takeIf { it.startsWith("https://www.autobrennero.it/") } ?: return@mapNotNull null
                Cam(d.optString("Title"), Regex("dir\\.\\s*([^)]+)").find(d.optString("BaseText"))?.groupValues?.get(1)?.trim().orEmpty(), LL(g.optDouble("Latitude"), g.optDouble("Longitude")), url)
            }
        }

        fun along(r: Route, all: List<Cam>): List<Cam> = all.mapNotNull { c -> RouteExtras.project(r, c.pos, 400.0)?.let { it.first to c } }.sortedBy { it.first }.map { it.second }

        /** The picture as it is now. Blocking. */
        fun picture(c: Cam): android.graphics.Bitmap? = try {
            Net.check()
            val h = java.net.URL(c.image).openConnection() as java.net.HttpURLConnection
            try { h.connectTimeout = 8_000; h.readTimeout = 12_000; h.setRequestProperty("User-Agent", "HorizonNav/${BuildConfig.VERSION_NAME}"); h.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) } } finally { h.disconnect() }
        } catch (e: Exception) { softFail(e); null }
    }
}
