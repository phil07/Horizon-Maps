package com.headunit.launcher

/** What Gemini and Google Assistant ask of a navigation app ("geo.action:?act=mute", developer.android.com/develop/devices/assistant). */
internal object VoiceActions {
    const val SCHEME = "geo.action"

    /** The address's parameters: "geo.action:?act=report_crash&accident_type=major". */
    fun params(uri: String): Map<String, String> = uri.substringAfter('?', "").split('&').mapNotNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 && it[0].isNotBlank() }?.let { it[0].lowercase() to it[1].lowercase() } }.toMap()

    /** The report a spoken one becomes; null when it isn't one. */
    fun report(p: Map<String, String>): String? = when (p["act"]) {
        "report_crash" -> "accident"
        "report_police" -> "police"
        "report_road_closure" -> "closed"
        "report_traffic" -> "traffic"
        "report_hazard" -> when (p["hazard_type"]) { "construction" -> "roadworks"; "vehicle" -> "breakdown"; else -> "hazard" }
        else -> null
    }

    /** Does what [uri] asks. False when the app can't. Main thread only. */
    fun run(n: NavEngine, uri: String): Boolean {
        val p = params(uri)
        fun say(t: String) { n.toast(t, 4000); n.speak(L.spoken { t }, true) }
        fun again() { n.dest?.let { n.startRoute(it, n.departMin, true, startNow = n.route != null && !n.previewing) } }
        fun avoid(key: String, on: Boolean, yes: String) { n.prefs.put(key, on); say(yes); again() }
        report(p)?.let { n.report(it); return true }
        val e = n.eta; val t = n.turn
        when (p["act"]) {
            "avoid_tolls" -> avoid(PreferenceKeys.AVOID_TOLL, true, Lang.t("Mautstraßen werden gemieden", "Avoiding toll roads"))
            "allow_tolls" -> avoid(PreferenceKeys.AVOID_TOLL, false, Lang.t("Mautstraßen sind wieder erlaubt", "Toll roads are allowed again"))
            "avoid_highways" -> avoid(PreferenceKeys.AVOID_MOTORWAY, true, Lang.t("Autobahnen werden gemieden", "Avoiding motorways"))
            "allow_highways" -> avoid(PreferenceKeys.AVOID_MOTORWAY, false, Lang.t("Autobahnen sind wieder erlaubt", "Motorways are allowed again"))
            "avoid_ferries" -> avoid(PreferenceKeys.AVOID_FERRY, true, Lang.t("Fähren werden gemieden", "Avoiding ferries"))
            "allow_ferries" -> avoid(PreferenceKeys.AVOID_FERRY, false, Lang.t("Fähren sind wieder erlaubt", "Ferries are allowed again"))
            "mute" -> n.prefs.put(PreferenceKeys.SOUND_MODE, 2)
            "unmute" -> { n.prefs.put(PreferenceKeys.SOUND_MODE, 0); say(Lang.t("Sprachansagen an", "Voice guidance on")) }
            "exit_navigation" -> n.endRoute()
            "route_overview" -> n.overview()
            "follow_mode", "go_back" -> n.recenter(true)
            "show_alternates" -> n.findAlternatives()
            "show_satellite" -> n.prefs.put(PreferenceKeys.SATELLITE, true)
            "hide_satellite" -> n.prefs.put(PreferenceKeys.SATELLITE, false)
            "show_traffic" -> n.prefs.put(PreferenceKeys.TRAFFIC, true)
            "hide_traffic" -> n.prefs.put(PreferenceKeys.TRAFFIC, false)
            "query_current_road" -> say(n.roadNow.ifBlank { Lang.t("Die Straße kenne ich gerade nicht", "I don't know the road right now") })
            "query_destination" -> say(n.dest?.name ?: Lang.t("Gerade läuft keine Route", "There's no route at the moment"))
            "eta", "time_to_destination", "distance_to_destination" -> say(if (e == null) Lang.t("Gerade läuft keine Route", "There's no route at the moment")
                else Lang.t("Ankunft um ${e.arrive}, noch ${Geo.fmtDur(e.secs)} und ${Geo.spoken(e.dist, n.imperial)}", "You'll arrive at ${e.arrive}, in ${Geo.fmtDur(e.secs)}, ${Geo.spoken(e.dist, n.imperial)} to go"))
            "query_next_turn", "distance_to_next_turn", "time_to_next_turn", "show_directions_list" -> if (t == null) say(Lang.t("Gerade läuft keine Route", "There's no route at the moment")) else say(Lang.t("In ${Geo.spoken(t.dist, n.imperial)}", "In ${Geo.spoken(t.dist, n.imperial)}") + listOf(t.tag, t.street).filter { it.isNotBlank() }.joinToString(", ", ", ").trimEnd(',', ' '))
            else -> { say(Lang.t("Das kann die App nicht", "The app can't do that")); return false }
        }
        return true
    }
}
