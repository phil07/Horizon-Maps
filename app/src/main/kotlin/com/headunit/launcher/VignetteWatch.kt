package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The vignettes the route needs: for the route options ([now]), and a note before the border, once per country and trip. Main thread. */
internal class VignetteWatch(private val n: NavEngine) {
    var now by mutableStateOf(Vignettes()); private set
    private var lookedAt: Route? = null
    private var knownFor: Route? = null
    private var saidTo: LL? = null
    private val said = HashSet<String>()

    /** Works them out for the chosen route, if it's another one than last time. A lorry pays by the kilometre instead. */
    fun look() {
        val r = if (n.prefs.b(PreferenceKeys.VIGNETTE_WARN, true) && !Vehicle.lorry) n.route else null
        if (r === lookedAt) return
        lookedAt = r
        if (r == null) { now = Vignettes(); return }
        n.scope.launch {
            val v = withContext(Dispatchers.Default) { try { Vignette.along(r) } catch (e: Exception) { softFail(e); Vignettes() } }
            if (lookedAt === r) { now = v; knownFor = r }
        }
    }

    /** While driving: about 30 km before the first road that needs one (a country the drive began in was no news). */
    fun check(p: Fix) {
        look()
        val r = n.route ?: return
        if (knownFor !== r || n.previewing || n.simMode != 0) return
        val to = n.dest?.pos
        if (saidTo != to) { saidTo = to; said.clear(); Vignette.countryOf(p.pos)?.let { said += it } }
        val need = now.needs.firstOrNull { it.off - n.curProgress in 0.0..30_000.0 && it.cc !in said } ?: return
        said += need.cc
        n.raiseAlert("toll", Lang.t("Vignette nötig: ", "Vignette needed: ") + Vignette.name(need.cc), 15_000, force = true,
            sub = Lang.t("In etwa ", "In about ") + Geo.fmtDist(need.off - n.curProgress, n.imperial))
        n.speak(Vignette.spoken(need.cc), true)
    }
}
