package com.headunit.launcher

/**
 * One charging stop on an electric trip: the charger, the charge on arrival and the level to charge to (both in %), and the minutes
 * to charge. [preferred]: the charger belongs to one of the networks preferred in Settings.
 */
data class EvStop(val n: Nearby, val arrPct: Int, val toPct: Int, val minutes: Int, val preferred: Boolean = false)

/** Why a charging plan falls short of the destination. */
enum class EvShort { NO_CHARGER, TOO_MANY, OFFLINE }

/** The charging stops a route needs, and why they don't get you there ([short]; null when they do). */
class EvPlan(val stops: List<EvStop>, val short: EvShort? = null) {
    /** Minutes of charging. */
    val minutes: Int get() = stops.sumOf { it.minutes }
    /** What the stops add to the trip, in seconds: charging, plugging in and the way to each charger. */
    val extraSecs: Double get() = stops.sumOf { (it.minutes + PLUG_MIN + maxOf(0, it.n.detourMin)) * 60.0 }

    companion object {
        /** Minutes at each stop besides charging: getting off the road, plugging in and back on. */
        const val PLUG_MIN = 5
    }
}

/**
 * Plans the charging stops of one route, from the battery use along it ([use], see [EvModel.curve]). Everything is in kWh and in
 * metres along the route; it needs neither the network nor the app, so it can be tested by itself.
 */
class EvPlanner(
    private val use: DoubleArray, private val len: Double,
    /** Where the car is on the route, and what is in the battery there. */
    private val from: Double, private val nowKwh: Double,
    private val fullKwh: Double,
    /** What must be left at the destination, and on arrival at each charger. */
    private val destKwh: Double, private val chargerKwh: Double,
    /** Minutes to charge from one level (%) to another at a charger of so many kW (null: not known), with a battery warmed by a longer drive or not. */
    private val chargeMinutes: (fromPct: Double, toPct: Double, kw: Int?, warm: Boolean) -> Int,
) {
    /** True when the battery gets you there without charging, with [spareKwh] on top of the wanted reserve. */
    fun reaches(spareKwh: Double = 0.0): Boolean = nowKwh - EvModel.between(use, len, from, len) >= destKwh + spareKwh

    private fun pct(kwh: Double) = kwh / fullKwh * 100.0
    private fun rounded(kwh: Double) = Math.round(pct(kwh)).toInt().coerceIn(0, 100)

    /** The stop at [c], reached with [arr] kWh, [last] being the stop (or start) before it, and the kWh it's left with: only what the destination needs. */
    private fun stopAt(c: Nearby, arr: Double, last: Double, preferred: Boolean): Pair<EvStop, Double> {
        val target = minOf(fullKwh, maxOf(arr, EvModel.between(use, len, c.dist, len) + destKwh))
        // a cold battery charges slower; one warmed by a long drive (100 km since the start or the last stop) less so
        val mins = chargeMinutes(pct(arr), pct(target), c.kw, c.dist - last >= 100_000.0).coerceAtLeast(0)
        return EvStop(c, rounded(arr), rounded(target), mins, preferred) to target
    }

    /** The furthest charger in reach each time ([pick] chooses among those in reach), until the destination is in reach. */
    private fun greedy(chargers: List<Nearby>, preferred: (Nearby) -> Boolean, pick: (List<Nearby>) -> Nearby?): EvPlan {
        val stops = ArrayList<EvStop>()
        var at = from; var kwh = nowKwh
        while (kwh - EvModel.between(use, len, at, len) < destKwh) {
            if (stops.size >= MAX_STOPS) return EvPlan(stops, EvShort.TOO_MANY)
            val reach = EvModel.reach(use, len, at, maxOf(0.0, kwh - chargerKwh))
            val c = pick(chargers.filter { it.dist > at + 500.0 && it.dist <= reach }) ?: return EvPlan(stops, EvShort.NO_CHARGER)
            val (stop, left) = stopAt(c, kwh - EvModel.between(use, len, at, c.dist), at, preferred(c))
            stops += stop; at = c.dist; kwh = left
        }
        return EvPlan(stops)
    }

    /**
     * The charging stops needed: as few as possible, each at the furthest charger in reach. A plan with [preferred] networks is used
     * instead when it needs no extra stop and costs at most [extraMin] minutes more.
     */
    fun plan(chargers: List<Nearby>, preferred: (Nearby) -> Boolean = { false }, extraMin: Int = 0): EvPlan {
        // a charger of known power first; one of unknown power only when nothing else is in reach
        fun furthest(l: List<Nearby>) = l.filter { it.kw != null }.ifEmpty { l }.maxByOrNull { it.dist }
        val quick = greedy(chargers, preferred) { furthest(it) }
        if (quick.stops.all { it.preferred } || chargers.none(preferred)) return quick
        val liked = greedy(chargers, preferred) { l -> furthest(l.filter(preferred)) ?: furthest(l) }
        val better = (liked.short == null) == (quick.short == null) && liked.stops.size == quick.stops.size &&
            liked.stops.count { it.preferred } > quick.stops.count { it.preferred } && liked.extraSecs - quick.extraSecs <= extraMin * 60.0
        return if (better) liked else quick
    }

    /**
     * [base] with cheaper chargers ([price] in euros a kWh, null when not known), or [base] itself: as many stops, at most [extraMin] minutes
     * more, and only when every price is known, so it's surely cheaper. At each stop the cheapest within [CHEAP_M] of the furthest is taken.
     */
    fun cheaper(base: EvPlan, chargers: List<Nearby>, preferred: (Nearby) -> Boolean, extraMin: Int, price: (Nearby) -> Double?): EvPlan {
        if (base.stops.isEmpty() || base.short != null) return base
        fun cost(p: EvPlan): Double? { var sum = 0.0; for (s in p.stops) sum += (price(s.n) ?: return null) * (s.toPct - s.arrPct) / 100.0 * fullKwh; return sum }
        val now = cost(base) ?: return base
        val from = if (base.stops.all { it.preferred }) chargers.filter(preferred) else chargers
        val cheap = greedy(from.filter { it.kw != null }, preferred) { l ->
            val far = l.maxOfOrNull { it.dist } ?: return@greedy null
            l.filter { it.dist >= far - CHEAP_M && price(it) != null }.minWithOrNull(compareBy({ price(it) }, { -it.dist })) ?: l.maxByOrNull { it.dist }
        }
        val then = cost(cheap) ?: return base
        return if (cheap.short == null && cheap.stops.size == base.stops.size && then < now - 0.5 && cheap.extraSecs - base.extraSecs <= extraMin * 60.0) cheap else base
    }

    /** The same [stops] (in route order) with the levels and minutes they have now, or null when they no longer get you there. */
    fun follow(stops: List<EvStop>): List<EvStop>? {
        val out = ArrayList<EvStop>()
        var at = from; var kwh = nowKwh
        for (s in stops) {
            val arr = kwh - EvModel.between(use, len, at, s.n.dist)
            // (a stop already on the trip may use up half of its reserve before another one is looked for)
            if (arr < chargerKwh * 0.5) return null
            val (stop, left) = stopAt(s.n, arr, at, s.preferred)
            out += stop; at = s.n.dist; kwh = left
        }
        return out.takeIf { kwh - EvModel.between(use, len, at, len) >= destKwh * 0.5 }
    }

    companion object { const val MAX_STOPS = 6; const val CHEAP_M = 60_000.0 }
}
