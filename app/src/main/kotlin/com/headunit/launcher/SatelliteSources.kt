package com.headunit.launcher

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Where the satellite photos come from. TomTom, Esri and MapTiler only with your own key. */
internal enum class SatProvider(val credit: String) {
    TOMTOM("© TomTom"),
    ESRI("Esri, Maxar, Earthstar Geographics"),
    MAPTILER("© MapTiler © OpenStreetMap contributors"),
    EOX("Sentinel-2 cloudless 2016 by EOX (contains modified Copernicus Sentinel data 2016)"),
}

/** One German state's free aerial photos (Digitale Orthophotos, about 20 cm per pixel) as a WMS, with the rough area it covers. */
internal data class StateWms(
    val code: String,
    val url: String,
    val layers: String,
    val west: Double, val south: Double, val east: Double, val north: Double,
    val credit: String,
)

/** One layer of photos on the map; [bounds] (west, south, east, north) when it only covers a part of the world. */
data class SatLayer(
    val id: String, val tiles: String, val tileSize: Int, val minZoom: Int, val maxZoom: Int, val credit: String, val bounds: List<Double>? = null,
)

/** The satellite map: its photo layers from the bottom up, and how much the roads and names stand out over them. */
data class SatLook(val layers: List<SatLayer>, val lines: Double, val labels: Double, val brightness: Double, val stored: Boolean) {
    /** Whose photos are showing at a place: the worldwide source, and any state's whose area it is in. */
    fun creditAt(lat: Double, lon: Double): String =
        layers.filter { l -> l.bounds == null || (lon in l.bounds[0]..l.bounds[2] && lat in l.bounds[1]..l.bounds[3]) }.joinToString(" · ") { it.credit }
}

/**
 * The satellite photo sources and the order they're tried in: the ones you have a key for (TomTom, Esri, MapTiler), and with none of
 * them EOX's free worldwide photos, with the German state surveying offices' sharp ones over them.
 */
internal object SatelliteSources {
    const val AUTO = "auto"
    const val STATES = "landesamt"

    /**
     * The sources to try for a choice in Settings ("auto", "landesamt", "tomtom", "esri", "maptiler", "eox"; anything else counts as
     * automatic). Every one ends with EOX, so a refused or missing key never leaves the map without photos.
     */
    fun chain(choice: String, tomtomKey: String, esriKey: String, maptilerKey: String): List<SatProvider> {
        val withKey = listOfNotNull(
            SatProvider.TOMTOM.takeIf { tomtomKey.isNotBlank() }, SatProvider.ESRI.takeIf { esriKey.isNotBlank() }, SatProvider.MAPTILER.takeIf { maptilerKey.isNotBlank() })
        val picked = when (choice) {
            "tomtom" -> withKey.filter { it == SatProvider.TOMTOM }
            "esri" -> withKey.filter { it == SatProvider.ESRI }
            "maptiler" -> withKey.filter { it == SatProvider.MAPTILER }
            "eox" -> emptyList()
            else -> withKey
        }
        return picked + SatProvider.EOX
    }

    /** Whether the state offices' photos go over the worldwide ones: when chosen, and by itself while there is nothing sharper than EOX. */
    fun withStates(choice: String, p: SatProvider): Boolean = when (choice) {
        STATES -> true
        "tomtom", "esri", "maptiler", "eox" -> false
        else -> p == SatProvider.EOX
    }

    private fun choice(p: Prefs) = p.s(PreferenceKeys.SAT_SOURCE, AUTO)
    private fun tomtomKey(p: Prefs) = p.s(PreferenceKeys.API_KEY, "").trim().takeIf { !it.startsWith("YOUR_") } ?: ""

    /** Everything the satellite settings say, in one text (read inside Compose, so a change in Settings is noticed at once). */
    fun signature(p: Prefs): String =
        listOf(PreferenceKeys.SAT_SOURCE, PreferenceKeys.API_KEY, PreferenceKeys.ESRI_KEY, PreferenceKeys.MAPTILER_KEY, PreferenceKeys.SAT_HYBRID).joinToString("|") { p.s(it, "") }

    // ---- which source works ----

    /** Sources that were asked for a photo, with whether they gave one, and when. */
    private val answers = java.util.concurrent.ConcurrentHashMap<String, Pair<Boolean, Long>>()
    private const val ASK_AGAIN_MS = 30L * 60 * 1000

    private fun chain(p: Prefs) = chain(choice(p), tomtomKey(p), p.s(PreferenceKeys.ESRI_KEY, ""), p.s(PreferenceKeys.MAPTILER_KEY, ""))

    /** The first source of the chain that isn't known to refuse (without asking any), to start with. */
    fun likely(p: Prefs): SatProvider = chain(p).first { q -> answers[url(q, p)]?.let { it.first || System.currentTimeMillis() - it.second > ASK_AGAIN_MS } ?: true }

    /** The first source of the chain that gives photos: each is asked for one small photo, at most every half hour. Blocking. */
    fun working(p: Prefs): SatProvider = chain(p).first { q ->
        if (q == SatProvider.EOX || Net.offline) return@first true
        val u = url(q, p)
        val known = answers[u]?.takeIf { System.currentTimeMillis() - it.second < ASK_AGAIN_MS }
        // (no answer at all, with no signal say, tells nothing about the key)
        known?.first ?: givesPhotos(u.replace("{z}", "2").replace("{x}", "1").replace("{y}", "1"))?.also { answers[u] = it to System.currentTimeMillis() } ?: true
    }

    /** Whether [url] answers with a picture; null when it couldn't be reached. (Esri refuses a key with a text answer and code 200.) */
    fun givesPhotos(url: String): Boolean? {
        var c: HttpURLConnection? = null
        return try {
            c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 7_000; c.readTimeout = 10_000
            verdict(c.responseCode, c.contentType)
        } catch (e: Exception) { null } finally { c?.disconnect() }
    }

    internal fun verdict(code: Int, type: String?): Boolean? = when (code) {
        200 -> type?.startsWith("image") == true
        in 500..599 -> null
        else -> false
    }

    // ---- the map's layers ----

    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")
    fun esriTiles(key: String) = "https://ibasemaps-api.arcgis.com/arcgis/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}?token=${enc(key)}"
    fun maptilerTiles(key: String) = "https://api.maptiler.com/tiles/satellite-v2/{z}/{x}/{y}.jpg?key=${enc(key)}"
    /** EOX's Sentinel-2 cloudless 2016 (CC BY 4.0: free for any use; the newer years are for non-commercial use only). */
    const val EOX_TILES = "https://tiles.maps.eox.at/wmts/1.0.0/s2cloudless_3857/default/g/{z}/{y}/{x}.jpg"

    private fun url(q: SatProvider, p: Prefs): String = when (q) {
        SatProvider.TOMTOM -> "https://api.tomtom.com/map/1/tile/sat/main/{z}/{x}/{y}.jpg?key=${enc(tomtomKey(p))}"
        SatProvider.ESRI -> esriTiles(p.s(PreferenceKeys.ESRI_KEY, ""))
        SatProvider.MAPTILER -> maptilerTiles(p.s(PreferenceKeys.MAPTILER_KEY, ""))
        SatProvider.EOX -> EOX_TILES
    }

    /** The satellite map with [q]'s photos; [stored] gives a source's address in the phone's own photo store (see [SatTileCache]), or null. */
    fun look(p: Prefs, q: SatProvider, stored: (String) -> String?): SatLook =
        look(q, url(q, p), withStates(choice(p), q), p.s(PreferenceKeys.SAT_HYBRID, "normal"), stored)

    internal fun look(q: SatProvider, url: String, states: Boolean, roads: String, stored: (String) -> String?): SatLook {
        val base = when (q) {
            // (EOX has no more detail past zoom 15: closer in, the map enlarges those, which saves downloads)
            SatProvider.EOX -> SatLayer("satellite", stored(SatTileCache.EOX) ?: url, 256, 0, 15, q.credit)
            SatProvider.MAPTILER -> SatLayer("satellite", url, 512, 0, 20, q.credit)
            else -> SatLayer("satellite", url, 256, 0, 19, q.credit)
        }
        val over = if (!states) emptyList() else this.states.map {
            SatLayer("satellite-${it.code}", stored("de-${it.code}") ?: wmsTiles(it), 256, STATE_MIN_ZOOM, 19, it.credit, listOf(it.west, it.south, it.east, it.north))
        }
        return SatLook(listOf(base) + over,
            lines = when (roads) { "subtle" -> 0.3; "strong" -> 0.95; else -> 0.5 },
            labels = if (roads == "subtle") 0.75 else 1.0,
            // (strong darkens the photos a little, so the roads stand out)
            brightness = if (roads == "strong") 0.7 else 1.0,
            stored = states || q == SatProvider.EOX)
    }
    const val STATE_MIN_ZOOM = 12

    /** Which stored sources hold photos for a route: (the state offices', EOX's), or null when satellite is off. Blocking. */
    fun storedInUse(p: Prefs): Pair<Boolean, Boolean>? {
        if (!p.b(PreferenceKeys.SATELLITE, false)) return null
        val q = working(p)
        return (withStates(choice(p), q) to (q == SatProvider.EOX)).takeIf { it.first || it.second }
    }

    /** A state's photos as map tiles: the WMS asked for each tile's box, transparent outside the state. */
    fun wmsTiles(s: StateWms) = "${s.url}?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap&LAYERS=${s.layers}&STYLES=&CRS=EPSG:3857" +
        "&BBOX={bbox-epsg-3857}&WIDTH=256&HEIGHT=256&FORMAT=image/png&TRANSPARENT=TRUE"

    /** All 16 states' free orthophoto services (each checked to answer in EPSG:3857 and to be transparent outside its state). */
    val states = listOf(
        StateWms("bw", "https://owsproxy.lgl-bw.de/owsproxy/ows/WMS_LGL-BW_ATKIS_DOP_20_C", "IMAGES_DOP_20_RGB", 7.48, 47.50, 10.52, 49.80, "© LGL Baden-Württemberg (dl-de/by-2-0)"),
        StateWms("by", "https://geoservices.bayern.de/od/wms/dop/v1/dop40", "by_dop40c", 8.95, 47.25, 13.86, 50.58, "© Bayerische Vermessungsverwaltung (CC BY 4.0)"),
        StateWms("be", "https://gdi.berlin.de/services/wms/truedop_2024", "truedop_2024", 13.07, 52.33, 13.78, 52.69, "© Geoportal Berlin (dl-de/zero-2-0)"),
        StateWms("bb", "https://isk.geobasis-bb.de/mapproxy/dop20c/service/wms", "bebb_dop20c", 11.25, 51.35, 14.78, 53.57, "© GeoBasis-DE/LGB (dl-de/by-2-0)"),
        StateWms("hb", "https://geodienste.bremen.de/wms_dop20_2023", "DOP20_2023_HB,DOP20_2023_BHV", 8.47, 53.00, 9.00, 53.62, "© GeoInformation Bremen (CC BY 4.0)"),
        StateWms("hh", "https://geodienste.hamburg.de/wms_dop_zeitreihe_belaubt", "dop_zeitreihe_belaubt", 8.40, 53.39, 10.34, 53.97, "© Freie und Hansestadt Hamburg, LGV (dl-de/by-2-0)"),
        StateWms("he", "https://gds-srv.hessen.de/cgi-bin/lika-services/ogc-free-images.ows", "he_dop20_rgb", 7.76, 49.39, 10.25, 51.66, "© HVBG Hessen"),
        StateWms("mv", "https://www.geodaten-mv.de/dienste/adv_dop", "mv_dop", 10.58, 53.10, 14.42, 54.69, "© GeoBasis-DE/M-V"),
        StateWms("ni", "https://opendata.lgln.niedersachsen.de/doorman/noauth/dop_wms", "ni_dop20", 6.65, 51.29, 11.60, 53.90, "© LGLN Niedersachsen (CC BY 4.0)"),
        StateWms("nw", "https://www.wms.nrw.de/geobasis/wms_nw_dop", "nw_dop_rgb", 5.86, 50.32, 9.46, 52.53, "© Geobasis NRW (dl-de/zero-2-0)"),
        StateWms("rp", "https://geo4.service24.rlp.de/wms/rp_dop20.fcgi", "rp_dop20", 6.11, 48.96, 8.51, 50.94, "© GeoBasis-DE/LVermGeoRP (dl-de/by-2-0)"),
        StateWms("sl", "https://geoportal.saarland.de/freewms/dop2023", "sl_dop20_rgb", 6.35, 49.11, 7.41, 49.64, "© GeoBasis DE/LVGL-SL (dl-de/by-2-0)"),
        StateWms("sn", "https://geodienste.sachsen.de/wms_geosn_dop-rgb/guest", "sn_dop_020", 11.87, 50.17, 15.04, 51.69, "© GeoSN (dl-de/by-2-0)"),
        StateWms("st", "https://www.geodatenportal.sachsen-anhalt.de/wss/service/ST_LVermGeo_DOP_WMS_OpenData/guest", "lsa_lvermgeo_dop20_2", 10.56, 50.94, 13.19, 53.05, "© GeoBasis-DE/LVermGeo ST (dl-de/by-2-0)"),
        StateWms("sh", "https://service.gdi-sh.de/WMS_SH_DOP20col_OpenGBD", "sh_dop20_rgb", 7.86, 53.36, 11.32, 55.06, "© GeoBasis-DE/LVermGeo SH (CC BY 4.0)"),
        StateWms("th", "https://www.geoproxy.geoportal-th.de/geoproxy/services/DOP20", "th_dop", 9.87, 50.20, 12.66, 51.65, "© GeoBasis-DE/TLBG (dl-de/by-2-0)"),
    )
}
