package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SatTileCacheTest {
    @Test fun bboxOfWholeWorldTile() = assertEquals("-20037508.343,-20037508.343,20037508.343,20037508.343", SatTileCache.bbox(0, 0, 0))

    @Test fun stateTileAddressAsksTheWmsForTheTilesBox() {
        val u = SatTileCache.upstream("de-he", 16, 34343, 22300)!!
        assertTrue(u.startsWith("https://gds-srv.hessen.de/"))
        assertTrue(u.contains("BBOX=" + SatTileCache.bbox(16, 34343, 22300)))
        assertNull(SatTileCache.upstream("de-xx", 1, 0, 0))
        assertTrue(SatTileCache.upstream(SatTileCache.EOX, 10, 1, 2)!!.endsWith("/10/2/1.jpg"))
    }

    @Test fun corridorCoversRouteWithoutGaps() {
        // about 2 km east-west near Darmstadt: at zoom 16 (about 390 m tiles) a 600 m wide strip is a few tiles high
        val t = SatTileCache.corridor(listOf(LL(49.87, 8.64), LL(49.87, 8.668)), 16, 300.0)
        val xs = t.map { (it shr 32).toInt() }.toSet()
        assertEquals((xs.minOrNull()!!..xs.maxOrNull()!!).toSet(), xs)
        assertTrue(t.size in 10..60)
    }

    @Test fun aRoutesPhotosStartWithTheFarOutOnesAndHaveALimit() {
        val short = listOf(LL(49.87, 8.64), LL(49.87, 8.668))
        val jobs = SatTileCache.routeTiles(short, states = true, eox = true)
        assertEquals(SatTileCache.EOX to SatTileCache.EOX_MIN_ZOOM, jobs.first().first to jobs.first().second)
        assertTrue(jobs.any { it.first == "de-he" && it.second == SatTileCache.ROUTE_MAX_ZOOM })
        assertTrue(SatTileCache.routeTiles(short, states = false, eox = true).all { it.first == SatTileCache.EOX })
        assertEquals(SatTileCache.ROUTE_MAX_TILES, SatTileCache.routeTiles(listOf(LL(53.55, 10.0), LL(48.14, 11.57)), states = true, eox = true).size)
    }
}
