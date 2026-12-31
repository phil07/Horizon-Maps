package com.headunit.launcher

/** The turn after the next one, in words. */
object ThenTurn {
    /** "Then left in 120 m · Mill Lane": the turn after, how far on from the first one it comes ([gap] metres, 0: not known) and its road (#887). */
    fun words(maneuver: String, exit: Int, street: String, gap: Double, imperial: Boolean): String {
        val turn = Geo.maneuverText(maneuver, exit)
        if (gap <= 0.0) return L.t("Then {0}", turn + (if (street.isNotBlank()) L.t(" onto {0}", street) else ""))
        return L.t("Then {0} in {1}", turn, Geo.fmtDist(gap, imperial)) + (if (street.isNotBlank()) " · $street" else "")
    }

    /** The same with only the road, for a roundabout, whose exit is in its picture. */
    fun road(street: String, gap: Double, imperial: Boolean): String =
        if (gap <= 0.0) L.t("Then {0}", street) else L.t("Then {0} in {1}", street, Geo.fmtDist(gap, imperial))
}
