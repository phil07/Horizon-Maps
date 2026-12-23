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
 * The parking time, chosen on the arrival card: a quiet notification counts down, and a reminder comes about 10 minutes before the end
 * with how long the walk back to the car is.
 */
object ParkTimer {
    private const val CH_RUN = "parktimer_run"
    private const val CH_ALERT = "parktimer"
    private const val ID_RUN = 7401
    private const val ID_ALERT = 7402
    const val ACTION_REMIND = "com.headunit.launcher.PARK_REMIND"
    const val ACTION_CANCEL = "com.headunit.launcher.PARK_CANCEL"
    /** On the app's start intent: the way on foot to the car, "lat,lon". */
    const val EXTRA_WALK_TO_CAR = "walkToCar"
    private const val BEFORE_MIN = 10

    /** A running parking time: when it ends (ms), how many minutes were chosen (0: not known), and where the car is. */
    class Running(val end: Long, val minutes: Int, val car: LL?)

    /** Stored as "end,lat,lon,minutes", with the place left empty when it isn't known. */
    internal fun parse(s: String, now: Long): Running? {
        val a = s.split(',')
        val end = a[0].toLongOrNull()?.takeIf { it > now } ?: return null
        val la = a.getOrNull(1)?.toDoubleOrNull(); val lo = a.getOrNull(2)?.toDoubleOrNull()
        return Running(end, a.getOrNull(3)?.toIntOrNull() ?: 0, if (la != null && lo != null) LL(la, lo) else null)
    }
    fun running(p: Prefs): Running? = parse(p.s(PreferenceKeys.PARK_UNTIL, ""), System.currentTimeMillis())

    /**
     * When to ask Android for the reminder. It may bring an alarm some minutes late to save battery (exact ones need a permission of their
     * own), so it's asked for 3 minutes early; a short parking time is reminded of half way.
     */
    internal fun remindAt(end: Long, minutes: Int): Long = end - minOf((BEFORE_MIN + 3) * 60_000L, minutes * 30_000L)

    /** A button on the arrival card: starts [minutes], or stops them when they're the ones running. */
    fun tap(n: NavEngine, minutes: Int) {
        val p = n.prefs
        if (running(p)?.minutes == minutes) { cancel(n.ctx, p); n.toast(Lang.t("Parkzeit aufgehoben", "Parking time cancelled"), 2000); return }
        cancel(n.ctx, p)
        val end = System.currentTimeMillis() + minutes * 60_000L
        val car = n.fix?.pos ?: n.arrival?.place?.pos
        p.put(PreferenceKeys.PARK_UNTIL, String.format(java.util.Locale.US, "%d,%s,%d", end, car?.let { String.format(java.util.Locale.US, "%.6f,%.6f", it.lat, it.lon) } ?: ",", minutes))
        channels(n.ctx)
        showRunning(n.ctx, end)
        schedule(n.ctx, remindAt(end, minutes))
        if (manager(n.ctx).areNotificationsEnabled()) n.toast(Lang.t("Parkzeit bis ${Clock.hm(end)}, mit Erinnerung vorher", "Parked until ${Clock.hm(end)}, with a reminder before"), 3000)
        else n.toast(Lang.t("Parkzeit bis ${Clock.hm(end)}. Ohne Erinnerung: Benachrichtigungen sind für die App aus", "Parked until ${Clock.hm(end)}. No reminder: notifications are off for the app"), 6000)
    }

    /** After the phone restarted or the app was updated: the countdown and the reminder are set up again. One that's due comes straight away. */
    fun restore(ctx: Context, p: Prefs) {
        val r = running(p)
        if (r == null) { p.put(PreferenceKeys.PARK_UNTIL, ""); return }
        channels(ctx)
        showRunning(ctx, r.end)
        schedule(ctx, maxOf(remindAt(r.end, if (r.minutes > 0) r.minutes else 60), System.currentTimeMillis() + 5_000L))
    }

    private fun schedule(ctx: Context, at: Long) =
        try { ctx.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(ctx, ACTION_REMIND)) } catch (e: Exception) { softFail(e) }

    fun cancel(ctx: Context, p: Prefs) {
        p.put(PreferenceKeys.PARK_UNTIL, "")
        try { ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, ACTION_REMIND)) } catch (e: Exception) { softFail(e) }
        manager(ctx).cancel(ID_RUN); manager(ctx).cancel(ID_ALERT)
    }

    private fun manager(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    private fun pending(ctx: Context, action: String): PendingIntent = PendingIntent.getBroadcast(ctx, action.hashCode(),
        Intent(ctx, ParkTimerReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun openApp(ctx: Context, code: Int, walkTo: LL? = null): PendingIntent = PendingIntent.getActivity(ctx, code,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .apply { if (walkTo != null) putExtra(EXTRA_WALK_TO_CAR, "${walkTo.lat},${walkTo.lon}") },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    /** "To the car" was tapped in the reminder: where to walk (once: it's taken off the intent). */
    fun walkTo(i: Intent?): LL? {
        val s = i?.getStringExtra(EXTRA_WALK_TO_CAR) ?: return null
        i.removeExtra(EXTRA_WALK_TO_CAR)
        val a = s.split(',').mapNotNull { it.toDoubleOrNull() }
        return if (a.size == 2) LL(a[0], a[1]) else null
    }

    private fun channels(ctx: Context) {
        manager(ctx).createNotificationChannel(NotificationChannel(CH_RUN, Lang.t("Laufende Parkzeit", "Parking time running"), NotificationManager.IMPORTANCE_LOW))
        manager(ctx).createNotificationChannel(NotificationChannel(CH_ALERT, Lang.t("Parkzeit-Erinnerung", "Parking reminder"), NotificationManager.IMPORTANCE_HIGH))
    }

    /** A notification counting down to [end], which goes away by itself then. */
    private fun countdown(ctx: Context, channel: String, end: Long) = Notification.Builder(ctx, channel).setSmallIcon(R.drawable.ic_stat_nav)
        .setShowWhen(true).setWhen(end).setUsesChronometer(true).setChronometerCountDown(true)
        .setTimeoutAfter((end - System.currentTimeMillis()).coerceAtLeast(1_000L)).setContentIntent(openApp(ctx, 7403))

    private fun showRunning(ctx: Context, end: Long) = show(ctx, ID_RUN, countdown(ctx, CH_RUN, end)
        .setContentTitle(Lang.t("Parkzeit bis ${Clock.hm(end)}", "Parked until ${Clock.hm(end)}"))
        .setContentText(Lang.t("Erinnerung etwa $BEFORE_MIN Minuten vorher", "Reminder about $BEFORE_MIN minutes before")).setOngoing(true)
        .addAction(Notification.Action.Builder(null, Lang.t("Aufheben", "Cancel"), pending(ctx, ACTION_CANCEL)).build()))

    private fun show(ctx: Context, id: Int, b: Notification.Builder) = try { manager(ctx).notify(id, b.build()) } catch (e: Exception) { softFail(e) }

    /** The reminder: how long is left, and how long the walk back takes from where the phone last knew it was. */
    fun remind(ctx: Context, p: Prefs) {
        val r = running(p) ?: return
        channels(ctx)
        val left = Math.round((r.end - System.currentTimeMillis()) / 60_000.0)
        val walk = r.car?.let { car -> lastKnown(ctx)?.let { walkMin(Geo.dist(it, car)) } }
        show(ctx, ID_ALERT, countdown(ctx, CH_ALERT, r.end).setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER)
            .setContentTitle(Lang.t("Parkzeit endet um ${Clock.hm(r.end)}", "Parking time ends at ${Clock.hm(r.end)}"))
            .setContentText(Lang.t("Noch $left Min.", "$left min left") + (walk?.let { Lang.t(" · etwa $it Min. zu Fuß zum Auto", " · about $it min walk to the car") } ?: ""))
            .apply { r.car?.let { addAction(Notification.Action.Builder(null, Lang.t("Zum Auto", "To the car"), openApp(ctx, 7404, it)).build()) } })
    }

    /** Minutes on foot over [metres] as the crow flies: about 80 m a minute, and a quarter more as streets aren't straight. */
    internal fun walkMin(metres: Double): Int = Math.round(metres * 1.25 / 80.0).toInt().coerceAtLeast(1)

    /** Only a position of the last 15 minutes says anything about the walk. */
    @Suppress("MissingPermission")
    private fun lastKnown(ctx: Context): LL? {
        val lm = ctx.getSystemService(android.location.LocationManager::class.java)
        return listOf(android.location.LocationManager.GPS_PROVIDER, android.location.LocationManager.NETWORK_PROVIDER)
            .mapNotNull { try { lm.getLastKnownLocation(it) } catch (e: Exception) { null } }
            .filter { System.currentTimeMillis() - it.time < 15 * 60_000L }.maxByOrNull { it.time }?.let { LL(it.latitude, it.longitude) }
    }
}

class ParkTimerReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val p = Prefs(ctx.applicationContext)
        L.set(p.s(PreferenceKeys.APP_LANG, "auto")); Clock.init(ctx.applicationContext, p)
        when (intent.action) {
            ParkTimer.ACTION_REMIND -> ParkTimer.remind(ctx, p)
            ParkTimer.ACTION_CANCEL -> ParkTimer.cancel(ctx, p)
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> ParkTimer.restore(ctx, p)
        }
    }
}
