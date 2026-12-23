package com.headunit.launcher

/**
 * German sentences that name a place ("fahre nach Ladenburg", "Zwischenstopp beim Bäcker Kaiser"): read before the words are turned into
 * the English commands ([L.voiceToEnglish]), so nothing inside the place's name is translated.
 */
object GermanVoice {
    private const val GO = "(?:bitte )?(?:fahr(?:e)?(?: mich)?|navigier(?:e)?(?: mich)?|bring(?:e)?(?: mich)?|führ(?:e)?(?: mich)?|leite mich|route|ich will|ich möchte|wir fahren|zeig mir den weg)"
    private const val TO = "(?:nach|zu|zum|zur|in die|ins|in den|an den|an die)"
    private const val END = "(?:\\s+(?:fahren|bitte|hinzu|hinzufügen|ein|einfügen))*$"
    private val stops = listOf(
        Regex("^(?:zwischenziel|zwischenstopp|zwischenhalt|stopp)\\s+(?:(?:beim|bei|in|nach|zum|zur|zu|am|an)\\s+)?(.+?)$END"),
        Regex("^(?:füge?|setze?|nimm|mach)\\s+(?:noch\\s+)?(?:einen |ein |als )?(?:zwischenziel|zwischenstopp|zwischenhalt|stopp|halt)\\s+(?:(?:beim|bei|in|nach|zum|zur|zu|am|an)\\s+)?(.+?)$END"),
        Regex("^(?:fahre?|navigiere?|bringe?|führe?)?\\s*(?:mich\\s+)?(?:zusätzlich|auch noch|vorher noch|noch|auch)\\s+$TO\\s+(.+?)$END"),
    )
    private val go = Regex("^$GO\\s+$TO\\s+(.+?)$END")
    private val find = Regex("^(?:suche?(?: mal)?|such mir|finde?|zeige? mir|wo ist|wo gibt es)\\s+(?:nach\\s+)?(.+)$")
    /** Home, work, the car, a kind of place, and "the nearest …" are commands of their own. */
    private val own = Regex("^(?:hause|(?:der |meiner )?arbeit|büro|firma|auto|meinem auto|tankstelle|ladesäule|ladestation|raststätte|toilette|restaurant|parkplatz|parkhaus)$")
    private val nearby = Regex("(?:^|\\s)(?:nächste[nrsm]?|günstigste[nr]?|billigste[nr]?|eine[mnr]?|in der nähe)(?:\\s|$)")

    /** "stop:place" for a stop on the way, "search:place" for a place to go to, or null when it's none of these. [said] in lower case. */
    fun place(said: String): String? {
        val t = said.trim(' ', ',', '.', '?', '!')
        for (r in stops) r.find(t)?.let { m -> return m.groupValues[1].takeUnless { nearby.containsMatchIn(it) }?.let { "stop:$it" } }
        go.find(t)?.let { m -> return m.groupValues[1].takeUnless { own.matches(it) || nearby.containsMatchIn(it) }?.let { "search:$it" } }
        return null
    }

    /** "suche …", "zeig mir …": a place by name, once the words weren't a command. */
    fun lookFor(said: String): String? = find.find(said.trim(' ', ',', '.', '?', '!'))?.let { "search:" + it.groupValues[1] }
}
