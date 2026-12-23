package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class VoiceChoiceTest {
    private val br = Locale("pt", "BR"); private val pt = Locale("pt", "PT")

    @Test fun theCountryAskedForComesFirst() {
        assertEquals(br, VoiceChoice.countryFor(br, listOf(pt, br), pt))
        assertEquals(Locale.GERMANY, VoiceChoice.countryFor(Locale.GERMANY, listOf(Locale("de", "AT"), Locale.GERMANY), Locale.GERMANY))
    }

    @Test fun otherwiseTheEnginesOwn() {
        assertEquals(pt, VoiceChoice.countryFor(br, listOf(pt), pt)); assertEquals(br, VoiceChoice.countryFor(br, emptyList(), null))
    }

    @Test fun threeLetterCountriesCount() {
        assertTrue(VoiceChoice.sameCountry(Locale("por", "BRA"), br)); assertFalse(VoiceChoice.sameCountry(Locale("por", "PRT"), br))
    }
}
