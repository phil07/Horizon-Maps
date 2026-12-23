package com.headunit.launcher

/** The neon look's colours to choose from (Settings › Screen & theme › Look). */
enum class NeonAccent(val id: String, val hex: String) {
    YELLOW("yellow", "#FCEE0A"), CYAN("cyan", "#19F0FF"), MAGENTA("magenta", "#FF3CCB");

    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: YELLOW }
}

/** The neon look's colour while that look is on, else null. */
fun Prefs.neon(): NeonAccent? = if (s(PreferenceKeys.LOOK, "standard") == "neon") NeonAccent.of(s(PreferenceKeys.NEON_ACCENT, "yellow")) else null

/** The map's colours: the theme [base] and, with [custom], own colours on top for [day] and [night] (see [CustomLook]). */
data class MapColours(val base: String, val custom: Boolean, val day: String, val night: String, val width: Int)

/** The map's colours as the settings say: the chosen theme, your own Custom one, or the neon look's dark city. */
fun Prefs.mapColours(): MapColours {
    if (neon() != null) return NEON_CITY
    val theme = s(PreferenceKeys.MAP_COLOURS, "horizon")
    if (theme != "custom") return MapColours(theme, false, "", "", 100)
    return MapColours(s(PreferenceKeys.CUSTOM_BASE, "mapbox"), true, s(PreferenceKeys.CUSTOM_DAY, ""), s(PreferenceKeys.CUSTOM_NIGHT, ""), i(PreferenceKeys.CUSTOM_ROUTE_W, 100))
}

internal const val NEON_LAND = "#070B16"

/** A dark blue city with glowing cyan roads, deep red buildings and a yellow route. */
internal val NEON_CITY: MapColours by lazy {
    val c = CustomLook.Spec(mapOf("land" to NEON_LAND, "water" to "#062A44", "green" to "#0A1C22", "roads" to "#0F5C6E", "main" to "#19B4C8", "buildings" to "#4A1020"), "#FCEE0A").toJson()
    MapColours("horizon", true, c, c, 100)
}

/** Gives the map these colours. */
fun MapBinding.setColours(c: MapColours) { setColours(c.base); setCustom(c.custom, c.day, c.night, c.width) }
