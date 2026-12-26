package com.headunit.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.headunit.launcher.MapBinding
import com.headunit.launcher.MapExtras
import com.headunit.launcher.MapLibreNav
import com.headunit.launcher.MapLight
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OsmStyle
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.softFail
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/** The base map without anything standing up from it, with live traffic over the roads when there is a [trafficKey]. */
internal fun flatStyle(json: String, trafficKey: String?, dark: Boolean, heavy: Boolean = false): String {
    val j = JSONObject(json)
    val layers = j.getJSONArray("layers"); val out = JSONArray()
    var traffic = trafficKey == null; var arrows = false
    for (i in 0 until layers.length()) {
        val l = layers.getJSONObject(i)
        if (l.optString("type") == "fill-extrusion") continue
        if (!traffic && l.optString("type") == "symbol") { val tl = MapExtras.trafficLayer(heavy); out.put(tl); for (x in MapExtras.closedLayers(tl)) out.put(x); traffic = true }
        if (!arrows && l.optString("type") == "symbol") { out.put(MapExtras.onewayLayer(dark)); arrows = true }
        out.put(l)
    }
    if (trafficKey != null) j.getJSONObject("sources").put(MapExtras.TRAFFIC, MapExtras.trafficSource(trafficKey))
    return j.put("layers", out).toString()
}

/**
 * The phone's map while Android Auto has the full one, for a passenger who wants to look along (Andreas, issue 4). The full map shares its
 * buildings, trees and lanes between screens, so only one of those can run; this one has none of them, and nothing in common with it: the
 * plain map, the route, traffic and your arrow, driven by the phone's own camera, so the cards and buttons over it work as usual.
 */
@Composable
internal fun PassengerMap(engine: NavEngine, modifier: Modifier) {
    val ctx = LocalContext.current
    val prefs = engine.prefs
    val mode = when (engine.map.lightShown.value) { "day" -> MapLight.DAY; "dawn" -> MapLight.DAWN; "dusk" -> MapLight.DUSK; else -> MapLight.NIGHT }
    val dark = MapLight.darkMap(mode); val dusk = mode == MapLight.DUSK; val dawn = mode == MapLight.DAWN
    val key = prefs.s(PreferenceKeys.API_KEY, "").trim().takeIf { it.isNotEmpty() && !it.startsWith("YOUR_") && prefs.b(PreferenceKeys.TRAFFIC, true) &&
        engine.walk == null && !(engine.previewing && engine.tripMode != "drive") && !(prefs.b(PreferenceKeys.ROUTETRAFFICONLY, false) && engine.route != null && !engine.previewing) }
    val heavy = prefs.b(PreferenceKeys.TRAFFIC_HEAVY, false)
    val style = remember(dark, dusk, dawn, key, heavy) { flatStyle(OsmStyle.json(dark, dusk, dawn), key, dark, heavy) }
    val held = remember { PlainMap(ctx, engine.map) }
    LaunchedEffect(style) { held.setStyle(style) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, held) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_PAUSE -> held.stage(2)
                Lifecycle.Event.ON_RESUME -> held.stage(3)
                Lifecycle.Event.ON_STOP -> held.stage(1)
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs); held.close() }
    }
    AndroidView(factory = { held.box }, modifier = modifier)
}

/** The map view of [PassengerMap], with the app's camera, route and arrow on it. All on the main thread. */
private class PlainMap(ctx: android.content.Context, private val nav: MapBinding) {
    private val view: MapView
    val box: android.widget.FrameLayout
    private var map: MapLibreMap? = null
    private var layers: MapLibreNav? = null
    private var wanted: String? = null
    private var at = 0
    private var closed = false

    init {
        MapLibre.getInstance(ctx.applicationContext)
        com.headunit.launcher.MapNet.install(ctx)
        view = MapView(ctx)
        box = object : android.widget.FrameLayout(ctx) {
            override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
                if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN || e.actionMasked == android.view.MotionEvent.ACTION_UP) nav.onTouched?.invoke()
                return super.dispatchTouchEvent(e)
            }
        }
        val full = android.widget.FrameLayout.LayoutParams.MATCH_PARENT
        box.addView(view, android.widget.FrameLayout.LayoutParams(full, full))
        // (the headlight beam, the road name and the car picture lie over whichever map is shown)
        for (v in listOf<android.view.View>(nav.beamView, nav.roadView, nav.locatorView)) (v.parent as? android.view.ViewGroup)?.removeView(v)
        box.addView(nav.beamView, android.widget.FrameLayout.LayoutParams(full, full))
        box.addView(nav.roadView, android.widget.FrameLayout.LayoutParams(1, 1))
        box.addView(nav.locatorView, android.widget.FrameLayout.LayoutParams(1, 1))
        stage(1)
        view.getMapAsync { m ->
            if (closed) return@getMapAsync
            map = m
            // (the map's credits, the round i, stay; the tilt is the app's 2D/3D button)
            m.uiSettings.isCompassEnabled = false; m.uiSettings.isLogoEnabled = false; m.uiSettings.isTiltGesturesEnabled = false
            // (a second map beside the car's: 30 a second is even enough, and spares the phone)
            try { view.setMaximumFps(30) } catch (e: Throwable) { softFail(e) }
            layers = MapLibreNav(m).also { it.wire(nav, ctx.resources.displayMetrics.density); nav.mirror = it }
            // (the map says it has stopped after every single move: passed on once it has been still for a moment)
            val still = Runnable { if (!closed) nav.cameraIdleOnMirror() }
            m.addOnCameraMoveStartedListener { box.removeCallbacks(still) }
            m.addOnCameraIdleListener { box.removeCallbacks(still); box.postDelayed(still, 200L) }
            load()
            box.post { try { nav.placeLocator() } catch (e: Throwable) { softFail(e) } }
        }
    }

    fun setStyle(json: String) { if (json != wanted) { wanted = json; load() } }

    private fun load() {
        val m = map ?: return; val json = wanted ?: return
        layers?.detach()
        m.setStyle(Style.Builder().fromJson(json)) { st ->
            if (closed || json != wanted) return@setStyle
            // (live traffic: not kept, and fetched again at most every 2 minutes, as on the full map)
            try { st.getSourceAs<org.maplibre.android.style.sources.VectorSource>(MapExtras.TRAFFIC)?.let { it.setVolatile(true); it.setMinimumTileUpdateInterval(120_000L) } } catch (e: Throwable) { softFail(e) }
            for (id in listOf(MapExtras.ONEWAY_DAY, MapExtras.ONEWAY_NIGHT)) st.addImage(id, MapExtras.onewayIcon(view.resources.displayMetrics.density, id))
            st.addImage(MapExtras.CLOSED_ICON, MapExtras.closedIcon(view.resources.displayMetrics.density))
            layers?.install(st)
        }
    }

    /** 0 closed, 1 created, 2 started, 3 drawing: each step once and in order. */
    fun stage(to: Int) {
        while (at < to) { when (at) { 0 -> view.onCreate(null); 1 -> view.onStart(); 2 -> view.onResume() }; at++ }
        while (at > to) { at--; when (at) { 2 -> view.onPause(); 1 -> view.onStop(); 0 -> view.onDestroy() } }
    }

    fun close() {
        if (closed) return
        closed = true
        // (the full map may already have taken over: only its own is let go)
        if (layers != null && nav.mirror === layers) nav.mirror = null
        layers?.detach()
        stage(0)
    }
}
