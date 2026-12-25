package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** For motorhomes, trailers, lorries and motorcycles: what the chosen route means for them (on the route options), and the warnings on the way. Main thread. */
internal class HeavyWatch(private val n: NavEngine) {
    private val prefs get() = n.prefs
    private var tolls by mutableStateOf<List<CamperTolls.Hint>>(emptyList())
    private var ban by mutableStateOf<LorryBans.Ban?>(null)
    private var bike by mutableStateOf("")
    private var route: Route? = null
    private val told = HashSet<String>()

    private val camper get() = Vehicle.camper && Vehicle.heavy && prefs.b(PreferenceKeys.VIGNETTE_WARN, true)
    private val banned get() = Vehicle.lorry && Vehicle.weightT10 > 75 && prefs.b(PreferenceKeys.LORRY_BANS, true)
    private val windy get() = (Vehicle.sized || Vehicle.motorbike) && prefs.b(PreferenceKeys.WIND_WARN, true)
    val clockOn: Boolean get() = Vehicle.lorry && prefs.b(PreferenceKeys.DRIVE_CLOCK, true)

    /** The countries and vignette roads of the chosen route are known. */
    fun looked(r: Route, countries: List<Countries.Part>, needs: Vignettes) {
        if (route?.let { Geo.dist(it.pts.last(), r.pts.last()) > 500.0 } != false) told.clear()
        route = r
        tolls = if (camper) CamperTolls.along(needs.needs, countries) else emptyList()
        ban = if (banned) findBan(r, countries) else null
        bike = ""
        if (Vehicle.motorbike && n.previewing && n.online()) n.scope.launch {
            val found = withContext(Dispatchers.IO) { (0..5).mapNotNull { i -> if (i * 25_000.0 < r.len && route === r) LorryLimits.along(r, i * 25_000.0, 25_000.0) else null }.flatten().count { it.kind == "bikeban" } }
            if (route === r && found > 0) bike = if (found == 1) Lang.t("1 Straße auf der Route ist jetzt für Motorräder gesperrt", "1 road on the route is closed to motorcycles now") else Lang.t("$found Straßen auf der Route sind jetzt für Motorräder gesperrt", "$found roads on the route are closed to motorcycles now")
        }
    }

    private fun time(ms: Long): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.of("Europe/Berlin"))

    private fun findBan(r: Route, countries: List<Countries.Part>): LorryBans.Ban? {
        val parts = countries.ifEmpty { listOf(Countries.Part(n.detectedCountry.uppercase(), 0.0)) }
        val start = maxOf(n.departAtMs, System.currentTimeMillis()); val here = if (n.previewing) 0.0 else n.curProgress
        fun at(off: Double) = time(start + ((off - here).coerceAtLeast(0.0) / r.len.coerceAtLeast(1.0) * r.time * 1000).toLong())
        for ((i, c) in parts.withIndex()) if (c.cc == "DE") {
            val end = parts.getOrNull(i + 1)?.off ?: r.len
            if (end <= here) continue
            LorryBans.hit(at(c.off), at(end))?.let { return it }
            for ((k, s) in r.steps.withIndex()) {
                if (s.off < maxOf(c.off, here) || s.off > end) continue
                val road = Autobahn.roadOf(s.ref) ?: Autobahn.roadOf(s.street) ?: continue
                val mid = (s.off + (r.steps.getOrNull(k + 1)?.off ?: r.len)) / 2
                (LorryBans.summer(road, at(s.off)) ?: LorryBans.summer(road, at(mid)))?.let { return it }
            }
        }
        return null
    }

    /** The worst gust from the side on the route, from [from] metres on: how strong, and where. */
    private fun gust(r: Route, from: Double): Pair<Double, RouteWx>? = if (!windy) null else n.routeWx.filter { it.off >= from }
        .map { SideWind.across(it.gustKmh, it.windFrom, n.pointAt(r, it.off).second) to it }.filter { it.first >= SideWind.FROM_KMH }.maxByOrNull { it.first }

    private fun kmh(v: Double) = if (n.imperial) "${Math.round(v / 1.609344)} mph" else "${Math.round(v / 5) * 5} km/h"

    /** For the route options. */
    fun lines(): List<String> {
        val r = n.route
        return listOfNotNull(CamperTolls.line(tolls), ban?.let { LorryBans.line(it) }, if (clockOn && clock.seen > 0L) DriveClock.line(clock) else null,
            r?.let { gust(it, 0.0) }?.let { (v, wx) -> Lang.t("Seitenwind: Böen bis ${kmh(v)}", "Side wind: gusts of up to ${kmh(v)}") + (if (wx.minutes >= 10) Lang.t(" in etwa ${Geo.fmtDur(wx.minutes * 60.0)}", " in about ${Geo.fmtDur(wx.minutes * 60.0)}") else "") },
            bike.takeIf { it.isNotEmpty() })
    }
    val warns: Boolean get() = tolls.isNotEmpty() || ban != null || bike.isNotEmpty()

    // ---- on the road ----

    private var clock by mutableStateOf(DriveClock.parse(prefs.s(PreferenceKeys.DRIVE_CLOCK_STATE, "")))
    private var savedAt = 0L

    private fun say(key: String, kind: String, title: String, sub: String, spoken: String): Boolean {
        if (!told.add(key)) return false
        n.raiseAlert(kind, title, 12_000, force = true, sub = sub)
        n.speak(L.spoken { spoken }, true)
        return true
    }

    fun check(p: Fix) {
        if (n.simMode != 0 || n.quiet()) return
        if (clockOn) tickClock(p)
        val r = n.route ?: return
        if (n.previewing || route !== r) return
        val at = n.curProgress
        ban?.let { b -> if (say("ban", "holiday", b.name, LorryBans.line(b).removePrefix(b.name).trimStart(',', ' '), Lang.t("Achtung: ${b.name}. Prüfe, ob es für deine Fahrt gilt.", "Note: ${b.name}. Check whether it applies to your trip."))) return }
        tolls.firstOrNull { it.off - at in -500.0..30_000.0 && it.off > 0.0 && "toll${it.cc}" !in told }?.let { t ->
            if (say("toll${t.cc}", "toll", Countries.name(t.cc) + ": " + t.rule.name, Lang.t("Wohnmobil über 3,5 t", "Motorhome over 3.5 t"), t.rule.spoken)) return
        }
        gust(r, at)?.takeIf { it.second.off - at < 25_000.0 }?.let { (v, _) ->
            say("wind${Math.round(v / 20)}", "rain", Lang.t("Starker Seitenwind", "Strong side wind"), Lang.t("Böen bis ${kmh(v)}", "Gusts of up to ${kmh(v)}"),
                Lang.t("Achtung, starker Seitenwind voraus. Fahr langsamer, vor allem auf Brücken.", "Mind the strong side wind ahead. Slow down, above all on bridges."))
        }
    }

    private fun tickClock(p: Fix) {
        val now = System.currentTimeMillis()
        if (now - clock.seen in 0L..900L) return
        val was = clock
        clock = DriveClock.tick(was, now, p.speed > 1.4)
        if (now - savedAt > 60_000L || clock.still != was.still) { savedAt = now; prefs.put(PreferenceKeys.DRIVE_CLOCK_STATE, clock.text()) }
        if (clock.block < was.block) told.removeAll { it.startsWith("clock") }
        val left = clock.left; val rest = if (clock.half) 30 else 45
        if (p.speed > 1.4) when {
            left == 0 -> say("clock0", "break", Lang.t("Lenkzeit erreicht", "Driving time is up"), Lang.t("Jetzt $rest Min. Pause", "Take a $rest min break now"), Lang.t("Du bist viereinhalb Stunden gefahren. Mach jetzt $rest Minuten Pause.", "You have driven for four and a half hours. Take a break of $rest minutes now."))
            left <= 30 * 60 -> if (say("clock30", "break", Lang.t("Pause in ${left / 60} Min. fällig", "Break due in ${left / 60} min"), Lang.t("$rest Min. Pause einplanen", "Plan a $rest min break"), Lang.t("In einer halben Stunde ist deine Pause fällig. Ich zeige dir Parkplätze.", "Your break is due in half an hour. Here are places to park."))
                && n.route != null && !n.previewing && n.nearbyKind == null) n.loadNearby("lorrypark", false)
        }
        if (clock.day >= DriveClock.DAY) say("clockday", "break", Lang.t("9 Stunden gefahren", "9 hours driven"), Lang.t("Tageslenkzeit erreicht", "The day's driving time is up"), Lang.t("Du bist heute neun Stunden gefahren. Die Tageslenkzeit ist erreicht.", "You have driven for nine hours today. The day's driving time is up."))
    }
}
