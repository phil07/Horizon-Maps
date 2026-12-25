package com.headunit.launcher

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * At a planned charging stop: says when the battery has enough for the way on, from the car's own level or, without a new one, from the
 * planned time; and a little before standing there costs money by the minute. It ends when the car moves on.
 */
internal object ChargeWatch {
    private const val CHANNEL = "chargewatch"
    private const val ID_DONE = 7501
    private const val ID_FEE = 7502
    const val ACTION_DONE = "com.headunit.launcher.CHARGE_DONE"
    const val ACTION_FEE = "com.headunit.launcher.CHARGE_FEE"
    /** The way to the plug before the charging starts, and how long before the fee the reminder comes. */
    private const val PLUG_MIN = 3
    private const val FEE_BEFORE_MIN = 10
    private const val AGAIN_MIN = 5L
    /** After this long nothing more is said. */
    private const val MOST_MIN = 180

    /** A running stop: where, the level wanted, when it began, its planned minutes, and from which minute on each one costs how much (0: none). */
    class Stop(val pos: LL, val toPct: Int, val at: Long, val minutes: Int, val feeFrom: Int, val fee: Double, val told: Boolean)

    internal fun text(s: Stop) = String.format(java.util.Locale.US, "%.5f,%.5f,%d,%d,%d,%d,%.3f,%d", s.pos.lat, s.pos.lon, s.toPct, s.at, s.minutes, s.feeFrom, s.fee, if (s.told) 1 else 0)
    internal fun parse(t: String): Stop? {
        val a = t.split(','); if (a.size != 8) return null
        return try { Stop(LL(a[0].toDouble(), a[1].toDouble()), a[2].toInt(), a[3].toLong(), a[4].toInt(), a[5].toInt(), a[6].toDouble(), a[7] == "1") } catch (e: NumberFormatException) { null }
    }

    /** From which minute on standing there costs by the minute; null when it doesn't, or does from the start (that is no surprise then). */
    internal fun feeStart(p: ChargePrices.Price?): Pair<Int, Double>? = p?.minutes?.firstOrNull { it.second > 0.0 }?.takeIf { it.first >= 15 }

    /** What to do with a level of [pct], read [ageMin] minutes ago, when the planned time is over: it is enough, or look again later. */
    internal fun enough(pct: Int?, ageMin: Long, toPct: Int): Boolean = pct == null || ageMin > 10 || pct >= toPct

    fun arrived(ctx: Context, p: Prefs, s: EvStop, price: ChargePrices.Price?) {
        if (!p.b(PreferenceKeys.EV_DONE_NOTE, true) || s.minutes <= 0) return
        val fee = feeStart(price); val now = System.currentTimeMillis()
        p.put(PreferenceKeys.EV_CHARGE_WATCH, text(Stop(s.n.place.pos, s.toPct, now, s.minutes, fee?.first ?: 0, fee?.second ?: 0.0, false)))
        alarm(ctx, ACTION_DONE, now + (s.minutes + PLUG_MIN) * 60_000L)
        if (fee != null) alarm(ctx, ACTION_FEE, now + maxOf(fee.first - FEE_BEFORE_MIN, 5) * 60_000L)
    }

    /** With every position while driving or standing: the level is enough by now, or the car has moved on. */
    fun check(n: NavEngine) {
        val s = parse(n.prefs.s(PreferenceKeys.EV_CHARGE_WATCH, "")) ?: return
        val f = n.fix ?: return
        if (Geo.dist(f.pos, s.pos) > 600.0 || System.currentTimeMillis() - s.at > MOST_MIN * 60_000L) { end(n.ctx, n.prefs); return }
        val pct = n.evNowPct()
        // (read since you got there, so it isn't the level from before)
        if (!s.told && EvWidget.readAt(n.prefs) > s.at + 60_000L && pct >= s.toPct) {
            done(n.ctx, n.prefs, s, pct)
            n.toast(doneText(pct), 8000); n.speak(L.spoken { Lang.t("Genug geladen. Du kannst weiterfahren.", "Charged enough. You can drive on.") }, true)
        }
    }

    private fun doneText(pct: Int?) = if (pct == null) Lang.t("Laut Plan ist genug geladen. Du kannst weiterfahren", "By the plan you have charged enough. You can drive on")
        else Lang.t("$pct % geladen, das reicht. Du kannst weiterfahren", "Charged to $pct%, which is enough. You can drive on")

    private fun done(ctx: Context, p: Prefs, s: Stop, pct: Int?) {
        p.put(PreferenceKeys.EV_CHARGE_WATCH, text(Stop(s.pos, s.toPct, s.at, s.minutes, s.feeFrom, s.fee, true)))
        cancel(ctx, ACTION_DONE)
        show(ctx, ID_DONE, Lang.t("Genug geladen", "Charged enough"), doneText(pct))
    }

    fun onAlarm(ctx: Context, p: Prefs, action: String?) {
        val s = parse(p.s(PreferenceKeys.EV_CHARGE_WATCH, "")) ?: return
        val now = System.currentTimeMillis()
        when (action) {
            ACTION_DONE -> if (!s.told) {
                val pct = p.s(PreferenceKeys.EV_NOW_PCT, "").toIntOrNull(); val at = EvWidget.readAt(p)
                val new = pct.takeIf { at > s.at + 60_000L }
                if (enough(new, (now - at) / 60_000L, s.toPct)) done(ctx, p, s, new?.takeIf { it >= s.toPct })
                else if (now - s.at < MOST_MIN * 60_000L) alarm(ctx, ACTION_DONE, now + AGAIN_MIN * 60_000L)
            }
            ACTION_FEE -> show(ctx, ID_FEE, Lang.t("Bald Blockiergebühr", "Blocking fee soon"),
                Lang.t("Ab ${Clock.hm(s.at + s.feeFrom * 60_000L)} kostet jede Minute ${ChargePrices.money(s.fee)}, wenn du ohne Vertrag lädst", "From ${Clock.hm(s.at + s.feeFrom * 60_000L)} each minute costs ${ChargePrices.money(s.fee)}, if you charge without a contract"))
        }
    }

    private fun end(ctx: Context, p: Prefs) {
        p.put(PreferenceKeys.EV_CHARGE_WATCH, "")
        cancel(ctx, ACTION_DONE); cancel(ctx, ACTION_FEE)
        try { manager(ctx).cancel(ID_DONE); manager(ctx).cancel(ID_FEE) } catch (e: Exception) { softFail(e) }
    }

    private fun manager(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)
    private fun pending(ctx: Context, action: String) = PendingIntent.getBroadcast(ctx, action.hashCode(), Intent(ctx, ChargeWatchReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    private fun alarm(ctx: Context, action: String, at: Long) = try { ctx.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx, action)) } catch (e: Exception) { softFail(e) }
    private fun cancel(ctx: Context, action: String) = try { ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, action)) } catch (e: Exception) { softFail(e) }

    private fun show(ctx: Context, id: Int, title: String, text: String) = try {
        manager(ctx).createNotificationChannel(NotificationChannel(CHANNEL, Lang.t("Am Ladestopp", "At a charging stop"), NotificationManager.IMPORTANCE_HIGH))
        val open = PendingIntent.getActivity(ctx, 7503, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager(ctx).notify(id, Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav).setContentTitle(title).setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
            .setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER).setContentIntent(open).build())
    } catch (e: Exception) { softFail(e) }
}

class ChargeWatchReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val p = Prefs(ctx.applicationContext)
        L.set(p.s(PreferenceKeys.APP_LANG, "auto")); Clock.init(ctx.applicationContext, p)
        ChargeWatch.onAlarm(ctx.applicationContext, p, intent.action)
    }
}
