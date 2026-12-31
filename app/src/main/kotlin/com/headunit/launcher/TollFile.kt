package com.headunit.launcher

import android.content.Context
import java.io.File

/**
 * A small file of toll prices: the one in the app, or a newer one from the project's page, looked for once a week at most (whether or not
 * that worked) and only when a route needs it. Tolls change every 1 January, and this way they're right again without a new version of
 * the app. [read] gives null for a file this version doesn't understand, [updated] the day its prices were last changed.
 */
internal class TollFile<T : Any>(private val name: String, private val read: (String) -> T?, private val updated: (T) -> String) {
    private var kept: T? = null
    private var lookedMs = 0L   // when this run of the app last looked (the file below tells for the runs before it)

    /** The prices to use, or null if they can't be read. Reads files: never on the main thread. */
    @Synchronized fun get(ctx: Context): T? {
        val file = File(ctx.filesDir, name)
        val lookedAt = File(ctx.filesDir, "$name.looked")   // (an empty file: its date is when a newer one was last looked for)
        val now = kept ?: listOfNotNull(
            try { ctx.assets.open(name).bufferedReader().use { it.readText() } } catch (e: Exception) { null },
            try { if (file.exists()) file.readText() else null } catch (e: Exception) { null },
        ).mapNotNull { read(it) }.maxByOrNull { updated(it) }.also { kept = it }
        // (a head unit can keep the app running for weeks: it looks again then too, not only when the app starts)
        val nowMs = System.currentTimeMillis()
        if (nowMs - (if (lookedMs > 0L) lookedMs else lookedAt.lastModified()) !in 0..WEEK_MS) {
            lookedMs = nowMs
            try { lookedAt.writeText("") } catch (e: Exception) { }
            kotlin.concurrent.thread(isDaemon = true, name = "toll-rates") { refresh(file) }
        }
        return now
    }

    private fun refresh(file: File) {
        try {
            val text = Http.text("https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPO}/main/app/src/main/assets/$name", maxBytes = 256 * 1024, what = "toll rates")
            val fresh = read(text) ?: return
            // (only a newer one takes the place of what's kept, in the file as in use)
            if (updated(fresh) <= (synchronized(this) { kept }?.let { updated(it) } ?: "")) return
            val tmp = File(file.path + ".tmp")
            tmp.writeText(text)
            tmp.renameTo(file)
            synchronized(this) { kept = fresh }
        } catch (e: Exception) { /* no signal: the prices it has are used, and it looks again in a week */ }
    }
    private companion object { const val WEEK_MS = 7 * 24 * 3600 * 1000L }
}
