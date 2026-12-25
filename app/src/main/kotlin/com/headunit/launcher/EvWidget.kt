package com.headunit.launcher

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Reads your electric car's battery level from another app's home-screen widget (the car maker's app, for example).
 *
 * Horizon Nav hosts that widget out of sight, like a home screen does, and looks for a percentage in its text whenever the
 * widget updates. The value goes into the "battery now" setting used for the arrival estimate and charging stops.
 */
object EvWidget {
    private const val HOST_ID = 4711
    private const val TAG_ID = "evwidget"
    private const val TAG_AT = "evwidgetat"
    private const val TAG_PROVIDER = "evwidgetprov"
    private const val TAG_SRC = "evsrc"
    /** What the widget itself last showed and when it was new, as "63@time" (the last reading may be the car's own). */
    private const val TAG_SHOWN = "evwidgetshown"
    /** What belongs to one car (VehicleProfiles): its widget (the id first) and the last reading. */
    internal val CAR_KEYS = listOf(TAG_ID, TAG_PROVIDER, TAG_AT, TAG_SRC, TAG_SHOWN, PreferenceKeys.EV_NOW_PCT, PreferenceKeys.EV_NOW_KM)

    private var host: AppWidgetHost? = null
    private var view: AppWidgetHostView? = null
    private val main = Handler(Looper.getMainLooper())

    /** The last battery level read from the widget, and when (ms), or null. */
    var lastPct: Int? = null; private set
    var lastAt: Long = 0L; private set
    /** The text the widget last showed (for checking what Horizon Nav can read from it), shown in Settings when nothing was found. */
    var lastTexts: List<String> by mutableStateOf(emptyList()); internal set

    fun widgetId(p: Prefs): Int = p.i(TAG_ID, -1)
    /** Where the last reading came from: "car" (Android Auto) or "widget". */
    fun source(p: Prefs): String = p.s(TAG_SRC, "widget")
    fun readAt(p: Prefs): Long = p.s(TAG_AT, "").toLongOrNull() ?: 0L
    fun providerLabel(ctx: Context, p: Prefs): String? {
        val id = widgetId(p); if (id < 0) return null
        val info = try { AppWidgetManager.getInstance(ctx).getAppWidgetInfo(id) } catch (e: Exception) { null } ?: return null
        return label(ctx, info)
    }

    fun label(ctx: Context, info: AppWidgetProviderInfo): String {
        val pm = ctx.packageManager
        val app = try { pm.getApplicationLabel(pm.getApplicationInfo(info.provider.packageName, 0)).toString() } catch (e: Exception) { info.provider.packageName }
        val w = try { info.loadLabel(pm) } catch (e: Exception) { null }
        return if (w.isNullOrBlank() || w == app) app else "$app – $w"
    }

    /** Every widget on the phone, sorted by app. */
    fun providers(ctx: Context): List<AppWidgetProviderInfo> = try {
        AppWidgetManager.getInstance(ctx).installedProviders.filter { it.provider.packageName != ctx.packageName }
            .sortedBy { label(ctx, it).lowercase() }
    } catch (e: Exception) { emptyList() }

    private fun host(ctx: Context): AppWidgetHost = host ?: object : AppWidgetHost(ctx.applicationContext, HOST_ID) {
        override fun onCreateView(context: Context, appWidgetId: Int, appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
            ReadingView(context)
    }.also { host = it }

    /**
     * Binds [info]'s widget. Returns the new widget id when it's allowed straight away, or the id plus the system's
     * "allow Horizon Nav to create widgets" intent to show first (then call [finishBind] with the id).
     */
    fun beginBind(ctx: Context, info: AppWidgetProviderInfo): Pair<Int, android.content.Intent?> {
        val id = host(ctx).allocateAppWidgetId()
        val ok = try { AppWidgetManager.getInstance(ctx).bindAppWidgetIdIfAllowed(id, info.provider) } catch (e: Exception) { false }
        if (ok) return id to null
        return id to android.content.Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
    }

    /** The widget's own setup screen, if it has one (shown after binding, as a home screen would). */
    fun configureIntent(ctx: Context, id: Int): android.content.Intent? {
        val info = try { AppWidgetManager.getInstance(ctx).getAppWidgetInfo(id) } catch (e: Exception) { null } ?: return null
        val c: ComponentName = info.configure ?: return null
        return android.content.Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setComponent(c)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
    }

    /** Saves the bound widget [id] (dropping any earlier one) and starts reading it. */
    fun finishBind(ctx: Context, p: Prefs, id: Int) {
        val old = widgetId(p)
        if (old >= 0 && old != id && !VehicleProfiles.widgetUsedElsewhere(p, old)) try { host(ctx).deleteAppWidgetId(old) } catch (e: Exception) { softFail(e) }
        val info = try { AppWidgetManager.getInstance(ctx).getAppWidgetInfo(id) } catch (e: Exception) { null }
        // a different widget: the reading of the old one doesn't apply to it
        if (old != id) { p.put(PreferenceKeys.EV_NOW_PCT, ""); p.put(PreferenceKeys.EV_NOW_KM, ""); p.put(TAG_AT, ""); p.put(TAG_SHOWN, "") }
        p.put(TAG_ID, id); p.put(TAG_PROVIDER, info?.provider?.flattenToString() ?: "")
        stop(); start(ctx, p)
    }

    fun cancelBind(ctx: Context, id: Int) { try { host(ctx).deleteAppWidgetId(id) } catch (e: Exception) { softFail(e) } }

    /** Stops reading and forgets the widget. */
    fun remove(ctx: Context, p: Prefs) {
        val id = widgetId(p)
        stop()
        if (id >= 0 && !VehicleProfiles.widgetUsedElsewhere(p, id)) try { host(ctx).deleteAppWidgetId(id) } catch (e: Exception) { softFail(e) }
        p.put(TAG_ID, -1); p.put(TAG_AT, ""); p.put(TAG_SHOWN, ""); p.put(PreferenceKeys.EV_NOW_KM, ""); lastPct = null; lastAt = 0L
    }

    /** Another car is in use: its own last reading is shown, and its widget is read from the next [start]. */
    internal fun carSwitched(p: Prefs) {
        stop()
        nowPct = p.s(PreferenceKeys.EV_NOW_PCT, "").toIntOrNull(); nowKm = p.s(PreferenceKeys.EV_NOW_KM, "").toIntOrNull()
        lastPct = nowPct; lastAt = readAt(p); lastTexts = emptyList(); liveAt = 0L
    }

    /** Starts listening to the chosen widget (if there is one). Safe to call more than once. */
    fun start(ctx: Context, p: Prefs) {
        main.post {
            try {
                val id = widgetId(p); if (id < 0 || view != null) return@post
                val app = ctx.applicationContext
                val info = AppWidgetManager.getInstance(app).getAppWidgetInfo(id) ?: return@post
                val h = host(app)
                val v = h.createView(app, id, info)
                (v as? ReadingView)?.onRead = { pct, km -> if (widgetId(p) == id) onPct(p, pct, km) }
                firstAfterStart = true
                view = v
                h.startListening()
            } catch (e: Exception) { softFail(e) }
        }
    }

    /**
     * Opens the widget's app, so it refreshes its data (as it does when you open it yourself). Android doesn't let one app
     * ask another app's widget to refresh, so this is the only way to get a fresh reading on demand. Returns false if the app
     * can't be opened.
     */
    fun openProvider(ctx: Context, p: Prefs): Boolean {
        val id = widgetId(p); if (id < 0) return false
        val pkg = try { AppWidgetManager.getInstance(ctx).getAppWidgetInfo(id)?.provider?.packageName } catch (e: Exception) { null } ?: return false
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return try { ctx.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e: Exception) { false }
    }

    fun stop() {
        main.post {
            try { host?.stopListening() } catch (e: Exception) { softFail(e) }
            view = null
        }
    }

    // ---- tapping the widget's own refresh button while Android Auto is connected ----
    // Android has no way for one app to make another app's widget refresh. But Horizon Nav is this widget's host (as a home
    // screen is), so the widget's buttons are real views here: tapping its refresh button sends the maker app the same request a
    // tap on the home screen does, even with the phone locked (as long as the button doesn't open a screen, which Android blocks
    // from the background). Every minute, and more rarely once several taps in a row have brought nothing new ([tapEvery]): the maker's
    // server wakes the car for each request, and frequent requests can go against its terms of use (Settings says so).
    /** Who wants it refreshed: Android Auto ("car") and a route on this screen ("route"). */
    private val tapFor = HashSet<String>()
    /** Taps since the widget last showed another level. */
    private var tapsInVain = 0

    /** The time between two taps after [inVain] of them without a new level. */
    internal fun tapEvery(inVain: Int): Long = if (inVain < 6) 60_000L else 5 * 60_000L
    private var tapPrefs: Prefs? = null
    private var lastTapAt = 0L
    /** What the last tap did, with the time, for Settings ("" before the first one). */
    var refreshNote by mutableStateOf(""); private set
    private val tapJob = object : Runnable {
        override fun run() {
            val p = tapPrefs ?: return
            // (switched off in Settings meanwhile: no tap, but it keeps checking, so switching it back on works at once)
            val now = System.currentTimeMillis()
            if (widgetId(p) >= 0 && p.b(PreferenceKeys.EV_AUTOREFRESH, true) && now - lastTapAt >= tapEvery(tapsInVain) - 5_000L) { lastTapAt = now; if (tapRefresh()) tapsInVain++ }
            main.postDelayed(this, 60_000L)
            if (view == null) try { appCtx?.let { start(it, p) } } catch (e: Exception) { softFail(e) }
        }
    }
    private var appCtx: Context? = null

    /** Android Auto connected, or a route started ([who]): taps the widget's refresh button now and then (Settings > battery widget). Safe to call more than once. */
    fun autoRefreshStart(ctx: Context, p: Prefs, who: String = "car") {
        main.post {
            if (!p.b(PreferenceKeys.EV_AUTOREFRESH, true)) return@post
            if (!tapFor.add(who)) return@post
            tapsInVain = 0
            appCtx = ctx.applicationContext; tapPrefs = p
            start(ctx, p)
            main.removeCallbacks(tapJob)
            main.postDelayed(tapJob, 30_000L)
        }
    }

    /** Android Auto disconnected, or the route is over. */
    fun autoRefreshStop(who: String = "car") {
        main.post { tapFor -= who; if (tapFor.isEmpty()) { main.removeCallbacks(tapJob); tapPrefs = null } }
    }

    private val refreshWords = listOf("aktualis", "refresh", "reload", "neu laden", "update", "sync", "abrufen",
        "actualis", "actualiz", "atualiz", "aggiorna", "vernieuw", "verversen", "opdater", "oppdater", "uppdater", "päivitä", "odśwież", "aktualiz", "obnov", "frissít", "yenile")
    /** Buttons that do something with the car: never tapped by the app. */
    private val carWords = listOf("lock", "schloss", "riegel", "schließ", "öffn", "open", "door", "tür", "trunk", "kofferraum", "frunk", "window", "fenster",
        "climat", "klima", "heiz", "heat", "defrost", "hvac", "vent", "lüft", "horn", "hupe", "honk", "blink", "flash", "light", "licht",
        "start", "stop", "charg", "lade", "engine", "motor", "power", "alarm", "remote", "sentry")

    /** Something in the widget that can be tapped: the [words] it is labelled with itself, its [id]'s name, and what is written [inside] it. */
    internal class Button(val words: String, val id: String, val inside: String, val area: Long)

    /**
     * Which of [all] is the refresh button of a widget [whole] in size: the one that says so. Widgets built with Glance (VW and others)
     * give their buttons no names, only numbers ("glance_view_id_016"): then the smallest one that isn't most of the widget is taken, which
     * is the refresh icon (the big one opens the app). One that says it is something else is never taken: it could unlock the car.
     */
    internal fun refreshButton(all: List<Button>, whole: Long): Int? {
        fun Button.says(l: List<String>) = (words + " " + id + " " + inside).lowercase().let { t -> l.any { it in t } }
        all.indexOfFirst { b -> (b.words + " " + b.id).lowercase().let { t -> refreshWords.any { it in t } } }.let { if (it >= 0) return it }
        return all.indices.filter { i -> val b = all[i]; b.area in 1 until whole.coerceAtLeast(1L) / 4 && b.words.none { it.isLetter() } && !b.says(carWords) }.minByOrNull { all[it].area }
    }

    /** Finds the widget's refresh button and taps it. True if one was found and tapped. Main thread only. */
    private fun tapRefresh(): Boolean {
        val at = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val v = view ?: run { refreshNote = Lang.t("$at: Widget nicht geladen", "$at: widget not loaded"); return false }
        try {
            if (v.width == 0) {
                val w = (v.resources.displayMetrics.density * 320).toInt(); val h = (v.resources.displayMetrics.density * 180).toInt()
                v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                v.layout(0, 0, w, h)
            }
            val found = ArrayList<Pair<View, Button>>()
            fun walk(x: View) {
                // (never the widget as a whole: tapping that usually opens the app)
                if (x !== v && x.hasOnClickListeners()) {
                    fun own(y: View) = listOfNotNull(y.contentDescription?.toString(), (y as? TextView)?.text?.toString()).joinToString(" ")
                    fun below(y: View): String = if (y is ViewGroup) (0 until y.childCount).joinToString(" ") { val z = y.getChildAt(it); own(z) + " " + below(z) } else ""
                    val id = if (x.id == View.NO_ID) "" else try { x.resources.getResourceEntryName(x.id) } catch (e: Exception) { softFail(e); "" }
                    found += x to Button(own(x), id, below(x), if (x.width > 0 && x.height > 0) x.width.toLong() * x.height else 0L)
                }
                if (x is ViewGroup) for (i in 0 until x.childCount) walk(x.getChildAt(i))
            }
            walk(v)
            val hit = refreshButton(found.map { it.second }, v.width.toLong() * v.height)?.let { found[it].first }
            if (hit == null) {
                refreshNote = Lang.t("$at: kein Aktualisieren-Knopf gefunden", "$at: no refresh button found") +
                    (if (found.isNotEmpty()) " (" + found.joinToString(", ") { (_, b) -> listOf(b.words, b.id, b.inside.trim()).firstOrNull { it.isNotBlank() }.orEmpty().ifEmpty { "?" }.take(30) } + ")" else "")
                return false
            }
            hit.performClick()
            refreshNote = Lang.t("$at: Aktualisieren angetippt", "$at: refresh tapped")
            return true
        } catch (e: Exception) {
            refreshNote = Lang.t("$at: Antippen fehlgeschlagen", "$at: tap failed")
            return false
        }
    }

    /** Live battery level from the car (Android Auto). Takes precedence over the widget for a while. */
    /** The battery level and range the car screen shows, as observable state: the screen redraws the moment a new reading arrives. */
    var nowPct: Int? by mutableStateOf(null); private set
    var nowKm: Int? by mutableStateOf(null); private set

    /** Range from the battery level, when the reading has none: level × battery size × km per kWh (Settings), or null if unknown. */
    private fun fallbackKm(p: Prefs, pct: Int): Int? {
        // the chosen car's battery first (as the estimate uses it), else the size typed in Settings
        val batt = (EvCars.batteryKwh(p) ?: p.s(PreferenceKeys.EV_BATTERY_KWH, "").replace(',', '.').toDoubleOrNull())?.takeIf { it > 5.0 } ?: return null
        // (the efficiency is kept in miles per kWh)
        val kmPerKwh = p.s(PreferenceKeys.EVMPK, "").toDoubleOrNull()?.let { it * 1.609344 }?.takeIf { it in 2.0..15.0 } ?: 5.5
        return Math.round(pct / 100.0 * batt * kmPerKwh).toInt().takeIf { it >= 1 }
    }

    /** Stores the reading and updates the car screen's state with it. */
    private fun publish(p: Prefs, pct: Int, km: Int?, src: String, at: Long) {
        nowPct = pct; nowKm = km
        p.put(PreferenceKeys.EV_NOW_PCT, pct.toString())
        p.put(PreferenceKeys.EV_NOW_KM, km?.toString() ?: "")
        p.put(TAG_AT, at.toString()); p.put(TAG_SRC, src)
        lastPct = pct; lastAt = at
    }

    /** Set by the engine: true when the car has used more than 1 % since the last reading (so an unchanged figure is an old one). */
    var staleCheck: (() -> Boolean)? = null

    /** A reading from the car itself (Android Auto). The widget's reading comes first: the car's value is used only while the widget has no fresh one. */
    fun liveReading(p: Prefs, pct: Int, km: Int?) {
        val now = System.currentTimeMillis()
        liveAt = now
        if (widgetFresh(p, now)) return
        if (pct == shownPct(p) && staleCheck?.invoke() == true) return
        publish(p, pct, km ?: fallbackKm(p, pct), "car", now)
    }

    private var liveAt = 0L
    /** True from starting the widget until its first update has been read. */
    private var firstAfterStart = false
    /** The level shown now: this run's last reading, or after a restart the stored one. */
    private fun shownPct(p: Prefs): Int? = nowPct ?: p.s(PreferenceKeys.EV_NOW_PCT, "").toIntOrNull()

    /** When the car was last seen driving (set by the engine). */
    @Volatile var droveAt = 0L

    /** A battery level from the car maker's account (see [CarCloud]), which the car reported at [at] (null: not known). */
    internal fun cloudReading(p: Prefs, pct: Int, km: Int?, at: Long?) {
        val now = System.currentTimeMillis()
        if (at == null) { if (!widgetFresh(p, now)) onPct(p, pct, km, "cloud"); return }
        if (cloudIsNews(minOf(at, now), readAt(p), widgetFresh(p, now), droveAt, now)) publish(p, pct, km ?: fallbackKm(p, pct), "cloud", minOf(at, now))
    }

    /** The widget comes first, as over the car's own reading. */
    private fun widgetFresh(p: Prefs, now: Long) = p.s(TAG_SRC, "widget") == "widget" && now - readAt(p) < 10 * 60_000L

    /**
     * Whether a level reported at [at] is better than the one from [readAt]: only a newer one, and not one from before the last stretch
     * driven, as the estimate has counted that stretch already (it does count when the last reading is over 6 hours old).
     */
    internal fun cloudIsNews(at: Long, readAt: Long, widgetFresh: Boolean, droveAt: Long, now: Long): Boolean =
        !widgetFresh && at > readAt && (droveAt - at < 3 * 60_000L || now - readAt > 6 * 3_600_000L)

    /** A reading from the widget (or the cloud). It replaces the car's value at once. */
    private fun onPct(p: Prefs, pct: Int?, km: Int?, src: String = "widget") {
        if (pct == null) return
        val first = firstAfterStart && src == "widget"
        if (src == "widget") firstAfterStart = false
        val stored = shownPct(p); val now = System.currentTimeMillis()
        val shown = if (src == "widget") p.s(TAG_SHOWN, "").split('@').let { l -> l[0].toIntOrNull()?.let { it to (l.getOrNull(1)?.toLongOrNull() ?: 0L) } } else null
        if (src == "widget" && pct != shown?.first) tapsInVain = 0
        if (!isNews(pct, stored, shown, source(p) == "widget", first, staleCheck?.invoke() == true, droveAt, readAt(p), now)) {
            // (after a restart: what is stored is shown again, with its own time)
            if (first && nowPct == null) { nowPct = stored; nowKm = p.s(PreferenceKeys.EV_NOW_KM, "").toIntOrNull() }
            return
        }
        if (src == "widget") p.put(TAG_SHOWN, "$pct@$now")
        // no range in this reading: work it out from the level, rather than keep an older one
        publish(p, pct, km ?: fallbackKm(p, pct), src, now)
    }

    /**
     * Whether the level [pct] a widget shows is a new reading. [stored]: the level in use, read at [readAt] ([byWidget]: from the widget, not
     * from the car itself); [shown]: what the widget last showed that was new, and when; [first]: its first update after it was started, which
     * is the figure it already showed; [used] and [droveAt]: see [sameIsOld].
     */
    internal fun isNews(pct: Int, stored: Int?, shown: Pair<Int, Long>?, byWidget: Boolean, first: Boolean, used: Boolean, droveAt: Long, readAt: Long, now: Long): Boolean = when {
        // the car's own reading came after what the widget shows: the widget's old figure doesn't replace it
        shown != null && pct == shown.first && !byWidget && (first || droveAt > shown.second) -> false
        // (its time is kept: it used to be stamped as fresh after every restart, and the estimate jumped back)
        first && pct == stored -> false
        else -> pct != stored || !sameIsOld(used, droveAt, readAt, now)
    }

    /**
     * Whether a level that is the same as the last one is just the old one shown again: when 1 % or more was [used] since, and while the
     * car is on the road (a minute's drive takes less than 1 %, so an old figure used to count as new each time the widget was refreshed,
     * and the level stood still). Once it has stood for a while, the same figure is a new reading.
     */
    internal fun sameIsOld(used: Boolean, droveAt: Long, readAt: Long, now: Long): Boolean = used || (droveAt > readAt && now - droveAt < 10 * 60_000L)

    /** The range in km the widget shows, e.g. "212 km" (its figures can be split into separate pieces of text, so they're joined first). */
    internal fun findKm(texts: List<String>): Int? {
        val re = Regex("(?<![\\d.,])(\\d{1,4})\\s*km\\b", RegexOption.IGNORE_CASE)
        for (m in re.findAll(texts.joinToString(" "))) { val v = m.groupValues[1].toIntOrNull() ?: continue; if (v in 0..1500) return v }
        return null
    }

    /** The first battery-looking percentage in the widget's text: "78 %", "78%", "Akku: 78 %", "SoC 78%". */
    internal fun findPct(texts: List<String>): Int? {
        val re = Regex("(?<![\\d.,])(\\d{1,3})(?:[.,]\\d)?\\s?%")
        // text that mentions the battery first, then any percentage
        // "Ladeziel 80 %" is a target, not the level: skip texts that say target or limit
        // a text naming a target or limit is never read as the level, also not in the search through all texts
        // (the word and its figure can be two pieces of text: then the figure after the word is the target)
        val plain = texts.filterIndexed { i, t -> val l = t.lowercase(); listOf("ziel", "limit", "target").none { l.contains(it) } && !(i > 0 && targetWord.matches(texts[i - 1].trim())) }
        val keyed = plain.filter { t -> val l = t.lowercase(); listOf("akku", "batter", "soc", "ladestand").any { l.contains(it) } }
        for (t in keyed + plain) {
            for (m in re.findAll(t)) { val v = m.groupValues[1].toIntOrNull() ?: continue; if (v in 0..100) return v }
        }
        // ("%63", as in Turkish)
        for (t in keyed + plain) Regex("%\\s?(\\d{1,3})(?![\\d.,])").find(t)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 0..100 }?.let { return it }
        return null
    }
    private val targetWord = Regex("((lade|akku|batterie)?-?(ziel|limit|grenze)|ziel-?(ladestand|soc)|max\\.? ladestand|(charg(e|ing) |battery )?(target|limit)|target (charge|level|soc|battery))\\s*:?", RegexOption.IGNORE_CASE)

    /** The out-of-sight widget: lays itself out at a home-screen size after every update and reads its text. */
    private class ReadingView(ctx: Context) : AppWidgetHostView(ctx) {
        var onRead: ((Int?, Int?) -> Unit)? = null
        override fun updateAppWidget(remoteViews: RemoteViews?) {
            super.updateAppWidget(remoteViews)
            main.post {
                try {
                    val w = (resources.displayMetrics.density * 320).toInt(); val h = (resources.displayMetrics.density * 180).toInt()
                    measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
                    layout(0, 0, w, h)
                    val texts = ArrayList<String>()
                    collect(this, texts)
                    lastTexts = texts.map { it.take(80) }.take(30)
                    val pct = findPct(texts); val km = findKm(texts)
                    if (pct != null) onRead?.invoke(pct, km)
                } catch (e: Exception) { softFail(e) }
            }
        }

        private fun collect(v: View, out: MutableList<String>) {
            if (v is TextView) v.text?.toString()?.takeIf { it.isNotBlank() }?.let { out += it }
            v.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out += it }
            if (v is ViewGroup) for (i in 0 until v.childCount) collect(v.getChildAt(i), out)
        }
    }
}
