package com.headunit.launcher

/** Which app a report comes from: Horizon, or Pusula Maps (through the report server). */
internal object I18nPartner {
    fun rows(code: String): List<Pair<String, String>> = WORDS[code]?.let { listOf("From Pusula Maps · {0}" to it, "From Horizon · {0}" to fromUs(code, it)) }.orEmpty()

    /** Our own drivers' reports, worded just as the other app's are. */
    private fun fromUs(code: String, theirs: String): String = if (code == "fr" || code == "ca") "D'Horizon · {0}" else theirs.replace("Pusula Maps", "Horizon")

    private val WORDS = mapOf(
        "nl" to "Van Pusula Maps · {0}",
        "de" to "Von Pusula Maps · {0}",
        "fr" to "De Pusula Maps · {0}",
        "es" to "De Pusula Maps · {0}",
        "esar" to "De Pusula Maps · {0}",
        "esmx" to "De Pusula Maps · {0}",
        "it" to "Da Pusula Maps · {0}",
        "pt" to "Do Pusula Maps · {0}",
        "ptbr" to "Do Pusula Maps · {0}",
        "pl" to "Z Pusula Maps · {0}",
        "th" to "จาก Pusula Maps · {0}",
        "ja" to "Pusula Maps から · {0}",
        "id" to "Dari Pusula Maps · {0}",
        "bg" to "От Pusula Maps · {0}",
        "sl" to "Iz Pusula Maps · {0}",
        "ro" to "De la Pusula Maps · {0}",
        "eu" to "Pusula Maps aplikaziotik · {0}",
        "zh" to "來自 Pusula Maps · {0}",
        "zhhk" to "來自 Pusula Maps · {0}",
        "zhs" to "来自 Pusula Maps · {0}",
        "el" to "Από το Pusula Maps · {0}",
        "cs" to "Z Pusula Maps · {0}",
        "fi" to "Lähde: Pusula Maps · {0}",
        "sk" to "Z Pusula Maps · {0}",
        "da" to "Fra Pusula Maps · {0}",
        "hr" to "Iz Pusula Maps · {0}",
        "bs" to "Iz Pusula Maps · {0}",
        "sr" to "Из Pusula Maps · {0}",
        "ms" to "Daripada Pusula Maps · {0}",
        "hu" to "Forrás: Pusula Maps · {0}",
        "tr" to "Pusula Maps üzerinden · {0}",
        "ar" to "من Pusula Maps · {0}",
        "he" to "מתוך Pusula Maps · {0}",
        "ur" to "Pusula Maps سے · {0}",
        "sv" to "Från Pusula Maps · {0}",
        "kn" to "Pusula Maps ನಿಂದ · {0}",
        "mr" to "Pusula Maps कडून · {0}",
        "nb" to "Fra Pusula Maps · {0}",
        "ru" to "Из Pusula Maps · {0}",
        "uk" to "Із Pusula Maps · {0}",
        "vi" to "Từ Pusula Maps · {0}",
        "ml" to "Pusula Maps-ൽ നിന്ന് · {0}",
        "ta" to "Pusula Maps இலிருந்து · {0}",
        "te" to "Pusula Maps నుండి · {0}",
        "ko" to "Pusula Maps 제보 · {0}",
        "ca" to "De Pusula Maps · {0}",
        "mk" to "Од Pusula Maps · {0}",
        "sq" to "Nga Pusula Maps · {0}",
    )
}
