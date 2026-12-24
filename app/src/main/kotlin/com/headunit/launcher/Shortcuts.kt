package com.headunit.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon

/** Press and hold the app's icon: straight to Home, Work or one of the places you saved. The home-screen widget starts trips the same way. */
internal object Shortcuts {
    const val ACTION_GO = "com.headunit.launcher.GO"
    private const val MAX = 4

    /** Where a button goes: "home" or "work" are looked up when it's tapped, so they are right after you move. */
    class Goal(val id: String, val label: String, val place: Place)

    /** Home and Work, then the places you gave a name, then the favourites: each once. */
    fun goals(places: PlaceStore, max: Int): List<Goal> {
        val out = ArrayList<Goal>()
        fun add(id: String, label: String, p: Place) { if (out.size < max && out.none { Geo.dist(it.place.pos, p.pos) < 60 }) out += Goal(id, label, p) }
        places.slot("home")?.let { add("home", L.t("Home"), it) }
        places.slot("work")?.let { add("work", L.t("Work"), it) }
        for (c in places.customs()) add("place:" + c.label, c.label, c.place)
        for (f in places.favourites()) add("fav:%.5f,%.5f".format(java.util.Locale.US, f.pos.lat, f.pos.lon), f.name, f)
        return out
    }

    fun intent(ctx: Context, g: Goal): Intent = Intent(ctx, MainActivity::class.java).setAction(ACTION_GO).putExtra("id", g.id)
        .putExtra("name", g.place.name.ifBlank { g.label }).putExtra("lat", g.place.pos.lat).putExtra("lon", g.place.pos.lon)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    /** The place a tapped button means, or null when [i] isn't from one (taken off the intent, so it only counts once). */
    fun target(i: Intent?, places: PlaceStore): Place? {
        if (i?.action != ACTION_GO) return null
        i.action = Intent.ACTION_MAIN
        val id = i.getStringExtra("id").orEmpty()
        if (id == "home" || id == "work") places.slot(id)?.let { return it }
        val la = i.getDoubleExtra("lat", Double.NaN); val lo = i.getDoubleExtra("lon", Double.NaN)
        if (la !in -90.0..90.0 || lo !in -180.0..180.0) return null
        return Place(i.getStringExtra("name").orEmpty().ifBlank { L.t("Destination") }, "", LL(la, lo))
    }

    private var last = ""

    /** Puts the places on the app's icon again, when they have changed. Not on the main thread. */
    @Synchronized
    fun update(ctx: Context, prefs: Prefs) {
        try {
            val sm = ctx.getSystemService(ShortcutManager::class.java) ?: return
            val l = goals(PlaceStore(prefs), minOf(MAX, sm.maxShortcutCountPerActivity))
            val sig = L.lang + l.joinToString("|") { it.id + it.label + it.place.pos.lat + it.place.pos.lon }
            if (sig == last) return
            sm.dynamicShortcuts = l.mapIndexed { i, g ->
                ShortcutInfo.Builder(ctx, g.id).setShortLabel(g.label.take(20).ifBlank { "?" }).setLongLabel(g.label.take(40).ifBlank { "?" }).setRank(i)
                    .setIcon(Icon.createWithResource(ctx, when (g.id) { "home" -> R.drawable.ic_go_home; "work" -> R.drawable.ic_go_work; else -> R.drawable.ic_go_place }))
                    .setIntent(intent(ctx, g)).build()
            }
            last = sig
        } catch (e: Exception) { softFail(e) }
    }
}
