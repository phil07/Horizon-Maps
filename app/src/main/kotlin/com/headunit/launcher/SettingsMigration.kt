package com.headunit.launcher

import java.util.Locale

/**
 * The app was rebuilt on another code base, where many settings have other names and a few have other units. [run] turns the stored
 * settings (or a backup) of the app from before into today's, once: the old names are gone afterwards, so there is nothing left to
 * do the next time. Settings that already have today's names are left alone.
 */
internal object SettingsMigration {
    /** Same meaning and same values, only another name. */
    private val renamed = mapOf(
        "turnArrowSize" to "turnarrow", "carTurnArrowSize" to "carturnarrow", "turn_card_color" to "turncardcolour",
        "tilt_wide" to "tiltwide", "tilt_tall" to "tilttall", "tilt_car" to "tiltcar", "northup_car" to "northupcar",
        "show_limits" to "showlimits", "limithow" to "limitchange_how", "limitSounds" to "limitsounds", "limitPopup" to "limitpopup",
        "saySlow" to "sayslowdown", "topSpeed" to "topspeed", "speed_alert_sound" to "speedalertsound", "speed_alert_bg" to "bgspeedalert",
        "speed_sign_big" to "speedswap", "cam_warn_mode" to "camhow", "cam_popup" to "campopup", "trafficBlend" to "blendtraffic",
        "media_controls" to "media_bar", "clean_view" to "cleanview", "search_fold" to "search_button", "clock_on_map" to "clockmap",
        "home_tile" to "homebtn", "work_tile" to "workbtn", "favmap" to "favsonmap", "routelimitsignsize" to "routelimsize",
        "services_motorway" to "svcmwonly", "voiceAsChime" to "voiceviaapp", "voiceBoost" to "voicegain", "carHideAfter" to "car_mapui_hide",
        "carCool" to "car_cool", "car_phone_battery" to "carphonebattery", "car_sound_idle" to "car_soundbtn", "liveFuelCost" to "livefuel",
        "heading_word" to "cruise_heading", "landmarks" to "landmarkdirs", "sharpbends" to "bendwarn", "headlightbeam" to "beam",
        "lightdest" to "arrivalplace", "simpler_route" to "prefer_simple", "lightsreversed" to "lampsinvert", "keeparrowside" to "arrowside",
        "curbarrival" to "arriveside", "avoid_cartrain" to "avoid_train", "fxrain" to "wxrain", "fxsnow" to "wxsnow", "fxfog" to "wxfog",
        "cambannoted" to "cambanseen", "charger_detour_min" to "evdetourmin", "auto_backup_folder" to "autobackupdir",
        "mainspeedside" to "speedside", "locatorRemoveWhite" to "locimgclear", "parkprompt2" to "parkprompt",
        "portraitLayout" to "portraitsheet", "roadworksWarn" to "roadworkswarn",
    )

    /** Sizes in percent whose slider has other ends now: today's name and range. */
    private val sizes = mapOf(
        "turnCardWidth" to ("turnwidth" to 60..130), "carTurnCardWidth" to ("carturnwidth" to 60..130),
        "turnCardHeight" to ("turnheight" to 70..130), "carTurnCardHeight" to ("carturnheight" to 70..130),
        "car_bar_height" to ("carbarheight" to 70..100), "carlimitsignsize" to ("carlimitsize" to 80..170),
    )

    /** Another name and other values: what each old value is today (values not listed are dropped, so today's default counts). */
    private val valued = mapOf(
        "voiceOut" to ("voiceout" to mapOf("auto" to "auto", "speaker" to "phone")),
        "offline_auto" to ("dataauto" to mapOf("off" to "off", "wifi" to "wifi", "any" to "always", "always" to "always")),
        "junction_zoom" to ("junctionzoom" to mapOf("further" to "-1", "off" to "0", "closer" to "1", "closest" to "2")),
        "carspeedpos" to ("speedposcar" to mapOf("bottom" to "bottom", "turn" to "middle", "top" to "top")),
        "driverText" to ("clustertext" to mapOf("smaller" to "-1", "normal" to "0", "larger" to "1", "largest" to "2")),
        // (the map's charger filter; "all" is left unset, as the charging planner would take slow chargers too)
        "chgfilterkw" to ("evminkw" to mapOf("22" to "22", "50" to "50", "150" to "150", "300" to "150")),
        "car_hide_search" to ("car_mapui" to mapOf("true" to "false", "false" to "true")),
    )

    /** The road name size of the phone in % of 20 pixels, on every screen; now in % of what suits the screen ([ScreenFit.roadNameBase]). */
    private const val ROAD_NAME = "roadnamesize"
    /** How sharp this device's screen is, for [ROAD_NAME]. */
    @Volatile var density = 1f

    /** Written by every version of the app from before (and by no other app). */
    private const val FROM_BEFORE = "arrowmerged"

    /** The networks ticked for "Only these providers", by their ids; today their names are typed in. */
    private const val ONLY_NETWORKS = "charger_only_ops"
    /** The former "Sun times on Android Auto" switch: one of the choices for the car screen's day and night now. */
    private const val CAR_SUN = "carsun"

    /** The sizes of a motorhome and a lorry were typed in, in metres and kilograms, under these names; each kind's are now its own settings, in cm and tonnes x 10. */
    private val measures = listOf("camper" to listOf("camperh", "camperw", "camperl", "campert", "camperaxle"), "lorry" to listOf("lorryh", "lorryw", "lorryl", "lorryt", "lorryaxle"))
        .flatMap { (kind, now) -> listOf("h" to 100.0, "w" to 100.0, "l" to 100.0, "kg" to 0.01, "axlekg" to 0.01).mapIndexed { i, (what, by) -> "veh_${kind}_$what" to (now[i] to by) } }.toMap()
    /** What the app from before took for a size that wasn't filled in: 3.0 m, 2.3 m, 7 m, 3.5 t and 100 km/h, or for a lorry or trailer 2.6 m, 2.3 m, 12 m, 3 t and 80 km/h. */
    private val usual = mapOf("camper" to listOf("300", "230", "700", "35", "35", "100"), "lorry" to listOf("260", "230", "1200", "30", "30", "80"))
    private val tops = listOf("veh_camper_max", "veh_lorry_max", "veh_car_max")

    fun needed(all: Map<String, String>): Boolean =
        FROM_BEFORE in all || all.keys.any { it in measures || it in tops } || ONLY_NETWORKS in all || CAR_SUN in all || ROAD_NAME in all || typedNetworks(all) || all.keys.any { it in renamed || it in sizes || it in valued }

    /** Straight from the app from before. Settings brought up to date once have none of its names left, and their numbers mustn't be converted a second time. */
    private fun untouched(all: Map<String, String>) = FROM_BEFORE in all || all.keys.any { it in renamed || it in sizes || it in valued }

    /** The former "Only these providers" field: names that hid every other charger. */
    private fun typedNetworks(all: Map<String, String>) = !all["evproviders"].isNullOrBlank() && "evprovidersonly" !in all

    /** The settings [old] under today's names, with today's values; [old] itself when they are today's already. */
    fun run(old: Map<String, String>): Map<String, String> {
        if (!needed(old)) return old
        val out = LinkedHashMap(old)
        // (a value already saved under today's name is newer: it stays)
        fun move(from: String, to: String, value: (String) -> String?) {
            val v = out.remove(from) ?: return
            if (to !in out) value(v)?.let { out[to] = it }
        }
        fun change(key: String, value: (String) -> String?) { val v = out[key] ?: return; val n = value(v); if (n == null) out.remove(key) else out[key] = n }
        fun number(v: String) = v.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

        for ((from, to) in renamed) move(from, to) { it }
        for ((from, to) in sizes) move(from, to.first) { v -> v.toIntOrNull()?.coerceIn(to.second)?.toString() }
        for ((from, to) in valued) move(from, to.first) { v -> to.second[v] }
        // 100 % is another size today: 200 of before for the saved places, 115 for the hazard signs
        move("savedicon", "savediconsize") { v -> v.toIntOrNull()?.let { (it / 2).coerceIn(50, 250).toString() } }
        move("hazardsignsize", "hazsize") { v -> v.toIntOrNull()?.let { (it * 100 / 115).coerceIn(50, 300).toString() } }
        // avoid motorways: one choice was split into two switches, and the length of a short trip is in metres
        out.remove("avoid_motorway_mode")?.let { mode ->
            out["avoid_motorway"] = (mode == "always").toString()
            out["avoid_motorway_short"] = (mode == "short").toString()
        }
        move("avoid_motorway_km", "avoid_motorway_under") { v -> number(v)?.let { Math.round(it * (if (out["units"] == "imperial") 1609.344 else 1000.0)).toString() } }
        // the efficiency was km per kWh and is miles per kWh, the fuel use was litres per 100 km and is miles per (UK) gallon
        val before = untouched(old)
        if (before) {
            change("evmpk") { v -> number(v)?.let { String.format(Locale.US, "%.3f", it / 1.609344) } }
            change("fuelmpg") { v -> number(v)?.let { String.format(Locale.US, "%.2f", 282.481 / it) } }
        }
        // what the app from before had learned about the car's battery use; today's "evlearn" is a switch
        if (before) move("evlearn", "evlearned") { it.takeIf { v -> v.isNotBlank() } }
        move(ONLY_NETWORKS, "evproviders") { v ->
            val ids = v.split(',').map { it.trim() }
            ChargeOperators.all.filter { it.id in ids }.joinToString(", ") { it.aliases.first() }.takeIf { it.isNotEmpty() }
        }
        // the providers were chosen in two places: one list now, and a switch for showing only them
        if (typedNetworks(out)) {
            val (ids, rest) = ChargeOperators.split(out["evproviders"].orEmpty())
            out["evprefops"] = (out["evprefops"].orEmpty().split(',').filter { it.isNotBlank() } + ids).distinct().joinToString(",")
            out["evproviders"] = rest.joinToString(", ")
            out["evprovidersonly"] = "true"
        }
        move(ROAD_NAME, "roadnamepct") { v -> v.toIntOrNull()?.let { ScreenFit.roadNamePct(it, density)?.toString() } }
        // (it only counted while the screen followed the car)
        if (out.remove(CAR_SUN) == "true" && (out["cartheme"] ?: "car") == "car") out["cartheme"] = "sun"
        // choices that don't exist any more
        change("vehicle") { v -> if (v == "trailer") "lorry" else v }
        val kind = out["vehicle"].orEmpty()
        val top = number(old["veh_${kind}_max"].orEmpty())
        for ((from, to) in measures) move(from, to.first) { v -> number(v)?.let { Math.round(it * to.second).toString() } }
        for (t in tops) out.remove(t)
        // (only straight from the app from before: later the sizes left empty are today's own)
        if (before) usual[kind]?.let { u ->
            for ((i, k) in measures.values.map { it.first }.filter { it.startsWith(kind) }.withIndex()) if (k !in out) out[k] = u[i]
            if ("top_speed" !in out) { out["top_speed"] = Math.round(top ?: u[5].toDouble()).toString(); out["top_speed_unit"] = "kmh" }
        }
        change("lanestyle") { v -> v.takeIf { it != "hero" } }
        change("carspeedstyle") { v -> v.takeIf { it != "normal" } }
        change("voicechan") { v -> when (v) { "notification" -> "notif"; "ringtone" -> "ring"; else -> v } }
        change("evminkw") { v -> if (v == "300") "150" else v }
        out.remove(FROM_BEFORE)
        return out
    }
}
