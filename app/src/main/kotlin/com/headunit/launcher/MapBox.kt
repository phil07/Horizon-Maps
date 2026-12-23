package com.headunit.launcher

/** A piece of the map, by its edges. */
internal data class MapBox(val south: Double, val west: Double, val north: Double, val east: Double) {
    operator fun contains(p: LL) = p.lat in south..north && p.lon in west..east
    operator fun contains(b: MapBox) = b.south >= south && b.north <= north && b.west >= west && b.east <= east
    fun touches(b: MapBox) = b.south <= north && b.north >= south && b.west <= east && b.east >= west
    /** This piece with [part] of its own size added on every side. */
    fun grown(part: Double): MapBox { val la = (north - south) * part; val lo = (east - west) * part; return MapBox(south - la, west - lo, north + la, east + lo) }
}
