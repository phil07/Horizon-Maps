package com.headunit.launcher.car

import android.os.Handler
import android.os.Looper
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import com.headunit.launcher.L

/** The app's short messages on the car's screen, through Android Auto's own: not while another app is in front, and the same one not again straight away. */
internal class CarToasts(private val ctx: CarContext, private val hidden: () -> Boolean) {
    private val main = Handler(Looper.getMainLooper())
    private var last = ""
    private var lastAt = 0L

    fun show(msg: String, ms: Long) { main.post {
        val now = android.os.SystemClock.elapsedRealtime()
        // (a new route on the way is said by the turn card)
        if (msg.isBlank() || hidden() || msg == L.t("Rerouting…") || (msg == last && now - lastAt < REPEAT_MS)) return@post
        last = msg; lastAt = now
        try { CarToast.makeText(ctx, msg, if (ms >= 3500) CarToast.LENGTH_LONG else CarToast.LENGTH_SHORT).show() } catch (e: Exception) { com.headunit.launcher.softFail(e) }
    } }

    private companion object { const val REPEAT_MS = 30_000L }
}
