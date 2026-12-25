package com.headunit.launcher.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Template
import com.headunit.launcher.Emergency
import com.headunit.launcher.L
import com.headunit.launcher.Lang

/** An emergency, on the car's screen: where you are, the call, and the nearest hospital. */
internal class EmergencyScreen(carContext: CarContext, private val holder: CarHolder) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val e = holder.engine; val p = e?.fix?.pos
        val b = MessageTemplate.Builder(if (e == null || p == null) L.t("Waiting for GPS") else listOf(Emergency.road(e), Emergency.coordinates(p)).filter { it.isNotBlank() }.joinToString("\n"))
            .setTitle(Lang.t("Notfall", "Emergency")).setHeaderAction(Action.BACK)
        if (e != null) {
            b.addAction(Action.Builder().setTitle(Emergency.number(e.detectedCountry) + Lang.t(" anrufen", " call")).setBackgroundColor(CarColor.RED)
                .setOnClickListener { try { carContext.startCarApp(Emergency.dial(e)) } catch (x: Exception) { com.headunit.launcher.softFail(x) } }.build())
            b.addAction(Action.Builder().setTitle(Lang.t("Krankenhaus", "Hospital")).setOnClickListener { screenManager.push(NearbyScreen(carContext, holder, "hospital")) }.build())
        }
        return b.build()
    }
}
