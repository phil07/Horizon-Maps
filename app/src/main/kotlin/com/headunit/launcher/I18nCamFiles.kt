package com.headunit.launcher

/** The names of the cameras from a loaded file ([CamFiles]) in the languages that had no words for them yet. */
internal object I18nCamFiles {
    private val t: Map<String, Pair<String, String>> get() = mapOf(
        "ta" to ("சராசரி வேகச் சோதனை" to "நடமாடும் வேக கேமரா"),
        "ko" to ("구간 단속" to "이동식 과속 카메라"),
        "te" to ("సగటు వేగ తనిఖీ" to "మొబైల్ స్పీడ్ కెమెరా"),
        "ca" to ("Radar de tram" to "Radar mòbil"),
        "sq" to ("Kontroll i shpejtësisë mesatare" to "Radar i lëvizshëm"),
    )
    fun rows(code: String): List<Pair<String, String>> = t[code]?.let { listOf("Average speed check" to it.first, "Mobile speed camera" to it.second) } ?: emptyList()
}
