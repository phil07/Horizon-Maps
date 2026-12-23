package com.headunit.launcher

import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

/** The voice for the spoken directions: the best one installed, the phone's own choice, or one picked in Settings > Sound & voice. */
internal class VoiceChoice(private val prefs: Prefs) {
    private var keptFor = ""
    private var kept: Voice? = null

    /** The installed voices for [loc]'s language, best first; ones that work with no signal before online ones of the same quality. */
    fun installed(t: TextToSpeech, loc: Locale): List<Voice> = try {
        t.voices.orEmpty().filter { sameLanguage(it.locale, loc) && it.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true }
            .sortedWith(compareByDescending<Voice> { it.quality }.thenBy { it.isNetworkConnectionRequired }.thenBy { it.name })
    } catch (e: Exception) { softFail(e); emptyList() }

    /** Called after the language was set to [loc] (which goes back to the phone's voice): puts the chosen voice on. */
    fun apply(t: TextToSpeech, loc: Locale) {
        val want = prefs.s(PreferenceKeys.TTS_VOICE, "")
        if (want == SYSTEM) return
        try {
            // (asked once per choice: the list of voices is slow to get)
            val key = "$want|$loc"
            if (key != keptFor) {
                val all = installed(t, loc); val own = t.voice
                kept = all.firstOrNull { it.name == want } ?: all.firstOrNull { !it.isNetworkConnectionRequired && sameCountry(it.locale, countryFor(loc, all.map { v -> v.locale }, own?.locale)) }
                    ?.takeIf { own == null || it.quality > own.quality || !sameCountry(it.locale, own.locale) }
                if (all.isNotEmpty()) keptFor = key
            }
            kept?.let { t.voice = it }
        } catch (e: Exception) { softFail(e) }
    }

    private fun sameLanguage(a: Locale, b: Locale) = try { a.isO3Language == b.isO3Language } catch (e: Exception) { a.language == b.language }

    companion object {
        const val SYSTEM = "system"

        // (some engines give the country as three letters: BRA)
        private fun country(l: Locale) = try { l.isO3Country } catch (e: Exception) { l.country }.uppercase()
        internal fun sameCountry(a: Locale, b: Locale) = country(a).take(3).let { x -> val y = country(b); x == y || a.country.equals(b.country, true) }

        /**
         * The locale whose country the voice is to be from: the one asked for ([loc]) where there is a voice for it among [there] (some
         * engines answer Brazilian Portuguese with Portugal's voice although they have both, original #703), else the engine's own.
         */
        internal fun countryFor(loc: Locale, there: List<Locale>, own: Locale?): Locale = if (own == null || there.any { sameCountry(it, loc) }) loc else own
    }
}
