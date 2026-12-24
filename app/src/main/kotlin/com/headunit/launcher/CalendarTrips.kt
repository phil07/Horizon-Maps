package com.headunit.launcher

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/** An entry in the phone's calendar that says where it is. */
internal data class CalEvent(val id: String, val title: String, val begin: Long, val where: String)

/** The next one with the drive there: when to leave ([leave]) to be there a few minutes before it begins. */
internal class EventTrip(val e: CalEvent, val place: Place, val drive: TravelTime.Drive) {
    val leave: Long get() = CalendarTrips.leaveAt(e.begin, drive.secs)
}

/**
 * Appointments as destinations (Settings › Places and trips): the next calendar entry with an address is offered on the map, and a
 * notification says when to leave. The calendar is only read on the phone; of an entry, only its address goes to the place search.
 */
internal object CalendarTrips {
    private const val CHANNEL = "calendar"
    private const val NOTE_ID = 7501
    const val ACTION_CHECK = "com.headunit.launcher.CALENDAR_CHECK"
    private const val HOUR = 3_600_000L
    /** An entry is offered from three hours before it begins, and there is ten minutes' notice before leaving. */
    const val AHEAD = 3 * HOUR
    const val NOTICE = 10 * 60_000L
    private const val EARLY = 5 * 60_000L

    fun allowed(ctx: Context) = ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    fun on(ctx: Context, p: Prefs) = p.b(PreferenceKeys.CALENDAR, false) && allowed(ctx)

    /** Text in the location field that can be driven to: not a link, a phone number or an online meeting. */
    fun isPlace(where: String): Boolean {
        val w = where.trim()
        if (w.length < 4 || w.none { it.isLetter() }) return false
        val l = w.lowercase()
        return !l.contains("://") && !l.startsWith("www.") && listOf("teams", "zoom", "webex", "google meet", "skype", "online", "telefon", "phone call", "video call", "videokonferenz").none { l.startsWith(it) || l.contains("$it-meeting") || l.contains("$it meeting") }
    }

    fun leaveAt(begin: Long, secs: Double): Long = begin - EARLY - Math.round(secs) * 1000L

    /** The entries with a place in the next [ahead] ms that haven't begun, the first first. All-day ones and ones you declined are left out. */
    fun upcoming(ctx: Context, now: Long, ahead: Long): List<CalEvent> {
        if (!allowed(ctx)) return emptyList()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also { ContentUris.appendId(it, now); ContentUris.appendId(it, now + ahead) }.build()
        val out = ArrayList<CalEvent>()
        try {
            ctx.contentResolver.query(uri, arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.SELF_ATTENDEE_STATUS, CalendarContract.Instances.VISIBLE), null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
                while (c.moveToNext() && out.size < 10) {
                    val begin = c.getLong(2); val where = c.getString(3).orEmpty().replace('\n', ' ').trim()
                    if (begin < now || c.getInt(4) != 0 || c.getInt(6) == 0 || c.getInt(5) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED || !isPlace(where)) continue
                    out += CalEvent(c.getLong(0).toString() + "@" + begin, c.getString(1).orEmpty().trim(), begin, where)
                }
            }
        } catch (e: Exception) { softFail(e) }
        return out
    }

    /** Where an entry's address is: looked up once and kept (the last 30). Off the main thread; null when it isn't found. */
    @Synchronized
    fun find(prefs: Prefs, where: String, near: LL?): Place? {
        val kept = try { JSONObject(prefs.s(PreferenceKeys.CALENDAR_PLACES, "{}")) } catch (e: Exception) { JSONObject() }
        kept.optJSONArray(where)?.let { a -> return Place(where, "", LL(a.getDouble(0), a.getDouble(1))) }
        val key = prefs.s(PreferenceKeys.API_KEY, "").trim()
        fun ask(q: String): Place? = try {
            (if (key.isNotEmpty() && !key.startsWith("YOUR_")) TomTomRest.geocode(key, "", q, near) else OsmSearch.geocode("", q, near)).firstOrNull()
        } catch (e: Exception) { softFail(e); null }
        // ("Praxis Dr. Muster, Hauptstr. 5, 69115 Heidelberg": without the name in front, if that finds nothing)
        val p = ask(where) ?: where.substringAfter(',', "").trim().takeIf { it.length > 5 }?.let { ask(it) } ?: return null
        kept.put(where, org.json.JSONArray().put(p.pos.lat).put(p.pos.lon))
        while (kept.length() > 30) kept.remove(kept.keys().next())
        prefs.put(PreferenceKeys.CALENDAR_PLACES, kept.toString())
        return Place(where, "", p.pos)
    }

    // ---- on the map, while the app is open ----

    /** The entry offered now, or null. */
    var next by mutableStateOf<EventTrip?>(null)
        private set
    private var hidden = ""
    fun hide() { hidden = next?.e?.id.orEmpty(); next = null }

    /** Looks for the next entry and the drive there. Off the main thread; TomTom is asked at most every ten minutes for the same one. */
    fun refresh(ctx: Context, prefs: Prefs, here: LL?) {
        if (!on(ctx, prefs)) { next = null; return }
        val now = System.currentTimeMillis()
        val e = upcoming(ctx, now, AHEAD).firstOrNull { it.id != hidden }
        val old = next
        if (e == null) { next = null; return }
        if (old?.e == e && now - askedAt < 600_000L) return
        if (here == null) return
        askedAt = now
        val place = find(prefs, e.where, here) ?: run { next = null; return }
        // (already there)
        next = if (Geo.dist(here, place.pos) < 300.0) null else EventTrip(e, place, TravelTime.drive(prefs, here, place.pos))
    }
    private var askedAt = 0L

    // ---- the notification, also while it is closed ----

    /**
     * When to look again: at the notice for an entry coming up ([leave]; half way there first, as the traffic may change), three hours before
     * a later one ([begin]), and at least every three hours, for entries made meanwhile.
     */
    fun nextCheck(now: Long, begin: Long?, leave: Long?): Long = when {
        leave != null -> { val at = leave - NOTICE; if (at - now > 40 * 60_000L) now + (at - now) / 2 else maxOf(at, now + 60_000L) }
        begin != null -> (begin - AHEAD).coerceIn(now + 60_000L, now + AHEAD)
        else -> now + AHEAD
    }

    /** Checks the calendar, says when it is time to leave, and sets the next check. Off the main thread. */
    fun check(ctx: Context, prefs: Prefs) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val again = PendingIntent.getBroadcast(ctx, 7502, Intent(ctx, CalendarReceiver::class.java).setAction(ACTION_CHECK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (!on(ctx, prefs)) { am.cancel(again); return }
        val now = System.currentTimeMillis()
        val told = prefs.s(PreferenceKeys.CALENDAR_TOLD, "").split('|')
        val here = TravelTime.lastSeen(prefs)
        var begin: Long? = null; var leave: Long? = null
        // (set first: a slow answer below may outlast the time Android gives this)
        fun plan(at: Long) = try { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, again) } catch (e: Exception) { softFail(e) }
        plan(now + 30 * 60_000L)
        for (e in upcoming(ctx, now, 24 * HOUR)) {
            if (e.id in told) continue
            if (e.begin - now > AHEAD) { begin = e.begin; break }
            val place = if (here == null) null else find(prefs, e.where, here)
            if (place == null || Geo.dist(here!!, place.pos) < 500.0) continue
            val d = TravelTime.drive(prefs, here, place.pos)
            val at = leaveAt(e.begin, d.secs)
            if (at - NOTICE <= now + 90_000L) {
                notify(ctx, EventTrip(e, place, d), now)
                prefs.put(PreferenceKeys.CALENDAR_TOLD, (told + e.id).filter { it.isNotBlank() }.takeLast(20).joinToString("|"))
            } else { leave = at; break }
        }
        plan(nextCheck(now, begin, leave))
    }

    private fun notify(ctx: Context, t: EventTrip, now: Long) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, Lang.t("Termine: Zeit zum Losfahren", "Appointments: time to leave"), NotificationManager.IMPORTANCE_HIGH))
        val go = PendingIntent.getActivity(ctx, 7503, Shortcuts.intent(ctx, Shortcuts.Goal("event", t.e.title, t.place)), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val late = t.leave <= now
        try {
            nm.notify(NOTE_ID, Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav).setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER)
                .setContentTitle(if (late) Lang.t("Jetzt losfahren: ", "Leave now: ") + t.e.title else Lang.t("Um ${Clock.hm(t.leave)} losfahren: ", "Leave at ${Clock.hm(t.leave)}: ") + t.e.title)
                .setContentText(TravelTime.text(t.drive) + Lang.t(" Fahrt, Beginn ", " drive, starts ") + Clock.hm(t.e.begin) + " · " + t.e.where)
                .setContentIntent(go).setTimeoutAfter((t.e.begin - now).coerceAtLeast(60_000L))
                .addAction(Notification.Action.Builder(null, Lang.t("Navigieren", "Navigate"), go).build()).build())
        } catch (e: Exception) { softFail(e) }
    }
}

class CalendarReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action !in setOf(CalendarTrips.ACTION_CHECK, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)) return
        val done = goAsync()
        Thread {
            try { CalendarTrips.check(ctx.applicationContext, TravelTime.prepare(ctx)) } catch (e: Throwable) { android.util.Log.w("Calendar", e) } finally { done.finish() }
        }.start()
    }
}
