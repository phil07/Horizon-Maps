package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * Several cars: each keeps its own fuel, vehicle size and electric car settings, its battery widget, and what was learned from its
 * trips. When a car connects over Bluetooth ([CarBluetooth]) or is picked in Settings, its settings are put back, after those of the
 * car before are kept with it. All on the main thread.
 */
object VehicleProfiles {
    /** [bt]: the addresses of its Bluetooth devices. [full]: [data] holds every setting of [KEYS] that was set (not so for a car of the app from before). [screen]: those of [SCREEN] too. [look]: and those of [LOOK]. */
    data class Car(val id: String, val name: String, val bt: List<String>, val data: Map<String, String>, val full: Boolean = true, val screen: Boolean = full, val look: Boolean = screen)

    /** What was used and learned driving a car, which says nothing about another one. */
    private val LEARNED = listOf(PreferenceKeys.EV_LEARNED, PreferenceKeys.EV_STATE, PreferenceKeys.EV_BASE_GOM, PreferenceKeys.EV_ACCEL, PreferenceKeys.EV_STYLE, PreferenceKeys.EV_FREE_KMH,
        PreferenceKeys.EV_DRIVES)

    /** How Android Auto looks on a car's own screen: each radio has another size and shape (Andreas, issue 4). */
    private val SCREEN = listOf(PreferenceKeys.CARSCALE, PreferenceKeys.CAR_CARD_SIZE, PreferenceKeys.CAR_TRIP_SIZE, PreferenceKeys.CAR_ROUTE_SIZE, PreferenceKeys.CAR_TURN_ARROW, PreferenceKeys.CAR_TURN_WIDTH, PreferenceKeys.CAR_TURN_HEIGHT,
        PreferenceKeys.CAR_TURN_AT_SCALE, PreferenceKeys.CAR_TEXT_SIZE, PreferenceKeys.CAR_SPEED_SIZE, PreferenceKeys.CAR_LIMIT_SIZE, PreferenceKeys.CAR_BUTTON_SIZE,
        PreferenceKeys.CAR_ARROW_SIZE, PreferenceKeys.CAR_PLACE_SIZE, PreferenceKeys.CAR_BAR_HEIGHT, PreferenceKeys.CAR_ROAD_NAME_SIZE, PreferenceKeys.CAR_TRIP_BTN_SIZE, PreferenceKeys.CAR_TRIP_POS, PreferenceKeys.CAR_CARDS_SIDE,
        PreferenceKeys.CAR_SPLIT_TRIP, PreferenceKeys.SPEED_POS_CAR, PreferenceKeys.CAR_SPEED_SIDE, PreferenceKeys.CAR_SPEED_STYLE, PreferenceKeys.CARTHEME, PreferenceKeys.TILT_CAR,
        PreferenceKeys.CAR_MAPUI, PreferenceKeys.CAR_REPORT_KEEP, PreferenceKeys.CAR_ROUND, PreferenceKeys.CAR_GPS, PreferenceKeys.CLUSTER_MAP, PreferenceKeys.CLUSTER_ZOOM, PreferenceKeys.CLUSTER_TEXT, PreferenceKeys.CLUSTER_CARD_POS,
        // (the screen "Is the text the right size?" was answered for: with one answer for all, two cars taking turns were asked every time)
        PreferenceKeys.CAR_DPI_ANSWERED)

    /** Its arrow, car picture or 3D model on the map (original #909, #901). */
    private val LOOK = listOf(PreferenceKeys.LOCATOR, PreferenceKeys.MODEL_SHAPE, PreferenceKeys.CAR_MODEL, PreferenceKeys.CAR_COLOUR, PreferenceKeys.ARROW_COLOUR,
        PreferenceKeys.OWN_MODEL, PreferenceKeys.OWN_MODEL_SIZE, PreferenceKeys.MODEL_TURN)

    /** The settings that describe a car. */
    private val KEYS = LEARNED + EvWidget.CAR_KEYS + SCREEN + LOOK + listOf(
        PreferenceKeys.FUEL_TYPE, PreferenceKeys.FUELMPG, PreferenceKeys.VEHICLE, PreferenceKeys.LORRY_HEIGHT, PreferenceKeys.LORRY_WIDTH, PreferenceKeys.LORRY_LENGTH,
        PreferenceKeys.LORRY_WEIGHT, PreferenceKeys.LORRY_AXLE, PreferenceKeys.LORRY_HAZMAT, PreferenceKeys.LORRY_ADR, PreferenceKeys.CAMPER_HEIGHT, PreferenceKeys.CAMPER_WIDTH,
        PreferenceKeys.CAMPER_LENGTH, PreferenceKeys.CAMPER_WEIGHT, PreferenceKeys.CAMPER_AXLE, PreferenceKeys.TRAILER_HEIGHT, PreferenceKeys.TRAILER_WIDTH,
        PreferenceKeys.TRAILER_LENGTH, PreferenceKeys.TRAILER_WEIGHT, PreferenceKeys.TRAILER_AXLE, PreferenceKeys.TRAILER_KMH, PreferenceKeys.TOP_SPEED, PreferenceKeys.TOP_SPEED_UNIT,
        PreferenceKeys.EV_BATTERY_KWH, PreferenceKeys.EVMPK, PreferenceKeys.EV_CHARGE_PCT, PreferenceKeys.EV_CAR, PreferenceKeys.EV_CAR_KWH, PreferenceKeys.EV_CAR_KW,
        PreferenceKeys.EV_CAR_CURVE, PreferenceKeys.EV_LEARN, PreferenceKeys.GREEN_STICKER, PreferenceKeys.CURVY)

    /** The parts of the app that hold a car's values in memory. */
    interface Listener { fun beforeSwitch() {}; fun afterSwitch() }
    val listeners = java.util.concurrent.CopyOnWriteArrayList<Listener>()

    // ---- stored as one text ----

    internal fun read(text: String): List<Car> = try {
        val a = JSONArray(text)
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val bt = o.optJSONArray("bt") ?: JSONArray(); val d = o.optJSONObject("data") ?: JSONObject()
            // (none: a car of the app from before as it was; 5: every setting of today; 4: all but its arrow; 2: nor how Android Auto looks; 1 or 3: one from before, brought up to date)
            val v = o.optInt("v"); val full = v == 2 || v >= 4
            val data = d.keys().asSequence().associateWith { d.getString(it) }
            // (a car of the app from before has the names and units of then)
            Car(o.getString("id"), o.getString("name"), (0 until bt.length()).map { bt.getString(it) },
                (if (v >= 1) data else SettingsMigration.run(data + ("arrowmerged" to ""))).filterKeys { it in KEYS }, full, v >= 4, v == 5)
        }
    } catch (e: Exception) { emptyList() }

    internal fun write(cars: List<Car>): String = JSONArray().apply {
        for (c in cars) put(JSONObject().put("id", c.id).put("name", c.name).put("bt", JSONArray(c.bt)).put("data", JSONObject(c.data)).put("v", if (!c.full) 3 else if (c.look) 5 else if (c.screen) 4 else 2))
    }.toString()

    fun cars(p: Prefs): List<Car> = read(p.s(PreferenceKeys.VEH_PROFILES, "[]"))
    private fun save(p: Prefs, cars: List<Car>) = p.put(PreferenceKeys.VEH_PROFILES, write(cars))
    fun activeId(p: Prefs): String = p.s(PreferenceKeys.VEH_ACTIVE, "")

    /** The car in use by its name, with more than one of them. */
    fun activeName(p: Prefs): String? = cars(p).takeIf { it.size > 1 }?.firstOrNull { it.id == activeId(p) }?.name

    // ---- switching ----

    internal fun snapshot(now: (String) -> String): Map<String, String> = KEYS.associateWith(now).filterValues { it.isNotEmpty() }

    /** The settings to change (empty: back to the default) for [target] to take over from the settings [now]; [others]: the cars it isn't. */
    internal fun changes(target: Car, others: List<Car>, now: (String) -> String): Map<String, String> {
        // a widget no other car has kept isn't dropped: it would have to be set up again
        val keepWidget = widgetOf(target.data) == null && widgetOf(EvWidget.CAR_KEYS.associateWith(now))?.let { w -> others.none { widgetOf(it.data) == w } } == true
        return KEYS.filter { it in target.data || (target.full && !(keepWidget && it in EvWidget.CAR_KEYS) && (target.screen || it !in SCREEN) && (target.look || it !in LOOK)) }
            .associateWith { target.data[it].orEmpty() }.filter { (k, v) -> now(k) != v }
    }

    private fun widgetOf(data: Map<String, String>): Int? = data[EvWidget.CAR_KEYS[0]]?.toIntOrNull()?.takeIf { it >= 0 }

    /** The battery widgets this device has: the one in use and those kept with the cars. */
    internal fun widgets(p: Prefs): Set<Int> = (cars(p).mapNotNull { widgetOf(it.data) } + EvWidget.widgetId(p)).filter { it >= 0 }.toSet()

    /** A backup was put back: everything held in memory is read from the settings again. Main thread. */
    internal fun restored(p: Prefs) {
        Vehicle.load(p)
        EvWidget.carSwitched(p)
        for (l in listeners) try { l.afterSwitch() } catch (e: Exception) { softFail(e) }
    }

    /** The 3D model files the cars want, by their version ([OwnModel.stamp]). */
    internal fun models(p: Prefs): Set<String> = cars(p).mapNotNull { it.data[PreferenceKeys.OWN_MODEL]?.substringBefore('|')?.takeIf { s -> s.isNotBlank() } }.toSet()

    /** Whether a car other than the active one reads the battery widget [id] (it must not be thrown away then). */
    fun widgetUsedElsewhere(p: Prefs, id: Int): Boolean = cars(p).any { it.id != activeId(p) && widgetOf(it.data) == id }

    /** The cars, with the settings as they are now kept with the active one. */
    private fun kept(p: Prefs): List<Car> = cars(p).map { if (it.id == activeId(p)) it.copy(data = snapshot { k -> p.s(k, "") }, full = true, screen = true, look = true) else it }

    private fun activate(p: Prefs, cars: List<Car>, target: Car) {
        changes(target, cars.filter { it.id != target.id }) { p.s(it, "") }.forEach { (k, v) -> if (v.isEmpty()) p.clear(k) else p.put(k, v) }
        p.put(PreferenceKeys.VEH_ACTIVE, target.id)
        save(p, cars)
        EvWidget.carSwitched(p)
        for (l in listeners) try { l.afterSwitch() } catch (e: Exception) { softFail(e) }
    }

    /** Before the settings are read: what's only in memory is saved, and the maker's account stays with the car it was set up for. */
    private fun before(p: Prefs) {
        for (l in listeners) try { l.beforeSwitch() } catch (e: Exception) { softFail(e) }
        if (p.s(PreferenceKeys.CLOUD_CAR, "").isBlank() && CarCloud.signedIn(p)) p.put(PreferenceKeys.CLOUD_CAR, activeId(p))
    }

    /** Makes car [id] the active one. */
    fun switchTo(p: Prefs, id: String) {
        if (activeId(p) == id || cars(p).none { it.id == id }) return
        before(p)
        val cars = kept(p)
        activate(p, cars, cars.first { it.id == id })
    }

    /** A new car, with [bt] as its Bluetooth device (if any), which becomes the active one: the first has the settings as they are now, a further one starts without the widget and what was learned. */
    fun create(p: Prefs, name: String, bt: String?) {
        val first = cars(p).isEmpty()
        before(p)
        val cars = kept(p).map { c -> c.copy(bt = c.bt - listOfNotNull(bt).toSet()) }
        val now = snapshot { p.s(it, "") }
        val car = Car("car" + System.currentTimeMillis(), name.trim().take(40).ifBlank { Lang.t("Fahrzeug ${cars.size + 1}", "Car ${cars.size + 1}") }, listOfNotNull(bt),
            if (first) now else now - (LEARNED + EvWidget.CAR_KEYS).toSet())
        if (first && CarCloud.signedIn(p)) p.put(PreferenceKeys.CLOUD_CAR, car.id)
        activate(p, cars + car, car)
    }

    fun rename(p: Prefs, id: String, name: String) {
        val n = name.trim().take(40).ifEmpty { return }
        save(p, cars(p).map { if (it.id == id) it.copy(name = n) else it })
    }

    /** Puts the Bluetooth device [addr] to car [id], taking it away from any other. */
    private fun assign(p: Prefs, id: String, addr: String) = save(p, cars(p).map { c -> c.copy(bt = c.bt - addr + (if (c.id == id) listOf(addr) else emptyList())) })

    /** Forgets a car that isn't the active one, or the last one (the settings stay as they are then). */
    fun delete(ctx: android.content.Context, p: Prefs, id: String) {
        val cars = cars(p)
        val gone = cars.firstOrNull { it.id == id } ?: return
        if (id == activeId(p) && cars.size > 1) return
        val widget = widgetOf(gone.data)
        if (widget != null && widget != EvWidget.widgetId(p) && cars.none { it.id != id && widgetOf(it.data) == widget }) EvWidget.cancelBind(ctx, widget)
        save(p, cars.filter { it.id != id })
        if (id == activeId(p)) p.put(PreferenceKeys.VEH_ACTIVE, "")
        // (the maker's account goes with its car; with the last one gone it's for the only car there is)
        if (id == p.s(PreferenceKeys.CLOUD_CAR, "")) { if (cars.size > 1) CarCloud.signOut(p) else p.put(PreferenceKeys.CLOUD_CAR, "") }
    }

    /** Whether the maker's account belongs to the car in use. */
    fun cloudIsHere(p: Prefs): Boolean = p.s(PreferenceKeys.CLOUD_CAR, "").let { c -> c.isBlank() || c == activeId(p) || cars(p).none { it.id == c } }
    fun cloudCarName(p: Prefs): String = cars(p).firstOrNull { it.id == p.s(PreferenceKeys.CLOUD_CAR, "") }?.name.orEmpty()

    // ---- Bluetooth ----

    fun knows(p: Prefs, addr: String): Boolean = cars(p).any { addr in it.bt }

    /** A Bluetooth device connected: its car becomes the active one; a car's device that isn't known yet is asked about. */
    fun onConnected(p: Prefs, addr: String, name: String, carClass: Boolean) {
        val car = cars(p).firstOrNull { addr in it.bt }
        if (car != null) { p.put(PreferenceKeys.VEH_PENDING, ""); switchTo(p, car.id) }
        else if (carClass && addr !in ignored(p)) p.put(PreferenceKeys.VEH_PENDING, "$addr|$name")
    }

    private fun ignored(p: Prefs) = p.s(PreferenceKeys.VEH_IGNORED, "").split(',').filter { it.isNotBlank() }

    /** The device waiting for an answer: its address and name. */
    fun pending(p: Prefs): Pair<String, String>? = p.s(PreferenceKeys.VEH_PENDING, "").split('|', limit = 2).takeIf { it.size == 2 && it[0].isNotBlank() }?.let { it[0] to it[1] }

    /** The answers to "Which car is this?": car [id], a new one (null), not now, or not a car of yours (never asked again). */
    fun answerCar(p: Prefs, id: String?) {
        val (addr, name) = pending(p) ?: return
        p.put(PreferenceKeys.VEH_PENDING, "")
        if (id == null) create(p, name, addr) else { assign(p, id, addr); switchTo(p, id) }
    }
    fun answerLater(p: Prefs) = p.put(PreferenceKeys.VEH_PENDING, "")
    fun answerNever(p: Prefs) {
        val addr = pending(p)?.first ?: return
        p.put(PreferenceKeys.VEH_IGNORED, (listOf(addr) + ignored(p)).take(20).joinToString(","))
        p.put(PreferenceKeys.VEH_PENDING, "")
    }
}
