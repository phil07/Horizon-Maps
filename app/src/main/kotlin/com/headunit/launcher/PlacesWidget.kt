package com.headunit.launcher

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import org.json.JSONObject
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The home-screen widget: Home, Work and your saved places, each one tap from its route, with how long the drive takes. The times are worked
 * out from where the app last knew you were, when the app was open and when Refresh is tapped, never by themselves in the background.
 */
class PlacesWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, m: AppWidgetManager, ids: IntArray) = show(ctx, TravelTime.prepare(ctx))
    override fun onAppWidgetOptionsChanged(ctx: Context, m: AppWidgetManager, id: Int, o: Bundle) = show(ctx, TravelTime.prepare(ctx))

    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action != ACTION_REFRESH) { super.onReceive(ctx, i); return }
        val done = goAsync()
        Thread { try { refresh(ctx.applicationContext, TravelTime.prepare(ctx)) } catch (e: Throwable) { android.util.Log.w("PlacesWidget", e) } finally { done.finish() } }.start()
    }

    companion object {
        private const val ACTION_REFRESH = "com.headunit.launcher.WIDGET_REFRESH"
        private const val ROWS = 4
        private val rows = intArrayOf(R.id.w_row0, R.id.w_row1, R.id.w_row2, R.id.w_row3)
        private val icons = intArrayOf(R.id.w_icon0, R.id.w_icon1, R.id.w_icon2, R.id.w_icon3)
        private val names = intArrayOf(R.id.w_name0, R.id.w_name1, R.id.w_name2, R.id.w_name3)
        private val times = intArrayOf(R.id.w_time0, R.id.w_time1, R.id.w_time2, R.id.w_time3)

        /** How many places fit in [heightDp]: 40 dp each, under a 34 dp title row. */
        internal fun fits(heightDp: Int): Int = ((heightDp - 34 - 16) / 40).coerceIn(1, ROWS)

        private fun ids(ctx: Context): IntArray = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, PlacesWidget::class.java))

        /** Asks for the drives to the places again (at most four at once) and shows them. Nothing happens without a widget. Off the main thread. */
        fun refresh(ctx: Context, prefs: Prefs) {
            if (ids(ctx).isEmpty()) return
            val here = TravelTime.lastSeen(prefs) ?: run { show(ctx, prefs); return }
            val goals = Shortcuts.goals(PlaceStore(prefs), ROWS)
            val pool = Executors.newFixedThreadPool(ROWS)
            val got = goals.map { g -> g to pool.submit<TravelTime.Drive?> { if (Geo.dist(here, g.place.pos) < 300.0) null else TravelTime.drive(prefs, here, g.place.pos) } }
            pool.shutdown()
            // (Android gives a receiver about ten seconds)
            val end = System.currentTimeMillis() + 8_000L
            val o = JSONObject()
            for ((g, f) in got) {
                val t = try { f.get((end - System.currentTimeMillis()).coerceAtLeast(1), TimeUnit.MILLISECONDS)?.let { TravelTime.text(it) } ?: Lang.t("hier", "here") }
                    catch (e: Exception) { TravelTime.text(TravelTime.Drive(TravelTime.guess(Geo.dist(here, g.place.pos)), true)) }
                o.put(g.id, t)
            }
            prefs.put(PreferenceKeys.WIDGET_TIMES, JSONObject().put("at", System.currentTimeMillis()).put("t", o).toString())
            show(ctx, prefs)
        }

        /** Draws the widgets with the times there are. */
        fun show(ctx: Context, prefs: Prefs) {
            val m = AppWidgetManager.getInstance(ctx)
            val goals = Shortcuts.goals(PlaceStore(prefs), ROWS)
            val kept = try { JSONObject(prefs.s(PreferenceKeys.WIDGET_TIMES, "{}")) } catch (e: Exception) { JSONObject() }
            val at = kept.optLong("at", 0L); val t = kept.optJSONObject("t")
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            for (id in ids(ctx)) try {
                val v = RemoteViews(ctx.packageName, R.layout.widget_places)
                val fit = fits(m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180))
                v.setTextViewText(R.id.w_title, if (goals.isEmpty()) "Horizon Nav" else if (at > 0) Lang.t("Fahrzeit, Stand ", "Drive, as of ") + Clock.hm(at) else Lang.t("Wohin?", "Where to?"))
                v.setContentDescription(R.id.w_refresh, Lang.t("Fahrzeiten aktualisieren", "Refresh the times"))
                v.setOnClickPendingIntent(R.id.w_refresh, PendingIntent.getBroadcast(ctx, 7600, Intent(ctx, PlacesWidget::class.java).setAction(ACTION_REFRESH), flags))
                val open = PendingIntent.getActivity(ctx, 7601, Intent(ctx, MainActivity::class.java).setAction(Intent.ACTION_MAIN), flags)
                v.setOnClickPendingIntent(R.id.w_title, open); v.setOnClickPendingIntent(R.id.w_empty, open)
                v.setViewVisibility(R.id.w_empty, if (goals.isEmpty()) View.VISIBLE else View.GONE)
                v.setTextViewText(R.id.w_empty, Lang.t("Lege in der App Zuhause, Arbeit oder Lieblingsorte an", "Save Home, Work or favourite places in the app"))
                for (i in 0 until ROWS) {
                    val g = goals.getOrNull(i)?.takeIf { i < fit }
                    v.setViewVisibility(rows[i], if (g == null) View.GONE else View.VISIBLE)
                    if (g == null) continue
                    v.setImageViewResource(icons[i], when (g.id) { "home" -> R.drawable.ic_go_home; "work" -> R.drawable.ic_go_work; else -> R.drawable.ic_go_place })
                    v.setTextViewText(names[i], g.label); v.setTextViewText(times[i], t?.optString(g.id).orEmpty())
                    v.setOnClickPendingIntent(rows[i], PendingIntent.getActivity(ctx, 7610 + i, Shortcuts.intent(ctx, g), flags))
                }
                m.updateAppWidget(id, v)
            } catch (e: Exception) { softFail(e) }
        }
    }
}
