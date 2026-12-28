package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class LangUsTest {
    @Test fun myOwnEnglishTextsGetTheAmericanWords() {
        for ((en, us) in mapOf("Roadworks" to "Road work", "App colours" to "App colors", "Announce no overtaking for lorries" to "Announce no overtaking for trucks", "Lorry bays" to "Truck bays",
            "Looking for car parks and connections" to "Looking for parking lots and connections", "Motorways are allowed again" to "Highways are allowed again", "over three and a half tonnes on motorways" to "over three and a half metric tons on highways",
            "50 kilometres per hour" to "50 kilometers per hour", "Turn at Grey Street" to "Turn at Grey Street", "Toilets" to "Restrooms", "parametres" to "parametres")) assertEquals(us, Lang.swap(en))
    }
}
