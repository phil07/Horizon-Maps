package com.headunit.launcher

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Roads shut off, plus codes, street photos, reviews, park and ride, map notes and the places on several devices. The answers read are real ones (25 December 2026). */
class MapAndPlacesTest {
    private fun file(name: String) = javaClass.getResourceAsStream("/places/$name")!!.reader().readText()
    private val munich = LL(48.1374, 11.5755)

    // ---- roads shut off ----

    @Test fun blocksKeepTheirPlaceNameAndEnd() {
        val l = RoadBlocks.read(RoadBlocks.text(listOf(RoadBlocks.Block(munich, "Tal", 5L), RoadBlocks.Block(LL(1.5, 2.5), "", 0L))))
        assertEquals(listOf("Tal" to 5L, "" to 0L), l.map { it.name to it.until }); assertEquals(munich, l[0].pos)
        assertTrue(RoadBlocks.read("nonsense").isEmpty()); assertTrue(RoadBlocks.read("").isEmpty())
    }

    @Test fun onlyBlocksOnTheWayCount() {
        val from = LL(48.0, 11.0); val to = LL(48.0, 12.0)
        fun b(lat: Double, lon: Double) = RoadBlocks.Block(LL(lat, lon), "$lat,$lon", 0L)
        val near = RoadBlocks.near(listOf(b(48.1, 11.5), b(48.0, 11.5), b(52.5, 13.4), b(48.0, 12.0002)), listOf(from, to))
        assertEquals(listOf("48.0,11.5", "48.1,11.5"), near.map { it.name })
        assertTrue(RoadBlocks.near(listOf(b(48.0, 11.5)), listOf(from)).isEmpty())
        val (sw, ne) = RoadBlocks.box(b(48.0, 11.5)); assertEquals(56.0, Geo.dist(sw, ne), 2.0)
    }

    // ---- plus codes (the examples are from Google's own test list) ----

    @Test fun plusCodesAreRead() {
        fun near(a: LL?, lat: Double, lon: Double) { assertNotNull(a); assertEquals(lat, a!!.lat, 0.0002); assertEquals(lon, a.lon, 0.0002) }
        near(PlusCode.at(PlusCode.find("8FVC2222+22")!!, null), 47.0000625, 8.0000625)
        near(PlusCode.at(PlusCode.find("7FG49QCJ+2VX")!!, null), 20.3701125, 2.7822344)
        near(PlusCode.at(PlusCode.find("9q9v3phg+xw")!!, null), 57.0799375, 137.7273125)
        near(PlusCode.at(PlusCode.find("4M2Q7F9F+F8M")!!, null), -49.7312875, 95.473297)
        val t = PlusCode.find("4HPG+XQ München")!!; assertTrue(t.short); assertEquals("München", t.town)
        assertTrue(Geo.dist(PlusCode.at(t, munich)!!, munich) < 4_000.0)
        for (s in listOf("Tal 12", "C++ Weg", "030+1234", "A8+A99", "Hauptstr. 5+6", "+49 89 1234")) assertNull(s, PlusCode.find(s))
    }

    @Test fun aShortCodeIsTheNearestOne() {
        fun check(short: String, lat: Double, lon: Double, whole: String) {
            val a = PlusCode.at(PlusCode.find(short)!!, LL(lat, lon))!!; val b = PlusCode.at(PlusCode.find(whole)!!, null)!!
            assertEquals(short, b.lat, a.lat, 1e-6); assertEquals(short, b.lon, a.lon, 1e-6)
        }
        // (the place asked from lies in the square south, north, east and west of the one meant)
        check("2GGG+GG", 46.976, 8.526, "8FVC2GGG+GG"); check("XGGG+GG", 47.026, 8.526, "8FRCXGGG+GG")
        check("GXGG+GG", 46.526, 8.026, "8FR9GXGG+GG"); check("G2GG+GG", 46.526, 7.976, "8FRCG2GG+GG")
        check("9QCJ+2VX", 51.3852125, -1.217765625, "9C3W9QCJ+2VX"); check("9QCJ+2VX", 51.3701125, -1.232865625, "9C3W9QCJ+2VX")
    }

    // ---- street photos ----

    @Test fun thePhotoThatLooksAtThePlaceIsTaken() {
        val all = StreetPhoto.panoramax(file("panoramax.json"))
        assertEquals(4, all.size); assertTrue(all.all { it.image.startsWith("https://") && it.date.length == 10 && it.licence.isNotEmpty() })
        // (some pictures don't say which way they look, or go by an address)
        val odd = StreetPhoto.panoramax("""{"features":[{"geometry":{"coordinates":[2.0,48.0]},"assets":{"sd":{"href":"https://x/sd.jpg"}},"properties":{"view:azimuth":null,"geovisio:producer":"who@example.com"}}]}""").single()
        assertEquals("who", odd.by); assertTrue(odd.azimuth < 0); assertFalse(odd.round)
        fun f(lat: Double, lon: Double, az: Double, round: Boolean = false) = StreetPhoto.Photo(LL(lat, lon), az, round, "", "", "", "", "")
        val p = LL(48.0, 11.0)
        val away = f(47.9999, 11.0, 180.0); val at = f(47.9998, 11.0, 10.0)
        assertEquals(at, StreetPhoto.best(listOf(away, at), p)); assertNull(StreetPhoto.best(listOf(away), p))
        // (all the way round: north is in the middle of a picture that looks north, east a quarter further right, south at its edge)
        assertEquals(0.5, StreetPhoto.middle(f(47.9999, 11.0, 0.0, true), p), 0.01); assertEquals(0.25, StreetPhoto.middle(f(47.9999, 11.0, 90.0, true), p), 0.01)
    }

    // ---- reviews ----

    @Test fun reviewsOfThatPlaceOnly() {
        val r = PlaceRatings.of(file("mangrove.json"), "Brandenburger Tor")!!
        assertEquals(5.0, r.stars, 0.01); assertEquals(1, r.count); assertEquals("Unglaublich schön", r.opinion)
        assertNull(PlaceRatings.of(file("mangrove.json"), "Hotel Adlon"))
    }

    // ---- park and ride ----

    @Test fun theFirstConnectionToArrive() {
        val r = ParkRide.first(file("transitous.json"))!!
        assertEquals(listOf("U6"), r.lines); assertEquals(33 * 60_000L, r.end - r.start); assertEquals(17 * 60L, r.walkSecs)
        assertNull(ParkRide.first("{\"itineraries\":[]}"))
    }

    @Test fun carParksOnTheWayIn() {
        fun s(lat: Double, lon: Double, n: Int = 100) = ParkRide.Spot(LL(lat, lon), "$lat", n, false)
        val from = LL(48.6, 11.5755)
        val got = ParkRide.pick(listOf(s(48.21, 11.58), s(48.28, 11.58), s(48.17, 11.57), s(48.02, 11.57), s(48.138, 11.576)), from, munich).map { it.name }
        assertEquals(setOf("48.21", "48.28", "48.17"), got.toSet())
        val e = JSONArray("""[{"type":"way","center":{"lat":48.2,"lon":11.6},"tags":{"park_ride":"yes","name":"A","capacity":"1200","fee":"yes"}},{"type":"node","lat":48.2,"lon":11.6,"tags":{"park_ride":"yes","access":"private"}},{"type":"way","tags":{"park_ride":"yes"}}]""")
        assertEquals(listOf(Triple("A", 1200, true)), ParkRide.read(e).map { Triple(it.name, it.spaces, it.fee) })
    }

    @Test fun aNoteIsWrittenAsAForm() = assertEquals("lat=48.137400&lon=11.575500&text=Hier+%26+dort%0A%0A%28Horizon+Nav%2C+Android%29", OsmNote.body(munich, " Hier & dort "))

    // ---- places on several devices ----

    @Test fun theAddressOfTheFile() {
        val f = PlacesSync.FILE
        assertEquals("https://cloud.example.com/remote.php/dav/files/a%20b/$f", PlacesSync.address("cloud.example.com/", "a b"))
        assertEquals("https://cloud.example.com/nc/remote.php/dav/files/me/$f", PlacesSync.address("https://cloud.example.com/nc/index.php/apps/files/files?dir=/", "me"))
        assertEquals("https://nas.example.com:5006/home/orte/$f", PlacesSync.address("https://nas.example.com:5006/home/orte", "me"))
        for (bad in listOf("", "http://cloud.example.com", "https://me:pw@cloud.example.com", "cloud.example.com")) assertNull(bad, PlacesSync.address(bad, ""))
    }

    private fun place(n: String, la: Double, more: String = "") = """{"n":"$n","s":"","la":$la,"lo":11.0$more}"""
    private fun side(home: String = "", own: String = "", favs: String = "", tags: String = "") = PlacesSync.read(home, "", own, favs, tags)
    private fun merge(b: Map<String, String>, h: Map<String, String>, t: Map<String, String>) = PlacesSync.merge(b, h, t) { "Zuhause" }

    @Test fun settingsComeBackAsTheyWere() {
        val home = place("H", 48.0); val own = "[" + place("Oma", 48.1, ",\"l\":\"Oma\",\"g\":\"Familie\",\"h\":true") + "]"; val favs = "[" + place("F", 48.2) + "]"
        val m = side(home, own, favs, "{\"48.2000,11.0000\":\"Urlaub\"}")
        assertEquals(m, PlacesSync.parts(m).let { PlacesSync.read(it[0], it[1], it[2], it[3], it[4]) })
        assertEquals("{\"48.2000,11.0000\":\"Urlaub\"}", PlacesSync.parts(m)[4]); assertEquals(3, m.size); assertFalse(PlacesSync.parts(m)[3].contains("\"t\""))
        assertEquals(List(5) { "" }, PlacesSync.parts(emptyMap()))
    }

    @Test fun changesOfBothSidesAreKept() {
        val a = place("A", 48.1); val b = place("B", 48.2); val c = place("C", 48.3)
        val base = side(favs = "[$a,$b]")
        // here A was taken off, there C came
        assertEquals(side(favs = "[$b,$c]"), merge(base, side(favs = "[$b]"), side(favs = "[$a,$b,$c]")))
        // the first time: all of both, nothing deleted
        assertEquals(side(favs = "[$a,$c]"), merge(emptyMap(), side(favs = "[$a]"), side(favs = "[$c]")))
        // taken off there, changed here: it stays
        assertEquals(1, merge(side(favs = "[$a]"), side(favs = "[" + place("A2", 48.1) + "]"), emptyMap()).size)
    }

    @Test fun twoDifferentHomesAreBothKept() {
        val m = merge(emptyMap(), side(home = place("Here", 48.0)), side(home = place("There", 49.0)))
        assertTrue(m["home"]!!.contains("Here")); assertTrue(m["own:zuhause 2"]!!.contains("There")); assertEquals(2, m.size)
        // (and the round after that changes nothing more)
        assertEquals(m, merge(m, m, m))
    }

    @Test fun twoDevicesAndAServer() {
        var text: ByteArray? = null; var tag = 0; var clash = 1; val seen = ArrayList<String>()
        val srv = java.net.ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1"))
        Thread {
            while (!srv.isClosed) try {
                srv.accept().use { c ->
                    val i = c.getInputStream()
                    fun line(): String { val b = StringBuilder(); while (true) { val x = i.read(); if (x < 0 || x == 10) break; if (x != 13) b.append(x.toChar()) }; return b.toString() }
                    val method = line().substringBefore(' ')
                    val h = generateSequence { line().takeIf { it.isNotEmpty() } }.associate { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
                    val body = i.readNBytes(h["content-length"]?.toInt() ?: 0)
                    seen += method + " " + h["authorization"]
                    var code = 200
                    if (h["authorization"] != "Basic ok") code = 401
                    else if (method == "GET") { if (text == null) code = 404 }
                    else if (clash-- == 1 || (h["if-match"] ?: "\"$tag\"") != "\"$tag\"" || (h["if-none-match"] == "*" && text != null)) code = 412
                    else { text = body; tag++; code = 201 }
                    val out = if (code == 200) text!! else ByteArray(0)
                    c.getOutputStream().apply { write("HTTP/1.1 $code X\r\nETag: \"$tag\"\r\nContent-Length: ${out.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(out); flush() }
                }
            } catch (e: java.net.SocketException) { }
        }.apply { isDaemon = true }.start()
        try {
            val url = "http://127.0.0.1:${srv.localPort}/f.json"
            var one = side(favs = "[" + place("A", 48.1) + "]"); var two = side(favs = "[" + place("B", 48.2) + "]")
            val b1 = PlacesSync.round(url, "Basic ok", emptyMap(), { one }, { one = it })
            val b2 = PlacesSync.round(url, "Basic ok", emptyMap(), { two }, { two = it })
            assertEquals(2, two.size); assertEquals(two, b2)
            PlacesSync.round(url, "Basic ok", b1, { one }, { one = it }); assertEquals(two, one)
            // A is taken off on the second: it goes from the first too
            two = two.filterValues { !it.contains("\"A\"") }; PlacesSync.round(url, "Basic ok", b2, { two }, { two = it })
            PlacesSync.round(url, "Basic ok", b2, { one }, { one = it }); assertEquals(1, one.size)
            // nothing new: nothing is written
            val puts = seen.count { it.startsWith("PUT") }; PlacesSync.round(url, "Basic ok", one, { one }, { one = it }); assertEquals(puts, seen.count { it.startsWith("PUT") })
            assertTrue(try { PlacesSync.round(url, "Basic no", one, { one }, { one = it }); false } catch (e: PlacesSync.Failed) { true })
        } finally { srv.close() }
    }
}
