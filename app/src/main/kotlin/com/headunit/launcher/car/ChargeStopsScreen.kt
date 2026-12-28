package com.headunit.launcher.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.headunit.launcher.EvStop
import com.headunit.launcher.EvTrip
import com.headunit.launcher.Lang
import com.headunit.launcher.Place
import kotlinx.coroutines.launch

/** The charging stops of the trip, and for one of them ([at], or the one tapped) other chargers that could take its place. */
internal class ChargeStopsScreen(carContext: CarContext, private val holder: CarHolder, private val at: Place? = null) : Screen(carContext) {
    private var others: List<EvTrip.Other>? = null

    init { stop()?.let { s -> holder.engine?.let { e -> e.scope.launch { others = e.charge.others(s); invalidate() } } } }

    private fun stop(): EvStop? = at?.let { p -> holder.engine?.charge?.planned?.firstOrNull { it.n.place.pos == p.pos } }

    override fun onGetTemplate(): Template = CarPanel.beside(this, holder, list())

    private fun list(): ListTemplate {
        val e = holder.engine; val s = stop()
        val b = ListTemplate.Builder().setHeaderAction(Action.BACK)
            .setTitle(if (at == null) Lang.t("Ladestopps", "Charging stops") else Lang.t("Statt ", "Instead of ") + at.name)
        val list = ItemList.Builder()
        if (e == null || (at != null && s == null)) return b.setSingleList(list.setNoItemsMessage(Lang.t("Kein Ladestopp mehr", "No charging stop any more")).build()).build()
        if (at == null) {
            for (x in e.charge.planned.take(6)) list.addItem(Row.Builder().setTitle(x.n.place.name)
                .addText(Lang.t("Ankunft ${x.arrPct} %, laden auf ${x.toPct} % (${x.minutes} Min.)", "Arrive ${x.arrPct}%, charge to ${x.toPct}% (${x.minutes} min)"))
                .apply { com.headunit.launcher.AroundCharger.text(x.n.place.pos).takeIf { it.isNotEmpty() }?.let { addText(it) } }
                .setBrowsable(true).setOnClickListener { screenManager.push(ChargeStopsScreen(carContext, holder, x.n.place)) }.build())
            return b.setSingleList(list.setNoItemsMessage(Lang.t("Keine Ladestopps", "No charging stops")).build()).build()
        }
        val l = others ?: return b.setLoading(true).build()
        for (o in l) list.addItem(Row.Builder().setTitle(o.stop.n.place.name).addText(com.headunit.launcher.ui.otherText(e, o))
            .apply { com.headunit.launcher.AroundCharger.text(o.stop.n.place.pos).takeIf { it.isNotEmpty() }?.let { addText(it) } }
            .setOnClickListener { e.charge.choose(o); screenManager.popToRoot() }.build())
        return b.setSingleList(list.setNoItemsMessage(Lang.t("Keine andere passende Ladesäule gefunden", "No other charger fits here")).build()).build()
    }
}
