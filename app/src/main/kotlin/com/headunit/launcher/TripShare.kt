package com.headunit.launcher

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The server behind a shared trip: a link to a web page that shows where you are, when you arrive and how far it still is. The page shows
 * the trip as over once you arrive, stop sharing, or after 30 minutes without an update. Only this app holds the key that can update it.
 */
internal class TripServer(private val base: String, private val device: String) {
    class Link(val id: String, val key: String, val url: String)
    /** Where the trip stands: position, heading (-1 unknown), arrival (epoch ms) and the metres left. */
    class Now(val pos: LL, val heading: Double, val eta: Long, val left: Double)

    fun create(name: String, now: Now): Link {
        val o = JSONObject(post("/v1/trips", json(now).put("name", name.take(40)), null))
        val id = o.optString("id"); val key = o.optString("key")
        if (!id.matches(ID) || key.isBlank()) throw IOException("bad answer")
        return Link(id, key, "$base/t/$id")
    }

    /** False when the server says the trip is gone or over. */
    fun update(l: Link, now: Now): Boolean = send(l, json(now))
    fun end(l: Link): Boolean = send(l, JSONObject().put("end", true))

    private fun send(l: Link, body: JSONObject): Boolean =
        try { post("/v1/trips/${l.id}", body, l.key); true } catch (e: Gone) { false }

    private class Gone : IOException()

    private fun post(path: String, body: JSONObject, key: String?): String =
        Http.text(base + path, "POST", body.toString(), "application/json", mapOf("X-Device" to device) + (key?.let { mapOf("X-Trip-Key" to it) } ?: emptyMap()),
            connectMs = 8000, readMs = 8000, what = "Trip sharing", errors = { code, _ -> if (key != null && (code == 404 || code == 409)) Gone() else IOException("HTTP $code") })

    companion object {
        private val ID = Regex("[A-Za-z0-9]+")
        fun json(n: Now): JSONObject = JSONObject().put("lat", n.pos.lat).put("lon", n.pos.lon).put("heading", if (n.heading >= 0) n.heading else -1.0)
            .put("eta", n.eta).put("rem", Math.round(n.left))
    }
}

/** Sharing the trip under way as a live link, kept up to date every 30 seconds until the route ends. Main thread. */
internal class TripShare(private val n: NavEngine) {
    /** The link while sharing, else null. */
    var url by mutableStateOf<String?>(null); private set
    private var link: TripServer.Link? = null
    private var sentAt = 0L
    private var busy = false

    /** Whether "Share ETA" makes a live link: there's a server, and it isn't switched off in Settings. */
    val on get() = BuildConfig.TRIP_SERVER.isNotBlank() && n.prefs.b(PreferenceKeys.TRIP_LIVE, true)

    private fun server(): TripServer {
        val id = n.prefs.s(PreferenceKeys.TRIP_DEVICE, "").ifBlank { java.util.UUID.randomUUID().toString().also { n.prefs.put(PreferenceKeys.TRIP_DEVICE, it) } }
        return TripServer(BuildConfig.TRIP_SERVER, id)
    }

    private fun here(f: Fix) = TripServer.Now(f.pos, f.heading, System.currentTimeMillis() + ((n.eta?.secs ?: 0.0) * 1000).toLong(), n.eta?.dist ?: 0.0)

    /** Makes the link, or takes the running one, and hands the message with it over: to the share menu, or from the car to the phone. */
    fun start(fromCar: Boolean = false) {
        if (url != null) { hand(fromCar); return }
        val r = n.route
        if (r == null || n.previewing) { n.toast(Lang.t("Erst eine Route starten", "Start a route first"), 2500); return }
        val f = n.fix ?: run { n.toast(L.t("Waiting for GPS"), 2500); return }
        if (n.simMode != 0) { n.toast(Lang.t("In der Demo gibt es nichts zu teilen", "Nothing to share in the demo"), 2500); return }
        if (busy) return
        busy = true
        val to = n.dest; val sv = server(); val name = n.prefs.s(PreferenceKeys.TRIP_NAME, "").trim(); val now = here(f)
        n.scope.launch {
            val l = withContext(Dispatchers.IO) { try { sv.create(name, now) } catch (e: Exception) { softFail(e); null } }
            busy = false
            if (l == null) n.toast(Lang.t("Der Live-Link konnte nicht erstellt werden", "The live link couldn't be made"), 3500)
            // (the trip ended while the server was asked)
            else if (n.route == null || n.dest !== to) finish(sv, l)
            else { link = l; url = l.url; sentAt = System.currentTimeMillis(); hand(fromCar) }
        }
    }

    /** Ends sharing: the page shows the trip as over straight away. */
    fun stop(quiet: Boolean = false) {
        val l = link ?: return
        link = null; url = null
        n.ctx.getSystemService(NotificationManager::class.java).cancel(NOTE)
        finish(server(), l)
        if (!quiet) n.toast(Lang.t("Teilen beendet", "Stopped sharing"), 2500)
    }

    private fun finish(sv: TripServer, l: TripServer.Link) { n.scope.launch(Dispatchers.IO) { try { sv.end(l) } catch (e: Exception) { softFail(e) } } }

    /** With every position: sends it on when the last one is 30 seconds old. */
    fun tick(f: Fix) {
        val l = link ?: return
        val t = System.currentTimeMillis()
        if (t - sentAt < 30_000L || n.simMode != 0) return
        sentAt = t
        val sv = server(); val now = here(f)
        n.scope.launch {
            val there = withContext(Dispatchers.IO) { try { sv.update(l, now) } catch (e: Exception) { softFail(e); true } }
            if (!there && link === l) { link = null; url = null }
        }
    }

    private fun hand(fromCar: Boolean) {
        val u = url ?: return
        val to = n.prefs.s(PreferenceKeys.ETA_NUMBER, "")
        val menu = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message(n.eta?.arrive, u)), L.t("Send arrival time"))
        // (someone chosen in Settings: straight to a message to them)
        val go = (if (to.isBlank()) menu else Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:" + android.net.Uri.encode(to))).putExtra("sms_body", message(n.eta?.arrive, u)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!fromCar) for (i in listOf(go, menu.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) try { n.ctx.startActivity(i); return } catch (e: Exception) { softFail(e) }
        // the car screen has no share menu: a notification on the phone opens it
        val nm = n.ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, Lang.t("Ankunft teilen", "Sharing your arrival"), NotificationManager.IMPORTANCE_HIGH))
        val tap = android.app.PendingIntent.getActivity(n.ctx, NOTE, go, android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(NOTE, android.app.Notification.Builder(n.ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav)
            .setContentTitle(Lang.t("Dein Live-Link ist bereit", "Your live link is ready")).setContentText(Lang.t("Antippen, um ihn zu senden", "Tap to send it"))
            .setContentIntent(tap).setAutoCancel(true).build())
        n.toast(if (nm.areNotificationsEnabled()) Lang.t("Link erstellt: auf dem Handy antippen und senden", "Link made: tap it on your phone to send it")
            else Lang.t("Zum Senden braucht die App am Handy die Benachrichtigungs-Erlaubnis", "To send it, allow the app's notifications on your phone"), 4000)
    }

    companion object {
        private const val CHANNEL = "tripshare"
        private const val NOTE = 7301

        fun message(arrive: String?, url: String): String =
            (if (arrive != null) Lang.t("Ich bin unterwegs, Ankunft etwa $arrive.", "I'm on my way, arriving about $arrive.") else Lang.t("Ich bin unterwegs.", "I'm on my way.")) +
                Lang.t(" Hier siehst du live, wo ich gerade bin: ", " See where I am, live: ") + url
    }
}
