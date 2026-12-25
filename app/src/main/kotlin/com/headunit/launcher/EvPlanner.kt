package com.headunit.launcher

/**
 * One charging stop on an electric trip: the charger, the charge on arrival and the level to charge to (both in %), and the minutes
 * to charge. [preferred]: the charger belongs to one of the networks preferred in Settings. [fixed]: you chose this charger yourself, so it
 * isn't changed for another one; [own]: it was one of your own stops on the trip already.
 */
data class EvStop(val n: Nearby, val arrPct: Int, val toPct: Int, val minutes: Int, val preferred: Boolean = false, val fixed: Boolean = false, val own: Boolean = false)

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
        val mins = chargeMinutes(pct(arr), pct(target), c.kw, c.dist - last >= WARM_M).coerceAtLeast(0)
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

    // ---- the quickest plan ----

    /** The stop at [c] charged from [arr] to [to] kWh. */
    private fun charged(c: Nearby, arr: Double, to: Double, last: Double, like: EvStop?, preferred: Boolean) = EvStop(c, rounded(arr), rounded(to),
        chargeMinutes(pct(arr), pct(to), c.kw, c.dist - last >= WARM_M).coerceAtLeast(0), preferred, like?.fixed ?: false, like?.own ?: false)

    /**
     * The stops that take the least time, charging, plugging in and detours together: a battery charges fast while it is low, so several short
     * stops often beat a long one. Each charger is tried with every level it can be reached with ([STEP] % apart), and left with just enough for
     * the next stop or more. [extra]: minutes a charger counts more than it takes; [euros]: its price per kWh, counted as [MIN_PER_EURO]
     * minutes each; [stopMin]: what a stop counts for besides its time; [must]: chargers that aren't passed by. Null when it can't be done.
     */
    private fun best(chargers: List<Nearby>, extra: (Nearby) -> Double, euros: ((Nearby) -> Double)?, stopMin: Double, must: (Nearby) -> Boolean, preferred: (Nearby) -> Boolean): List<EvStop>? {
        val cs = chargers.filter { it.dist > from + 500.0 && it.dist < len }.sortedBy { it.dist }
        val n = cs.size; if (n == 0) return null
        fun cum(m: Double) = EvModel.between(use, len, 0.0, m)
        val at = DoubleArray(n) { cum(cs[it].dist) }; val start = cum(from); val end = cum(len)
        val levels = Math.round(100 / STEP).toInt(); val unit = fullKwh * STEP / 100.0
        // minutes from empty to each whole %, for each power and a warm or a cold battery
        val tables = HashMap<Pair<Int?, Boolean>, DoubleArray>()
        fun minutes(kw: Int?, warm: Boolean, a: Double, b: Double): Double {
            val t = tables.getOrPut(kw to warm) { var sum = 0.0; DoubleArray(101) { p -> if (p > 0 && p % 5 == 0) sum = chargeMinutes(0.0, p.toDouble(), kw, warm).toDouble(); sum }.also { d ->
                for (p in 0..100) if (p % 5 != 0) { val lo = p / 5 * 5; d[p] = d[lo] + (d[lo + 5] - d[lo]) * (p - lo) / 5.0 } } }
            fun v(x: Double): Double { val p = pct(x).coerceIn(0.0, 100.0); val i = p.toInt().coerceAtMost(99); return t[i] + (t[i + 1] - t[i]) * (p - i) }
            return v(b) - v(a)
        }
        val cost = Array(n) { DoubleArray(levels + 1) { Double.MAX_VALUE } }
        val prev = Array(n) { IntArray(levels + 1) { -2 } }; val left = Array(n) { DoubleArray(levels + 1) }; val prevLevel = Array(n) { IntArray(levels + 1) }
        val firstMust = IntArray(n + 1) { n }.also { f -> for (i in n - 1 downTo 0) f[i] = if (must(cs[i])) i else f[i + 1] }
        fun put(j: Int, kwh: Double, c: Double, i: Int, level: Int, to: Double) {
            val l = Math.floor(kwh / unit + 1e-6).toInt().coerceIn(0, levels)
            if (c < cost[j][l]) { cost[j][l] = c; prev[j][l] = i; prevLevel[j][l] = level; left[j][l] = to }
        }
        for (j in 0..minOf(firstMust[0], n - 1)) { val arr = nowKwh - (at[j] - start); if (arr < chargerKwh) break; put(j, arr, 0.0, -1, 0, nowKwh) }
        var bestCost = Double.MAX_VALUE; var bi = -1; var bl = 0; var bt = 0.0
        for (i in 0 until n) for (l in levels downTo 0) {
            val c0 = cost[i][l]; if (c0 >= bestCost) continue
            val a = l * unit; val c = cs[i]; val p = prev[i][l]
            val warm = c.dist - (if (p < 0) from else cs[p].dist) >= WARM_M
            val base = c0 + EvPlan.PLUG_MIN + maxOf(0, c.detourMin) + stopMin + extra(c); val price = (euros?.invoke(c) ?: 0.0) * MIN_PER_EURO
            fun with(t: Double) = base + minutes(c.kw, warm, a, t) + (t - a) * price
            val stop = firstMust[i + 1]
            if (stop == n) { val t = maxOf(a, end - at[i] + destKwh); if (t <= fullKwh + 1e-9) with(t).let { if (it < bestCost) { bestCost = it; bi = i; bl = l; bt = t } } }
            for (j in i + 1..minOf(stop, n - 1)) {
                val need = at[j] - at[i]; val least = maxOf(a, need + chargerKwh)
                if (need + chargerKwh > fullKwh) break
                put(j, least - need, with(least), i, l, least)
                for (g in 40..100 step 10) { val t = fullKwh * g / 100.0; if (t > least) put(j, t - need, with(t), i, l, t) }
            }
        }
        if (bi < 0) return null
        val order = ArrayList<Pair<Int, Double>>(); var i = bi; var l = bl; var t = bt
        while (i >= 0) { order += i to t; val pi = prev[i][l]; val pl = prevLevel[i][l]; val to = left[i][l]; i = pi; l = pl; t = to }
        val out = ArrayList<EvStop>(); var pos = from; var kwh = nowKwh
        for ((k, to) in order.asReversed()) {
            val arr = kwh - EvModel.between(use, len, pos, cs[k].dist); val target = maxOf(arr, to)
            out += charged(cs[k], arr, target, pos, null, preferred(cs[k])); pos = cs[k].dist; kwh = target
        }
        return out
    }

    /** The chargers worth trying along a long route: the strongest, biggest and nearest to the road of each part of it, and those that [keep] says. */
    private fun thin(chargers: List<Nearby>, preferred: (Nearby) -> Boolean, keep: (Nearby) -> Boolean): List<Nearby> {
        val part = maxOf(8_000.0, (len - from) / 25)
        fun score(c: Nearby) = minOf(c.kw ?: 0, 300) / 20.0 - maxOf(0, c.detourMin) - small(c)
        return chargers.filter { it.dist > from }.groupBy { ((it.dist - from) / part).toInt() }.values.flatMap { l ->
            val s = l.sortedByDescending { score(it) }
            s.take(4) + s.filter(preferred).take(2) + l.filter(keep)
        }.distinct()
    }

    /** Minutes a small site counts more: with one or two charge points you're more likely to wait. */
    private fun small(c: Nearby): Double = when (c.points) { null -> 2.0; 1, 2 -> 4.0; in 3..5 -> 2.0; else -> 0.0 }

    /**
     * The quickest plan (with [fewest]: the one with the fewest stops), through the chargers you chose ([must]). [preferred] networks may cost
     * [extraMin] minutes more in all; with [price] the cheaper chargers may too, where every price is known. Falls back on [plan].
     */
    fun quickest(chargers: List<Nearby>, preferred: (Nearby) -> Boolean = { false }, extraMin: Int = 0, must: (Nearby) -> Boolean = { false }, fewest: Boolean = false, price: ((Nearby) -> Double?)? = null): EvPlan {
        if (reaches()) return EvPlan(emptyList())
        val known = chargers.filter { it.kw != null || must(it) }
        val l = thin(known, preferred, must)
        val stopMin = if (fewest) 60.0 else 2.0
        val fast = best(l, ::small, null, stopMin, must, preferred)?.let { EvPlan(it) } ?: return if (chargers.any(must)) quickest(chargers, preferred, extraMin, { false }, fewest, price) else plan(chargers, preferred, extraMin)
        var out = fast
        if (extraMin > 0 && chargers.any(preferred) && !fast.stops.all { it.preferred }) best(l, { small(it) + if (preferred(it)) 0.0 else extraMin.toDouble() }, null, stopMin, must, preferred)?.let { EvPlan(it) }?.let { p ->
            fun others(x: EvPlan) = x.stops.count { !it.preferred }
            if (others(p) < others(fast) && p.extraSecs - fast.extraSecs <= extraMin * 60.0) out = p
        }
        if (price != null) {
            fun cost(p: EvPlan): Double? { var sum = 0.0; for (s in p.stops) sum += (price(s.n) ?: return null) * (s.toPct - s.arrPct) / 100.0 * fullKwh; return sum }
            val from = thin(known.filter { price(it) != null && (must(it) || !out.stops.all { s -> s.preferred } || preferred(it)) }, preferred, must)
            val now = cost(out); val cheap = if (now == null) null else best(from, ::small, { price(it) ?: 0.0 }, stopMin, must, preferred)?.let { EvPlan(it) }
            if (cheap != null && now != null && (cost(cheap) ?: Double.MAX_VALUE) < now - 0.5 && cheap.extraSecs - out.extraSecs <= extraMin * 60.0) out = cheap
        }
        return out
    }

    /**
     * The same [stops] (in route order) with the levels and minutes they have now, or null when they no longer get you there. Each is charged
     * to the level planned there, or further when the next one needs it; the last to just what the destination needs.
     */
    fun follow(stops: List<EvStop>): List<EvStop>? {
        val out = ArrayList<EvStop>()
        var at = from; var kwh = nowKwh
        for ((i, s) in stops.withIndex()) {
            val arr = kwh - EvModel.between(use, len, at, s.n.dist)
            // (a stop already on the trip may use up half of its reserve before another one is looked for)
            if (arr < chargerKwh * 0.5) return null
            val next = stops.getOrNull(i + 1)
            val target = minOf(fullKwh, maxOf(arr, if (next == null) EvModel.between(use, len, s.n.dist, len) + destKwh
                else maxOf(s.toPct / 100.0 * fullKwh, EvModel.between(use, len, s.n.dist, next.n.dist) + chargerKwh)))
            out += charged(s.n, arr, target, at, s, s.preferred); at = s.n.dist; kwh = target
        }
        return out.takeIf { kwh - EvModel.between(use, len, at, len) >= destKwh * 0.5 }
    }

    companion object {
        const val MAX_STOPS = 6; const val CHEAP_M = 60_000.0
        /** After this far since the start or the last stop the battery is warm enough to charge faster. */
        private const val WARM_M = 100_000.0
        private const val STEP = 0.5
        /** What a euro counts for when cheaper chargers are wanted. */
        private const val MIN_PER_EURO = 3.0
    }
}
