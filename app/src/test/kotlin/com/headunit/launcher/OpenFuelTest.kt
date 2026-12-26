package com.headunit.launcher

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenFuelTest {
    private fun rows(json: String, f: (InputStream, (OpenFuel.Row) -> Unit) -> Unit) = ArrayList<OpenFuel.Row>().also { l -> f(ByteArrayInputStream(json.toByteArray())) { l += it } }

    @Test fun danishCompanies() {
        val ok = rows("""{"items":[{"facility_number":1034,"street":"Bramhalevej","house_number":"2","postal_code":6100,"city":"Haderslev","coordinates":{"latitude":55.295925,"longitude":9.424641},"prices":[{"product_name":"Blyfri 95","price":13.49},{"product_name":"Svovlfri Diesel","price":14.69},{"product_name":"Oktan 100","price":15.99}]}]}""", OpenFuel::ok).single()
        assertEquals("OK", ok.name); assertEquals("Bramhalevej 2, Haderslev", ok.sub)
        assertEquals(listOf(1349.0, 1599.0, 1469.0), listOf(ok.price("E10"), ok.price("E5"), ok.price("B7"))); assertTrue(ok.price("LPG").isNaN())
        val sh = rows("""[{"stationId":"D820","brand":"Shell","street":"ØSTERGADE 1","houseNumber":null,"city":"GLUMSØ","coordinates":{"latitude":"55.353391","longitude":"11.691900"},"prices":[{"fuelType":"Autodiesel","octane":null,"productName":"V-Power Diesel","price":"15.79"},{"fuelType":"Autodiesel","productName":"FuelSave Diesel","price":"14.69"},{"productName":"V-Power","price":"16.09"}]}]""", OpenFuel::shell).single()
        assertEquals("Østergade 1, Glumsø", sh.sub); assertEquals("the plain diesel", 1469.0, sh.price("B7"), 0.01); assertTrue("only super sold", sh.price("E10").isNaN())
        val at = mapOf("c10105" to LL(57.04, 9.93), "q8001" to LL(55.06, 10.6))
        val ck = ArrayList<OpenFuel.Row>(); OpenFuel.circleK(ByteArrayInputStream("""{"sites":[{"id":"10105","name":"CIRCLE K SØNDERBRO","address":{"street":"Sønderbro 24","city":"Aalborg"},"fuelPrices":[{"displayName":"miles 95","price":13.59},{"displayName":"miles+ 95","price":14.49},{"displayName":"miles diesel","price":14.79}]},{"id":"9","name":"INGO X","address":{},"fuelPrices":[]}]}""".toByteArray()), at) { ck += it }
        assertEquals("one with no known place is left out", 1, ck.size); assertEquals(1449.0, ck[0].price("E5"), 0.01)
        val q = ArrayList<OpenFuel.Row>(); OpenFuel.q8(ByteArrayInputStream("""{"data":{"pageNumber":1,"stationsPrices":[{"stationId":"8001","stationName":"F24","address":"Dronningemaen 34 Svendborg 5700 Danmark","products":[{"productName":"GoEasy 95 E10","price":13.49},{"productName":"GoEasy 95 Extra E5","price":14.89},{"productName":"AdBlue","price":9.0}]}]}}""".toByteArray()), at) { q += it }
        assertEquals("Dronningemaen 34 Svendborg", q.single().sub); assertEquals(1349.0, q[0].price("E10"), 0.01); assertTrue(q[0].price("B7").isNaN())
        val oil = rows("""[{"station_id":4500250,"address":"Nørre Allé 12, 5610 Assens","gps":"55.2739 N, 9.9074 E","95E10":13.49,"updated":"x"}]""", OpenFuel::oil).single()
        assertEquals(LL(55.2739, 9.9074), oil.at); assertEquals("Nørre Allé 12, Assens", oil.sub)
    }

    @Test fun quebecPackedOrNot() {
        val j = """{"type":"FeatureCollection","metadata":{"total_stations":1},"features":[{"geometry":{"type":"Point","coordinates":[-79.019574,48.246759]},"properties":{"Name":"2642-4101 Québec Inc.","brand":"Shell","Address":"230 av. Murdoch, Rouyn-Noranda","Prices":[{"GasType":"Régulier","Price":"159.4¢","IsAvailable":true},{"GasType":"Super","Price":null,"IsAvailable":false},{"GasType":"Diesel","Price":"241.6¢","IsAvailable":true}]}}]}"""
        val z = ByteArrayOutputStream().also { o -> GZIPOutputStream(o).use { it.write(j.toByteArray()) } }.toByteArray()
        val packed = ArrayList<OpenFuel.Row>(); OpenFuel.quebec(OpenFuel.unpacked(ByteArrayInputStream(z))) { packed += it }
        for (r in listOf(packed.single(), rows(j) { i, o -> OpenFuel.quebec(OpenFuel.unpacked(i), o) }.single())) {
            assertEquals("Shell", r.name); assertEquals(159.4, r.price("E10"), 0.01); assertEquals("no super: the regular price", 159.4, r.price("E5"), 0.01); assertEquals(241.6, r.price("B7"), 0.01)
        }
        assertEquals("159.4¢", fmtFuelPrice(159.4, "¢"))
    }

    @Test fun croatiaMoldovaIceland() {
        val hr = rows("""{"postajas":[{"id":1,"naziv":"SLANO","adresa":"Banići 40","mjesto":"Banići","long":"42.798694","lat":"17.850944","cjenici":[{"id":5,"gorivo_id":10,"cijena":1.72},{"id":6,"gorivo_id":11,"cijena":1.64},{"id":7,"gorivo_id":12,"cijena":2.1}]},{"id":2,"naziv":"X","long":"","lat":"","cjenici":[]}],
            "gorivos":[{"id":10,"vrsta_goriva_id":2},{"id":11,"vrsta_goriva_id":1},{"id":12,"vrsta_goriva_id":20}],"vrsta_gorivas":[{"id":1,"vrsta_goriva":"Eurosuper 95 sa aditivima"},{"id":2,"vrsta_goriva":"Eurosuper 95 bez aditiva"},{"id":20,"vrsta_goriva":"Smjesa UNP za boce sadržaja 7.5kg"}]}""", OpenFuel::croatia).single()
        assertEquals(LL(42.798694, 17.850944), hr.at); assertEquals("the cheaper 95", 164.0, hr.price("E10"), 0.01); assertTrue("gas bottles aren't LPG", hr.price("LPG").isNaN())
        assertEquals(LL(46.0, 15.8), OpenFuel.croatianPlace("15.8", "46.0")); assertEquals(null, OpenFuel.croatianPlace("45° 39.4112' N", "15° 31.2440' E"))
        val md = rows("""[{"x":2983588.155,"y":6150004.593,"fullstreet":"str. Libertății","addrnum":"33/1","lev1":"Lipcani","station_name":"LUKOIL","diesel":27.91,"gasoline":28.26,"gpl":null}]""", OpenFuel::moldova).single()
        assertEquals(48.265, md.at.lat, 0.02); assertEquals(26.802, md.at.lon, 0.02); assertEquals("28.26 lei", fmtFuelPrice(md.price("E10"), "lei"))
        val isl = rows("""{"stations":[{"bensin95":232.1,"bensin95_discount":null,"company":"Atlantsolía","diesel":300.9,"geo":{"lat":65.69913,"lon":-18.135231},"key":"ao_000","name":"Baldursnes Akureyri"}]}""", OpenFuel::iceland).single()
        assertEquals("232.1 kr", fmtFuelPrice(isl.price("E10"), "ISK")); assertEquals("13.49 kr", fmtFuelPrice(1349.0, "kr"))
    }

    @Test fun theDanishPlaces() {
        val f = java.io.File("src/main/assets/dkfuel.txt").readLines(); val m = OpenFuel.places(f)
        assertEquals(f.size, m.size); assertTrue("${m.size}", m.size > 380); assertTrue(m.values.all { it.lat in 54.4..57.9 && it.lon in 7.9..15.3 })
    }
}
