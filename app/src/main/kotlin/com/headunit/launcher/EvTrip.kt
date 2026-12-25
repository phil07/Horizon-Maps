package com.headunit.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The charging stops of an electric trip: planned for every route on offer, put on the trip as it starts, and looked at again
 * while driving when the battery or the way turns out different. [EvPlanner] does the sums, this gets it the chargers and the
 * battery use, and changes the trip.
 */
class EvTrip(private val n: NavEngine) {
    /** The charging stops put on this trip. One you take off stays in here, so it doesn't come back by itself. */
    private var put by mutableStateOf<List<EvStop>>(emptyList())
    /** The plan of each route on offer that has been worked out. */
    private var plans by mutableStateOf<List<Pair<Route, EvPlan>>>(emptyList())
    /** True while the routes on offer are still being planned. */
    var pending by mutableStateOf(false); private set
    /** Why the stops don't get you there, looked at while driving; null when they do. */
    private var shortNow: EvShort? = null
    /** Start was tapped before the plan was there: the trip starts as soon as it is. */
    private var startWaiting = false
    private var asked = 0
    private var checkedAt = 0L
    private var checking = false

    private val prefs get() = n.prefs
    val on: Boolean get() = n.isEv && prefs.b(PreferenceKeys.SMARTFUEL, true)

    private fun same(a: LL, b: LL) = Geo.dist(a, b) < 30.0
    private fun stopFor(p: Place): EvStop? = put.firstOrNull { same(it.n.place.pos, p.pos) }

    /** The charging stops still ahead on this trip, in order. */
    val planned: List<EvStop> get() = if (put.isEmpty()) emptyList() else n.via.mapNotNull { stopFor(it) }
    fun isCharging(p: Place): Boolean = stopFor(p) != null
    /** The stops you chose yourself: what is saved with a trip (the charging is planned afresh for the battery of the day). */
    fun ownStops(): List<Place> = n.via.filter { stopFor(it)?.own != false }
    private fun someTakenOff() = put.any { s -> n.via.none { same(it.pos, s.n.place.pos) } }

    /** What charging at [s] costs in euros, where the price is known, and the price itself. */
    internal fun cost(s: EvStop): Double? = ChargePrices.known(prefs, s.n)?.let { it.total((s.toPct - s.arrPct).coerceAtLeast(0) / 100.0 * n.ev.evBatteryKwh(), s.minutes) }
    /** What all of [stops] cost together, null unless every price is known. */
    internal fun cost(stops: List<EvStop>): Double? { var sum = 0.0; for (s in stops) sum += cost(s) ?: return null; return sum.takeIf { stops.isNotEmpty() } }

    fun planFor(r: Route): EvPlan? = plans.firstOrNull { it.first === r }?.second
    /** What charging adds to route [r] on offer, in seconds: its plan, or the stops already on the trip. */
    fun extraSecs(r: Route): Double = if (put.isNotEmpty() && planned.isNotEmpty()) secsAtStops() else planFor(r)?.extraSecs ?: 0.0
    /** The time at the charging stops among the next [count] stops, in seconds. */
    fun secsAtStops(count: Int = n.via.size): Double =
        if (put.isEmpty()) 0.0 else n.via.take(count).sumOf { p -> stopFor(p)?.let { (it.minutes + EvPlan.PLUG_MIN) * 60.0 } ?: 0.0 }

    // ---- what is to be left on arrival, for this trip only ----

    private fun reserveFor(): Pair<Int, LL>? = prefs.s(PreferenceKeys.EV_TRIP_RESERVE, "").split(',').mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 3 }?.let { it[0].toInt() to LL(it[1], it[2]) }
    /** The battery level (%) wanted at this destination; null: the usual reserve from Settings. */
    val tripReserve: Int? get() = reserveFor()?.takeIf { (_, at) -> n.dest?.pos?.let { Geo.dist(it, at) < 300.0 } == true }?.first
    fun setTripReserve(pct: Int?) {
        val d = n.dest?.pos ?: return
        prefs.put(PreferenceKeys.EV_TRIP_RESERVE, if (pct == null) "" else String.format(java.util.Locale.US, "%d,%.5f,%.5f", pct, d.lat, d.lon))
        settingsChanged()
    }

    /** The trip is over, or another one is coming. */
    fun reset() { warmed.clear(); full.clear(); toldFull.clear(); known = emptyList(); picked = emptyList(); put = emptyList(); plans = emptyList(); tips = emptyList(); pending = false; startWaiting = false; shortNow = null; asked++; checkedAt = 0L }

    /** Another destination: the charge at the last charging stop becomes the battery now, which can be changed on the route options. */
    fun newTrip() {
        reset()
        val ev = n.ev
        if (ev.evChargeRefPct < 0) return
        if (!n.evLive) prefs.put(PreferenceKeys.EV_CHARGE_PCT, n.evNowPct().coerceIn(5, 100))
        ev.evChargeRefPct = -1.0; ev.evChargeRefAt = 0L; ev.evSinceNav = 0.0; ev.evSave()
    }

    /** The other screen (phone or car) runs this trip with these charging stops: they are taken over. */
    fun join(stops: List<EvStop>) { put = stops }

    // ---- the routes on offer ----

    /** Plans the charging of every route on offer, all at once. [picked]: a certain one was asked for, so the quickest isn't put first. */
    fun routesOffered(picked: Boolean) {
        val gen = ++asked
        plans = emptyList(); pending = false; startWaiting = false; userPicked = picked
        if (!on || put.isNotEmpty()) return
        val rs = n.routes
        pending = true
        n.scope.launch {
            try {
                rs.map { r -> async { val p = plan(r); if (p != null && gen == asked) plans = plans + (r to p) } }.awaitAll()
            } finally { if (gen == asked) pending = false }
            if (gen != asked || n.routes !== rs) return@launch
            n.route?.let { lookAround(it) }
            if (!n.previewing) { n.route?.let { r -> planFor(r)?.let { settle(r, it) } }; return@launch }
            // the quickest one counting its charging goes first, unless you have picked one yourself
            val best = rs.indices.minByOrNull { i -> rs[i].time + (planFor(rs[i])?.let { it.extraSecs + if (it.short != null) 1e6 else 0.0 } ?: 0.0) }
            if (best != null && best != n.active && !userPicked) n.selectRoute(best, byUser = false)
            if (startWaiting) { startWaiting = false; n.beginNavigation() }
        }
    }

    /** What there is around the stops of route [r], for the list of them. */
    private fun lookAround(r: Route) { val at = (planFor(r)?.stops ?: return).map { it.n.place.pos }; if (at.isNotEmpty() && n.online()) n.scope.launch { AroundCharger.fetch(at) } }

    /** You chose a route yourself. */
    var userPicked = false

    /** The battery or the reserve was changed on the route options: planned again. */
    fun settingsChanged() { if (n.previewing) routesOffered(userPicked) else recheck(force = true) }

    /**
     * Start on the route choice: true when the trip mustn't start just yet, as the plan is still being worked out or its charging
     * stops go onto the route first (it starts by itself then).
     */
    fun holdStart(): Boolean {
        if (!on) return false
        if (pending) {
            if (!startWaiting) n.toast(Lang.t("Ladestopps werden noch geplant, die Navigation startet gleich …", "Still planning the charging stops, starting in a moment …"), 3500)
            startWaiting = true
            return true
        }
        // (the way through the stops is being worked out: it starts with that)
        if (put.isNotEmpty()) return n.busy
        val r = n.route ?: return false
        val p = planFor(r) ?: return false
        if (p.stops.isEmpty()) return false
        val stops = inOrder(r, ownStops(), p.stops)
        put = p.stops
        n.startWithStops(stops)
        return true
    }

    private fun inOrder(r: Route, own: List<Place>, charging: List<EvStop>): List<Place> =
        (own.filter { o -> charging.none { same(it.n.place.pos, o.pos) } } + charging.map { it.n.place }).sortedBy { RouteExtras.project(r, it.pos, 5000.0)?.first ?: Double.MAX_VALUE }

    // ---- under way ----

    private val warmed = HashSet<String>()
    /** A while before the next fast charger: a reminder to warm the battery, which only the car itself can do. Once for each stop. */
    fun preheat() {
        val before = prefs.i(PreferenceKeys.EV_PREHEAT, PREHEAT_MIN)
        if (before <= 0 || !on || n.quiet() || n.simMode != 0) return
        val e = n.stopEtas.firstOrNull() ?: return
        val s = stopFor(e.place) ?: return
        if (!preheatNow(e.secs, before, s.n.kw) || !warmed.add("%.4f,%.4f".format(java.util.Locale.US, e.place.pos.lat, e.place.pos.lon))) return
        val min = Math.round(e.secs / 60.0).toInt()
        val say = Lang.t("In $min Min. am Schnelllader: Jetzt den Akku im Auto vorwärmen", "Fast charger in $min min: warm up the battery in the car now")
        // (many cars warm it by themselves when the charger is the destination in their own navigation)
        if (n.isCar) n.toast(say, 9000) else n.toastAction(say, Lang.t("Ans Auto", "To the car"), 12_000) { CarApp.send(n.ctx, s.n.place) }
        n.speak(L.spoken { Lang.t("In $min Minuten erreichst du den Schnelllader. Wärme jetzt den Akku vor.", "You reach the fast charger in $min minutes. Warm up the battery now.") }, true)
    }

    /** The stop [p] is reached. At a charging stop the battery counts from the level planned there, until the car reports a newer one. */
    fun reached(p: Place) {
        val s = stopFor(p) ?: return
        val ev = n.ev
        try { ChargeWatch.arrived(n.ctx, prefs, s, ChargePrices.known(prefs, s.n)) } catch (e: Exception) { softFail(e) }
        ev.evChargeRefPct = s.toPct.toDouble(); ev.evChargeRefAt = System.currentTimeMillis(); ev.evSinceCharge = 0.0; ev.evRefPct = -1; ev.evSave()
        put = put - s
    }

    /** The battery (%) at the end of route [r], from [startPct] at [here], with [use] kWh along it: it goes up at each charging stop ahead. */
    fun arrivalPct(r: Route, use: DoubleArray, len: Double, here: Double, startPct: Double, safety: Double): Double {
        val batt = n.ev.evBatteryKwh()
        var pct = startPct; var at = here
        for ((off, s) in offsets(r)) {
            if (off <= here) continue
            pct = maxOf(pct - EvModel.between(use, len, at, off) * safety / batt * 100.0, s.toPct.toDouble())
            at = off
        }
        return pct - EvModel.between(use, len, at, len) * safety / batt * 100.0
    }

    // (asked for several times a second, so where the stops are on the route is kept)
    private var offsFor: Route? = null
    private var offsStops: List<EvStop> = emptyList()
    private var offs: List<Pair<Double, EvStop>> = emptyList()
    private fun offsets(r: Route): List<Pair<Double, EvStop>> {
        val ps = planned
        if (offsFor !== r || offsStops != ps) {
            offs = ps.mapNotNull { s -> RouteExtras.project(r, s.n.place.pos, 400.0)?.let { it.first to s } }.sortedBy { it.first }
            offsFor = r; offsStops = ps
        }
        return offs
    }

    /** (The phone leaves it to the car while the car's screen is connected, so the two don't change the trip against each other.) */
    private fun mayChange() = on && !n.previewing && n.route != null && !n.quiet()

    /** The battery or the use turned out different from what was planned with (at most every 3 minutes, unless [force]). */
    fun recheck(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!mayChange() || checking || (!force && now - checkedAt < 180_000L)) return
        val r = n.route ?: return
        checkedAt = now; checking = true
        n.scope.launch {
            try {
                val pl = planner(r)
                if (n.route !== r || !mayChange()) return@launch
                val have = planned
                when {
                    have.isEmpty() -> if (pl.reaches() || someTakenOff()) { shortNow = null; return@launch }
                    // (with a little to spare, so a battery right on the edge doesn't take the stop off and put it back)
                    have.none { it.fixed || it.own } && pl.reaches(spareKwh = 0.08 * n.ev.evBatteryKwh()) -> {
                        n.changeStopsLive(ownStops()) { put = emptyList(); n.toast(Lang.t("Der Akku reicht bis zum Ziel: kein Ladestopp mehr nötig", "The battery reaches the destination: no charging stop needed any more"), 6000) }
                        return@launch
                    }
                    else -> pl.follow(offsets(r).map { (off, s) -> s.copy(n = s.n.copy(dist = off)) })?.takeIf { it.size == have.size }?.let { put = it; shortNow = null; return@launch }
                }
                val p = plan(r) ?: return@launch
                if (n.route === r && mayChange()) settle(r, p)
            } catch (e: Exception) { if (e is CancellationException) throw e; softFail(e) } finally { checking = false }
        }
    }

    /**
     * After a new way was found on the road. When the way through the charging stops has become clearly longer than the way without
     * them (more than 5 minutes on top of their own detours), they are planned again for the direct way; else they are only checked.
     */
    fun rerouted() {
        if (!mayChange()) return
        val r = n.route ?: return
        val have = planned
        if (have.isEmpty()) { recheck(force = true); return }
        n.scope.launch {
            try {
                val direct = n.wayThrough(ownStops()) ?: return@launch
                fun moved() = n.route !== r || planned != have || !mayChange()
                if (moved()) return@launch
                if ((r.time - direct.time) / 60.0 - have.sumOf { maxOf(0, it.n.detourMin) } <= 5.0) { recheck(force = true); return@launch }
                val p = plan(direct) ?: return@launch
                if (p.short == null && !moved()) settle(direct, p)
            } catch (e: Exception) { if (e is CancellationException) throw e; softFail(e) }
        }
    }

    // ---- a charger that is full, and choosing another one ----

    /** Chargers found full or out of order, and when: left out of the plans for half an hour. */
    private val full = HashMap<LL, Long>()
    private val toldFull = HashSet<LL>()
    private var fullAt = 0L
    private fun isFull(p: LL) = full.any { (at, t) -> same(at, p) && System.currentTimeMillis() - t < 30 * 60_000L }

    /** In the last half hour before a charging stop: whether anything is free there, and another charger when nothing is. */
    fun watchFull() {
        val now = System.currentTimeMillis()
        if (!prefs.b(PreferenceKeys.EV_AVOID_FULL, true) || !mayChange() || checking || now - fullAt < 180_000L || !n.online()) return
        val e = n.stopEtas.firstOrNull() ?: return
        val s = stopFor(e.place) ?: return
        if (e.secs > 30 * 60.0 || e.secs < 3 * 60.0) return
        val r = n.route ?: return
        fullAt = now
        n.scope.launch {
            try {
                val (free, total) = n.chargerFree(listOf(s.n))[0] ?: return@launch
                val pos = s.n.place.pos
                if (free > 0) { full.remove(pos); toldFull -= pos; return@launch }
                if (n.route !== r || !mayChange() || planned.firstOrNull() != s) return@launch
                val name = s.n.place.name
                val all = Lang.t(if (total == 1) "Der Ladepunkt ist gerade belegt oder defekt" else "Alle $total Ladepunkte sind gerade belegt oder defekt", if (total == 1) "The charge point is in use or out of order" else "All $total charge points are in use or out of order")
                if (!s.fixed && !s.own) {
                    full[pos] = now
                    val p = plan(r)
                    val more = p?.let { (it.extraSecs - planned.sumOf { x -> (x.minutes + EvPlan.PLUG_MIN + maxOf(0, x.n.detourMin)) * 60.0 }) / 60.0 }
                    if (p != null && p.short == null && more != null && more <= MORE_FOR_FREE && n.route === r) { settle(r, p, "$name: $all"); return@launch }
                }
                if (toldFull.add(pos)) {
                    n.toast("$name: $all", 8000)
                    n.speak(L.spoken { Lang.t("An deinem nächsten Ladestopp ist gerade nichts frei.", "Nothing is free at your next charging stop right now.") }, true)
                }
            } catch (e: Exception) { if (e is CancellationException) throw e; softFail(e) }
        }
    }

    /** Another charger in place of a planned one: the stops with it, what it adds to the trip in minutes, and what is free there now. */
    class Other(val stop: EvStop, val stops: List<EvStop>, val moreMin: Int, val free: Pair<Int, Int>?)

    /** The chargers found along the way, for [others]. */
    private var known: List<Nearby> = emptyList()

    /** Up to [MOST_OTHERS] chargers that could take the place of [s] on the chosen route, the quickest first. */
    suspend fun others(s: EvStop): List<Other> = try {
        val r = n.route
        if (r == null) emptyList() else {
            val stops = planned.ifEmpty { planFor(r)?.stops.orEmpty() }.map { x -> x.copy(n = x.n.copy(dist = RouteExtras.project(r, x.n.place.pos, 3000.0)?.first ?: x.n.dist)) }
            val i = stops.indexOfFirst { same(it.n.place.pos, s.n.place.pos) }
            if (i < 0) emptyList() else {
                val pl = planner(r)
                if (known.isEmpty()) known = chargersAlong(r, if (n.previewing) 0.0 else n.curProgress)
                fun secs(l: List<EvStop>) = l.sumOf { (it.minutes + EvPlan.PLUG_MIN + maxOf(0, it.n.detourMin)) * 60.0 }
                val was = secs(pl.follow(stops) ?: stops)
                val found = withContext(Dispatchers.Default) {
                    val lo = stops.getOrNull(i - 1)?.n?.dist ?: 0.0; val hi = stops.getOrNull(i + 1)?.n?.dist ?: Double.MAX_VALUE
                    val liked = ChargeOperators.mine(prefs)
                    known.asSequence().filter { it.kw != null && !same(it.place.pos, s.n.place.pos) && Math.abs(it.dist - stops[i].n.dist) < 90_000.0 }
                        .mapNotNull { c -> RouteExtras.project(r, c.place.pos, 3000.0)?.let { c.copy(dist = it.first) } }.filter { it.dist > lo + 500 && it.dist < hi - 500 }
                        .mapNotNull { c ->
                            val at = EvStop(c, 0, 0, 0, liked(c.op.orEmpty() + " " + c.place.name), fixed = true)
                            pl.follow(stops.toMutableList().also { it[i] = at })?.let { l -> Other(l[i], l, Math.round((secs(l) - was) / 60.0).toInt(), null) }
                        }.sortedBy { it.moreMin + if ((it.stop.n.points ?: 3) < 3) 4 else 0 }.toList()
                }
                // (not six pillars of the same rest area: each at least 2 km from the ones before it, or of another network)
                val pick = ArrayList<Other>()
                for (o in found) { if (pick.size == MOST_OTHERS) break; if (pick.none { Geo.dist(it.stop.n.place.pos, o.stop.n.place.pos) < 2000.0 && it.stop.n.op == o.stop.n.op }) pick += o }
                ChargePrices.fetch(n.ctx, prefs, pick.map { it.stop.n }, 3_000L)
                val free = if (n.online()) kotlinx.coroutines.withTimeoutOrNull(6_000L) { n.chargerFree(pick.map { it.stop.n }) }.orEmpty() else emptyMap()
                AroundCharger.fetch(pick.map { it.stop.n.place.pos })
                pick.mapIndexed { k, o -> Other(o.stop, o.stops, o.moreMin, free[k]) }
            }
        }
    } catch (e: Exception) { if (e is CancellationException) throw e; softFail(e); emptyList() }

    /** The chargers chosen on the route choice: kept when the trip is planned again there (another reserve, another battery level). */
    private var picked: List<Nearby> = emptyList()

    /** You chose [o]: it goes on the trip and stays there, also when the stops are planned again. */
    fun choose(o: Other) {
        val r = n.route ?: return
        if (n.previewing) { if (put.isEmpty()) picked = o.stops.filter { it.fixed && !it.own }.map { it.n }; if (put.isEmpty()) plans = plans.map { (x, p) -> x to if (x === r) EvPlan(o.stops) else p } }
        else if (planned.isNotEmpty()) n.changeStopsLive(inOrder(r, ownStops(), o.stops)) { put = o.stops; n.toast(Lang.t("Neuer Ladestopp: ", "New charging stop: ") + o.stop.n.place.name, 4000) }
    }

    /** While driving: puts the stops of [p] (planned on [r]) on the trip in place of those there now, and says so ([why] first). */
    private fun settle(r: Route, p: EvPlan, why: String = "") {
        if (!mayChange()) return
        if (p.short != null && p.short != shortNow) n.toast(warning(p.short), 7000)
        shortNow = p.short
        val have = planned
        if (p.stops.isEmpty() || (have.isEmpty() && someTakenOff())) return
        if (p.stops.size == have.size && p.stops.all { s -> have.any { Geo.dist(it.n.place.pos, s.n.place.pos) < 300.0 } }) return
        val names = p.stops.joinToString(", ") { it.n.place.name }
        n.changeStopsLive(inOrder(r, ownStops(), p.stops)) {
            put = p.stops
            if (have.isEmpty()) {
                n.toast(Lang.t("Ladestopp eingeplant: ", "Charging stop added: ") + names, 7000)
                n.speak(L.spoken { Lang.t("Der Akku reicht nicht bis zum Ziel. Ein Ladestopp ist eingeplant.", "The battery won't reach the destination. A charging stop has been added.") }, true)
            } else {
                n.toast((if (why.isEmpty()) "" else "$why. ") + Lang.t("Ladestopps neu geplant: ", "Charging stops planned again: ") + names, 7000)
                n.speak(L.spoken { Lang.t("Die Ladestopps sind neu geplant.", "The charging stops have been planned again.") }, true)
            }
        }
    }

    /** The warning for a plan that falls short, in words. */
    fun warning(s: EvShort): String {
        val km = Geo.fmtDist(reserveKm(PreferenceKeys.EV_CHARGER_KM, CHARGER_KM) * 1000.0, n.imperial)
        val kw = minKw()
        return when (s) {
            EvShort.OFFLINE -> Lang.t("Ohne Internet können keine Ladestopps geplant werden. Der Akku reicht nicht bis zum Ziel.", "No internet: charging stops can't be planned, and the battery won't reach the destination.")
            EvShort.TOO_MANY -> Lang.t("Mehr als ${EvPlanner.MAX_STOPS} Ladestopps: Die Strecke ist für diese Planung zu lang.", "More than ${EvPlanner.MAX_STOPS} charging stops: the trip is too long for this plan.")
            EvShort.NO_CHARGER -> if (kw > 0) Lang.t("Kein Ladepunkt mit mindestens $kw kW ist mit $km Reserve erreichbar.", "No charger of at least $kw kW can be reached with $km left.")
                else Lang.t("Kein Ladepunkt ist mit $km Reserve erreichbar.", "No charger can be reached with $km left.")
        }
    }

    // ---- what the plan is made from ----

    private fun reserveKm(key: String, usual: Int) = prefs.i(key, usual).coerceIn(0, 500)
    private fun minKw() = prefs.i(PreferenceKeys.EV_MIN_KW, MIN_KW)

    /** The sums for route [r], from where the car is on it (from its start while the routes are on offer). */
    private suspend fun planner(r: Route, capKmh: Double? = null): EvPlanner {
        val ev = n.ev
        val len = r.cum.lastOrNull()?.takeIf { it > 0.0 } ?: r.len
        // the heights first (hills change the use a lot)
        ev.evLoadElev(r, len)
        val use = withContext(Dispatchers.Default) { ev.evCurve(r, len, capKmh) }
        // the reserve is a distance: what this route takes for it, with its speeds, hills and weather
        val perKm = (use.last() / (len / 1000.0)).takeIf { len > 1000.0 && it > 0.05 } ?: ev.evBaseKwhPerKm()
        val batt = ev.evBatteryKwh(); val temp = ev.evTemp()
        // (a level read a while ago may be off: a little more is kept in hand)
        val old = ev.evStaleKwh()
        return EvPlanner(use, len, if (r === n.route && !n.previewing) n.curProgress.coerceIn(0.0, len) else 0.0, ev.evNowEstimatePct() / 100.0 * batt, batt,
            tripReserve?.let { minOf(batt * it / 100.0, batt * 0.9) } ?: minOf(reserveKm(PreferenceKeys.EV_DEST_KM, DEST_KM) * perKm + old, batt * 0.8), minOf(reserveKm(PreferenceKeys.EV_CHARGER_KM, CHARGER_KM) * perKm + old, batt * 0.5)) { a, b, kw, warm ->
            EvCars.chargeMinutes(prefs, a, b, batt, kw, EvModel.chargeTempFactor(temp, warm))
        }
    }

    /** Driving no faster than [kmh] saves [stops] charging stops and takes [moreMin] minutes more (less than 0: it is even quicker). */
    class Slower(val kmh: Int, val stops: Int, val moreMin: Int)
    private var tips by mutableStateOf<List<Pair<Route, Slower>>>(emptyList())
    fun slowerTip(r: Route): Slower? = if (planned.isEmpty()) tips.firstOrNull { it.first === r }?.second else null

    /** Whether driving a little slower saves a stop of [base] at no great loss of time: the fastest such speed. */
    private suspend fun slower(r: Route, base: EvPlan, chargers: List<Nearby>, mine: (Nearby) -> Boolean, extra: Int, fewest: Boolean): Slower? {
        val ev = n.ev
        for (kmh in listOf(130, 120, 110, 100)) {
            val secs = EvModel.capSecs(r.limits, kmh.toDouble(), ev.evStyle(), ev.evFreeKmh())
            if (secs < 60.0) continue
            val p = planner(r, kmh.toDouble()).let { pl -> withContext(Dispatchers.Default) { pl.quickest(chargers, mine, extra, fewest = fewest) } }
            val more = secs + p.extraSecs - base.extraSecs
            if (p.short == null && p.stops.size < base.stops.size && more <= SLOWER_MIN * 60.0) return Slower(kmh, base.stops.size - p.stops.size, Math.round(more / 60.0).toInt())
        }
        return null
    }

    /** The charging plan of route [r]; null when it couldn't be worked out. */
    private suspend fun plan(r: Route): EvPlan? = try {
        val pl = planner(r)
        when {
            pl.reaches() -> EvPlan(emptyList())
            !n.online() -> EvPlan(emptyList(), EvShort.OFFLINE)
            else -> {
                val liked = ChargeOperators.mine(prefs)
                val found = chargersAlong(r, if (r === n.route && !n.previewing) n.curProgress else 0.0)
                if (r === n.route || known.isEmpty()) known = found
                // the chargers you chose: one of the plan, or a stop of your own that is a charger (it keeps its name)
                val kept = planned.filter { it.fixed || it.own }
                val own = ownStops().mapNotNull { o -> found.filter { it.kw != null && Geo.dist(it.place.pos, o.pos) < 40.0 }.maxByOrNull { it.kw ?: 0 }?.copy(place = o) }
                val chosen = (kept.filter { it.fixed && !it.own }.map { it.n } + if (put.isEmpty()) picked else emptyList()).mapNotNull { k -> RouteExtras.project(r, k.place.pos, 3000.0)?.let { k.copy(dist = it.first) } } + own
                val chargers = found.filter { c -> !isFull(c.place.pos) && chosen.none { Geo.dist(it.place.pos, c.place.pos) < 40.0 } } + chosen
                val must = { c: Nearby -> chosen.any { it === c } }; val fewest = prefs.b(PreferenceKeys.EV_FEWEST, false)
                fun marked(p: EvPlan) = if (chosen.isEmpty()) p else EvPlan(p.stops.map { s -> if (must(s.n)) s.copy(fixed = true, own = own.any { it === s.n }) else s }, p.short)
                val mine = { c: Nearby -> liked(c.op.orEmpty() + " " + c.place.name) }; val extra = prefs.i(PreferenceKeys.EV_PREF_MIN, PREF_MIN).coerceIn(0, 120)
                val base = withContext(Dispatchers.Default) { pl.quickest(chargers, mine, extra, must, fewest) }
                if (n.previewing && base.short == null && base.stops.isNotEmpty() && chosen.isEmpty()) slower(r, base, chargers, mine, extra, fewest)?.let { t -> tips = tips.filter { it.first !== r } + (r to t) }
                // (the prices are a bonus: the plan doesn't wait long for them)
                if (!prefs.b(PreferenceKeys.EV_CHEAP, false)) { ChargePrices.fetch(n.ctx, prefs, base.stops.map { it.n }, 3_000L); marked(base) } else {
                    ChargePrices.fetch(n.ctx, prefs, base.stops.flatMap { s -> listOf(s.n) + chargers.filter { it.kw != null && it.dist in s.n.dist - EvPlanner.CHEAP_M..s.n.dist }.sortedByDescending { it.kw }.take(8) }, 8_000L)
                    marked(withContext(Dispatchers.Default) { pl.quickest(chargers, mine, extra, must, fewest) { ChargePrices.known(prefs, it)?.perKwh } })
                }
            }
        }
    } catch (e: Exception) { if (e is CancellationException) throw e; softFail(e); null }

    /** The chargers along [r] from [from] metres on, with where they are on it and the minutes of detour, by the choices in Settings. */
    private suspend fun chargersAlong(r: Route, from: Double): List<Nearby> = coroutineScope {
        val detourMin = prefs.i(PreferenceKeys.EV_DETOUR_MIN, 0).takeIf { it > 0 } ?: 10
        val reachM = when { detourMin <= 5 -> 1000.0; detourMin >= 15 -> 2500.0; else -> 1600.0 }
        val slowest = minKw()
        // chargers known to be slower are left out. Ones of unknown power stay, as a last resort
        fun wanted(c: Nearby) = (slowest <= 0 || c.kw == null || c.kw >= slowest) && n.chargerProviderOk(c)
        fun onRoute(c: Nearby, maxOff: Double): Nearby? = RouteExtras.project(r, c.place.pos, maxOff)?.let { (at, off) -> c.copy(dist = at, detourMin = n.detour(off), ahead = true) }
        // what the charging networks say themselves, fetched meanwhile (LiveChargers.kt)
        val part = RouteExtras.line(r, from, r.len, 800.0, 140)
        val warm = n.warmLiveChargers(3.0) { part }
        // TomTom's list and the registers at the same time (each takes a second or more)
        val tomtom = async(Dispatchers.IO) {
            if (!n.hasKey) emptyList() else try {
                TomTomRest.poiAlong(n.apiKey, "charging", RouteExtras.line(r, from, r.len, 800.0, 140), detourMin * 60)
                    .mapNotNull { (c, secs) -> onRoute(c, 3000.0)?.let { if (secs >= 0) it.copy(detourMin = Math.round(secs / 60.0).toInt()) else it } }
            } catch (e: Exception) { softFail(e); emptyList() }
        }
        val registers = async(Dispatchers.IO) { ChargerInfo.along(prefs, RouteExtras.line(r, from, r.len, 1000.0, 600)) }
        val reg = registers.await()
        withContext(Dispatchers.IO) {
            // the registers give the power and network where TomTom has none (before the slow ones are left out), and the chargers it left out
            val known = ChargerInfo.enrich(tomtom.await(), reg)
            val out = ArrayList(known.filter { wanted(it) })
            val added = reg.filter { wanted(it) && !ChargerInfo.near(it.place.pos, known) }.mapNotNull { onRoute(it, reachM) }
            out += added
            // TomTom gives at most 20: OpenStreetMap's too when few of known power are left
            if (out.count { it.kw != null } < 10) try {
                ChargerInfo.enrich(n.osmAlong("charging", RouteExtras.line(r, from, r.len, 1500.0, 45), 900), reg)
                    .filter { wanted(it) && !ChargerInfo.near(it.place.pos, known + added) }.mapNotNullTo(out) { onRoute(it, reachM * 0.75) }
            } catch (e: Exception) { softFail(e) }
            // (then the networks' own sites that nobody above knew)
            n.withLiveSites(out, warm, false, { part.size > 1 && NearFiles.off(part, it) <= reachM }) { s -> if (wanted(s) && !ChargerInfo.near(s.place.pos, out)) onRoute(s, reachM) else null } ?: out
        }
    }

    companion object {
        /** Settings › Your electric car, unless changed: km left at the destination and at each charger, slowest charger (kW), minutes a preferred network may cost. */
        const val DEST_KM = 50
        const val CHARGER_KM = 30
        const val MIN_KW = 50
        const val PREF_MIN = 10
        const val PREHEAT_MIN = 30
        /** The minutes another charger may cost when the planned one is full, and how many others are offered. */
        private const val MORE_FOR_FREE = 15.0
        private const val MOST_OTHERS = 4
        /** The minutes driving slower may cost to be suggested. */
        private const val SLOWER_MIN = 8.0

        /** Time for the reminder: within [before] minutes of a fast charger (or one of unknown power), but not when it is too late to help. */
        internal fun preheatNow(secs: Double, before: Int, kw: Int?): Boolean = secs <= before * 60.0 && secs > 5 * 60.0 && (kw == null || kw >= 50)
    }
}
