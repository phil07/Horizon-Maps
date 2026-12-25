package com.headunit.launcher

import android.content.Context

/** Keeps the last crash in a file on the device, for Settings > About & backup and the problem report: from the app's screen and from Android Auto, which can run without it. */
internal object CrashLog {
    /** When the app's screen was started (0: only Android Auto is running). A crash in the first 25 seconds counts as "crashed while starting". */
    @Volatile var screenStartedAt = 0L
    private var on = false

    fun file(ctx: Context) = java.io.File(ctx.applicationContext.filesDir, "lastcrash.txt")

    /** Safe to call more than once. */
    @Synchronized fun install(ctx: Context) {
        if (on) return
        on = true
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            // (with the version and time, so a report left over from an older version can be told apart)
            try {
                val stamp = java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale.UK).format(java.util.Date())
                val where = if (screenStartedAt == 0L) " (Android Auto)" else ""
                file(app).writeText("Horizon Nav ${BuildConfig.VERSION_NAME} · $stamp$where\nThread ${t.name}\n" + android.util.Log.getStackTraceString(e).take(3000))
            } catch (x: Throwable) { }
            try {
                val boot = app.getSharedPreferences(CrashGuardPrefs.FILE, Context.MODE_PRIVATE)
                if (screenStartedAt > 0L && System.currentTimeMillis() - screenStartedAt < 25_000L) boot.edit().putInt(CrashGuardPrefs.START_FAILURES, boot.getInt(CrashGuardPrefs.START_FAILURES, 0) + 1).commit()
            } catch (x: Throwable) { }
            prev?.uncaughtException(t, e)
        }
    }
}
