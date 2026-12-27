package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test

class SignalFacingTest {
    private val o = LL(24.45, 54.38)
    private fun m(x: Double, y: Double) = LL(o.lat + y / 110574.0, o.lon + x / (Math.cos(Math.toRadians(o.lat)) * 111320.0))
    private fun road(one: Boolean, vararg v: Double) = SignalFacing.Road(DoubleArray(v.size) { i -> val p = m(v[i / 2 * 2], v[i / 2 * 2 + 1]); if (i % 2 == 0) p.lat else p.lon }, one)
    private fun same(want: Double, got: Double?) = assertEquals(0.0, Math.abs(((got!! - want) % 360 + 540) % 360 - 180), 2.0)

    @Test fun routeTurningRightAtTheLight() {
        val pts = listOf(m(0.0, -100.0), m(0.0, 0.0), m(80.0, 0.0)); val cum = doubleArrayOf(0.0, 100.0, 180.0)
        same(0.0, SignalFacing.onRoute(pts, cum, 100.0)); same(0.0, SignalFacing.onRoute(pts, cum, 90.0)); same(90.0, SignalFacing.onRoute(pts, cum, 150.0))
        same(0.0, SignalFacing.onRoute(pts, cum, 0.0))
    }

    @Test fun otherCarriagewayShowsItsBack() {
        val roads = listOf(road(true, 0.0, -100.0, 0.0, 100.0), road(true, -20.0, 100.0, -20.0, -100.0))
        same(0.0, SignalFacing.offRoute(m(0.0, -10.0), roads, m(0.0, -80.0)))
        same(180.0, SignalFacing.offRoute(m(-20.0, 20.0), roads, m(0.0, -80.0)))
    }

    @Test fun crossRoadAndFarSideFaceTheirOwnTraffic() {
        val roads = listOf(road(false, 0.0, -100.0, 0.0, 100.0), road(false, -100.0, 0.0, 100.0, 0.0)); val me = m(0.0, -80.0)
        same(0.0, SignalFacing.offRoute(m(0.0, -15.0), roads, me)); same(180.0, SignalFacing.offRoute(m(0.0, 15.0), roads, me))
        same(90.0, SignalFacing.offRoute(m(-20.0, 0.0), roads, me)); same(270.0, SignalFacing.offRoute(m(20.0, 0.0), roads, me))
        // right in the middle: towards you
        same(0.0, SignalFacing.offRoute(m(0.0, 0.0), roads, me)); same(180.0, SignalFacing.offRoute(m(0.0, 0.0), roads, m(0.0, 80.0)))
    }

    @Test fun sideRoadThatStopsShortAndNoJunction() {
        val side = listOf(road(false, 0.0, -100.0, 0.0, 100.0), road(false, 3.0, 0.0, 90.0, 0.0))
        same(180.0, SignalFacing.offRoute(m(0.0, 12.0), side, m(0.0, -80.0)))
        val plain = listOf(road(false, 0.0, 100.0, 0.0, -100.0))
        same(0.0, SignalFacing.offRoute(m(0.0, 0.0), plain, m(0.0, -80.0))); same(180.0, SignalFacing.offRoute(m(0.0, 0.0), plain, m(0.0, 80.0)))
        assertNull(SignalFacing.offRoute(m(50.0, 0.0), plain, null))
    }
}
