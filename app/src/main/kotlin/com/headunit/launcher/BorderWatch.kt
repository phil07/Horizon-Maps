package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The countries on the route and the vignettes they need: for the route options, and a note before each border, once per country and trip. Main thread. */
internal class BorderWatch(private val n: NavEngine) {
    /** The countries the route goes through, in order (empty until known). */
    var countries by mutableStateOf<List<Countries.Part>>(emptyList()); private set
    private var needed by mutableStateOf(Vignettes())
    /** The vignettes and section tolls (none when the note is off, or for a lorry: it pays by the kilometre instead). */
    val vignettes: Vignettes get() = if (n.prefs.b(PreferenceKeys.VIGNETTE_WARN, true) && !Vehicle.heavy) needed else Vignettes()   // (a motorhome over 3.5 t: HeavyWatch)

    /** What vignettes and section tolls cost (a car's; null for others), and the tolls on the chosen route by HERE in euros. */
    var prices by mutableStateOf<TollPrices.Prices?>(null); private set
    var hereToll by mutableStateOf<Double?>(null); private set
    /** Norway's toll stations on the chosen route, from its road authority. */
    var norway by mutableStateOf<NorwayRoads.Total?>(null); private set
    /** The motorway tolls of Japan, Taiwan or South Korea on the chosen route, worked out from the published rates. */
    var asia by mutableStateOf<AsiaTolls.Total?>(null); private set

    private var lookedAt: Route? = null
    private var knownFor: Route? = null
    private var tripTo: LL? = null
    private val toldBorder = HashSet<String>()
    private val toldVignette = HashSet<String>()

    /** Whether the note before the border already told about [cc] on this trip. */
    fun told(cc: String) = n.prefs.b(PreferenceKeys.BORDER_NOTE, true) && cc in toldBorder

    /** Works them out for the chosen route, if it's another one than last time. */
    fun look() {
        val r = n.route
        if (r === lookedAt) return
        lookedAt = r; hereToll = null; norway = null; asia = null
        if (r == null) { countries = emptyList(); needed = Vignettes(); return }
        n.scope.launch {
            val (cs, v) = withContext(Dispatchers.Default) { try { Countries.along(r) to Vignette.along(r) } catch (e: Exception) { softFail(e); emptyList<Countries.Part>() to Vignettes() } }
            if (lookedAt === r) { countries = cs; needed = v; knownFor = r; n.heavy.looked(r, cs, v); n.bridges.looked(r, cs); n.webcams.looked(r, cs) }
            if (!v.none) { val p = withContext(Dispatchers.IO) { TollPrices.load(n.ctx) }; prices = if (Vehicle.motorbike || Vehicle.heavy) null else p }
            if (n.previewing && cs.any { it.cc == "NO" }) { val t = withContext(Dispatchers.IO) { NorwayRoads.along(n.ctx, r) }; if (lookedAt === r) norway = t }
            if (n.previewing && r.tollParts.isNotEmpty()) { val t = withContext(Dispatchers.IO) { AsiaTolls.along(n.ctx, r) }; if (lookedAt === r) asia = t }
            // (asked for on the route choice only: not again for every new way found on the road)
            if (lookedAt === r && n.previewing && n.online()) { val sum = withContext(Dispatchers.IO) { TollPrices.hereTotal(n.prefs, r) }; if (lookedAt === r) hereToll = sum }
        }
    }

    /** While driving: the vignette about 30 km before the first road that needs it, the country about 20 km before the border. */
    fun check(p: Fix) {
        look()
        val r = n.route ?: return
        if (knownFor !== r || n.previewing || n.simMode != 0) return
        val to = n.dest?.pos
        // (the country the drive began in is no news)
        if (tripTo != to) {
            tripTo = to
            for (told in listOf(toldBorder, toldVignette)) { told.clear(); Countries.at(p.pos)?.let { told += it } }
        }
        val at = n.curProgress
        vignettes.needs.firstOrNull { it.off - at in 0.0..30_000.0 && it.cc !in toldVignette }?.let { need ->
            toldVignette += need.cc
            n.raiseAlert("toll", Lang.t("Vignette nötig: ", "Vignette needed: ") + Countries.name(need.cc), 15_000, force = true,
                sub = Lang.t("In etwa ", "In about ") + Geo.fmtDist(need.off - at, n.imperial))
            n.speak(L.spoken { Vignette.spoken(need.cc) }, true)
            return
        }
        if (!n.prefs.b(PreferenceKeys.BORDER_NOTE, true)) return
        val next = countries.firstOrNull { it.off - at in 0.0..20_000.0 && it.cc !in toldBorder } ?: return
        toldBorder += next.cc
        val info = BorderDrivingInfo.forCountry(next.cc) ?: return
        n.raiseAlert("border", info.country, 15_000, force = true, sub = info.short(limits = !Vehicle.heavy))
        n.speak(L.spoken { info.spoken(limits = !Vehicle.heavy) }, true, extra = true)
    }
}
