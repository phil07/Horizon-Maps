package com.headunit.launcher

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock

/** Settings > Sound > Fewer words: one short direction for a turn (two on a motorway), always or while music or a podcast plays. Main thread. */
internal class LessTalk(private val n: NavEngine) {
    private val am by lazy { try { n.ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager } catch (e: Throwable) { null } }
    private var heardAt = 0L
    private var askedAt = 0L

    val on: Boolean get() = when (n.prefs.s(PreferenceKeys.LESS_TALK, "off")) { "always" -> true; "music" -> music(); else -> false }

    /** Something other than our own voice is playing, or was a moment ago (the gap between two songs). */
    private fun music(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - askedAt >= 1500L) {
            askedAt = now
            // (our own voice on the music channel isn't music; paused for the voice, the music still counts through [heardAt])
            if (!n.talking()) try { if (am?.isMusicActive == true) heardAt = now } catch (e: Throwable) { }
        }
        return heardAt > 0L && now - heardAt < HOLD_MS
    }

    companion object {
        private const val HOLD_MS = 20_000L
        /** How far before the turn its one call comes, in metres, at [speed] (m/s): about 12 seconds, in town never under 120 m. */
        fun callAt(speed: Double): Double = (speed * 12.0).coerceIn(120.0, 400.0)
        /** Whether the follow-up after [gap] metres comes too soon for a call of its own. */
        fun joined(gap: Double): Boolean = gap in 1.0..150.0
    }
}
