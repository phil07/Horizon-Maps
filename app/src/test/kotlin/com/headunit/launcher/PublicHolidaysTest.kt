package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class PublicHolidaysTest {
    private val list = """[{"date":"2027-01-01","localName":"Neujahr","name":"New Year's Day","global":true,"counties":null,"types":["Public"]},
        {"date":"2027-01-06","localName":"Heilige Drei Könige","name":"Epiphany","global":false,"counties":["DE-BW","DE-BY","DE-ST"],"types":["Public"]},
        {"date":"2027-08-02","localName":"August Bank Holiday","name":"August Bank Holiday","global":true,"counties":null,"types":["Bank"]},
        {"date":"2027-10-31","localName":"Reformationstag","name":"Reformation Day","global":false,"counties":["DE-BB","DE-MV","DE-SN","DE-ST","DE-TH","DE-HB"],"types":["Public"]},
        {"date":"2027-12-26","localName":"Stephanstag","name":"St. Stephen's Day","global":false,"counties":["CH-ZH"],"types":["Public"]}]"""

    @Test fun labels() {
        L.set("de")
        try {
            assertEquals(listOf("Neujahr", "Heilige Drei Könige (Baden-Württemberg, Bayern, Sachsen-Anhalt)", "Reformationstag (nur regional)", "Stephanstag (nur regional)"),
                PublicHolidays.parse(list).map { PublicHolidays.label(it) })
        } finally { L.set("en") }
    }

    @Test fun nothingForACountryItDoesNotHave() = assertEquals(emptyList<PublicHolidays.Day>(), PublicHolidays.parse(""))
}
