package com.headunit.launcher.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.R
import com.headunit.launcher.Vehicle

/**
 * What the app draws on the map (cards, chips) can only be worked by touch: Android Auto lets a rotary knob move between its own buttons and
 * lists alone. Search bar and places on the map switched off says the car is worked by a knob, even when the screen once passed on a tap
 * (some do while parked): then everything opens as one of Android Auto's lists.
 */
internal object CarHands {
    fun touch(tapsSeen: Boolean, cardsOnMap: Boolean) = tapsSeen && cardsOnMap
    fun touch(p: Prefs) = touch(p.b(PreferenceKeys.CAR_TAPS_SEEN, false), !knob(p))
    fun knob(p: Prefs) = !p.b(PreferenceKeys.CAR_MAPUI, true)
}

/** The trip in hand, for a car with a rotary knob: stops on the way, the stops there are, other routes, the whole route and the voice. */
internal class TripMenu(carContext: CarContext, private val holder: CarHolder) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val e = holder.engine
        val list = ItemList.Builder().setNoItemsMessage(L.t("Starting the map…"))
        fun row(title: String, text: String, icon: Int, color: Int, more: Boolean = true, tap: () -> Unit) = list.addItem(Row.Builder().setTitle(title)
            .apply { if (text.isNotBlank()) addText(text) }.setImage(rowIcon(carContext, icon, color)).setBrowsable(more).setOnClickListener { tap() }.build())
        if (e != null && e.driving()) {
            if (e.stopPause.on != null) row(goOnLabel(e), "", R.drawable.ic_car_route, GREEN, more = false) { e.goOn(); screenManager.popToRoot() }
            row(L.t("Add a stop"), kinds(e.hideFuel, e.prefs).joinToString(" · ") { nearbyTitle(it) }, R.drawable.ic_car_pin, BLUE) { screenManager.push(TripStopKinds(carContext, holder)) }
            if (e.via.isNotEmpty()) row(L.t("Stops"), e.via.joinToString(" › ") { it.name }, R.drawable.ic_car_star, GOLD) { screenManager.push(TripStops(carContext, holder)) }
            row(L.t("Other routes"), L.t("Show other ways to go on the map"), R.drawable.ic_car_altroute, GREEN) { screenManager.push(AltRoutesScreen(carContext, holder)) }
            row(L.t("Route overview"), L.t("See the whole route"), R.drawable.ic_car_overview, GREY, more = false) { e.overview(); screenManager.popToRoot() }
            val sm = e.soundMode
            row(L.t("Voice guidance"), L.t(listOf("All directions and alerts", "Alerts only (cameras, limits, hazards)", "Off", "Chimes for turns")[sm.coerceIn(0, 3)]),
                when (sm) { 0, 3 -> R.drawable.ic_car_sound_on; 1 -> R.drawable.ic_car_sound_alerts; else -> R.drawable.ic_car_sound_off }, GREY, more = false) { e.cycleSound(); invalidate() }
        }
        return CarPanel.beside(this, holder, ListTemplate.Builder().setTitle(L.t("Your trip")).setHeaderAction(Action.BACK).setSingleList(list.build()).build())
    }

    companion object {
        /** The words of the button that ends a rest at a stop. */
        fun goOnLabel(e: com.headunit.launcher.NavEngine) = if (e.via.isEmpty()) Lang.t("Weiter zum Ziel", "Continue to the destination") else Lang.t("Weiter zum nächsten Stopp", "Continue to the next stop")

        const val BLUE = 0xFF4C8DFF.toInt(); const val GOLD = 0xFFF2C230.toInt(); const val GREEN = 0xFF1FA588.toInt(); const val GREY = 0xFF9CA4BF.toInt()

        /** The kinds of stop offered: no petrol for an electric car, pitches for a motorhome or caravan, lorry parks for a lorry. */
        fun kinds(noFuel: Boolean, lorry: Boolean, camps: Boolean): List<String> =
            listOfNotNull("fuel".takeIf { !noFuel }, "services", "charging", "food", if (lorry) "lorrypark" else if (camps) "camp" else "parking")

        fun kinds(noFuel: Boolean, p: Prefs) = kinds(noFuel, p.s(PreferenceKeys.VEHICLE, "car") == "lorry", Vehicle.camps(p))
    }
}

/** What to stop for: picking a kind lists the places along the route, and the place picked there becomes a stop. Search is the last row. */
internal class TripStopKinds(carContext: CarContext, private val holder: CarHolder) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val e = holder.engine
        val list = ItemList.Builder().setNoItemsMessage(L.t("Starting the map…"))
        if (e != null) {
            for (k in TripMenu.kinds(e.hideFuel, e.prefs).take(rowLimit(carContext) - 1)) list.addItem(Row.Builder().setTitle(nearbyTitle(k))
                .setImage(rowIcon(carContext, nearbyIcon(k), nearbyTint(k))).setBrowsable(true)
                .setOnClickListener { e.nearbySort = "detour"; screenManager.push(NearbyScreen(carContext, holder, k)) }.build())
            list.addItem(Row.Builder().setTitle(L.t("Search")).addText(L.t("Search for a place on the way")).setImage(rowIcon(carContext, R.drawable.ic_car_search, TripMenu.GREY))
                .setBrowsable(true).setOnClickListener { screenManager.push(SearchScreen(carContext, holder, mode = "stop")) }.build())
        }
        return CarPanel.beside(this, holder, ListTemplate.Builder().setTitle(L.t("Add a stop")).setHeaderAction(Action.BACK).setSingleList(list.build()).build())
    }
}

/** The stops of the trip, in order; [at]: the one picked, to take off (asked for on its own page, so a turn of the knob too far does no harm). */
internal class TripStops(carContext: CarContext, private val holder: CarHolder, private val at: Place? = null) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val e = holder.engine
        val list = ItemList.Builder().setNoItemsMessage(L.t("No stops yet. Add one and the route goes through it on the way."))
        // (a stop reached meanwhile is gone from the list, and so are its buttons)
        if (e != null && at != null && e.via.any { it === at }) {
            list.addItem(Row.Builder().setTitle(L.t("Remove")).setImage(rowIcon(carContext, R.drawable.ic_car_close, 0xFFEA4335.toInt()))
                .setOnClickListener { e.setStops(e.via.filter { it !== at }); screenManager.popToRoot() }.build())
            if (e.charge.planned.any { it.n.place.pos == at.pos }) list.addItem(Row.Builder().setTitle(Lang.t("Andere Ladesäule", "Another charger"))
                .setImage(rowIcon(carContext, R.drawable.ic_car_charging, 0xFF34A853.toInt())).setBrowsable(true).setOnClickListener { screenManager.push(ChargeStopsScreen(carContext, holder, at)) }.build())
        } else if (e != null && at == null) for (p in e.via.take(rowLimit(carContext))) {
            val eta = e.stopEtas.firstOrNull { it.place === p }
            val line = if (eta != null) eta.arrive + " · " + Geo.fmtDist(eta.dist, e.imperial) else p.sub
            list.addItem(Row.Builder().setTitle(p.name).apply { if (line.isNotBlank()) addText(line) }.setImage(rowIcon(carContext, R.drawable.ic_car_pin, TripMenu.BLUE))
                .setBrowsable(true).setOnClickListener { screenManager.push(TripStops(carContext, holder, p)) }.build())
        }
        return CarPanel.beside(this, holder, ListTemplate.Builder().setTitle(at?.name ?: L.t("Stops")).setHeaderAction(Action.BACK).setSingleList(list.build()).build())
    }
}

/** How many rows this car's lists may have. */
private fun rowLimit(ctx: CarContext): Int =
    (try { ctx.getCarService(ConstraintManager::class.java).getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST) } catch (x: Exception) { 6 }).coerceIn(2, 12)
