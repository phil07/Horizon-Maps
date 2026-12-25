package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The motorhome as a vehicle, and backups of the app from before (issue #3). */
class CamperTest {
    private val size = listOf(Vehicle.heightCm, Vehicle.widthCm, Vehicle.lengthCm, Vehicle.weightT10, Vehicle.axleT10)
    @After fun back() { Vehicle.camper = false; Vehicle.lorry = false; Vehicle.heightCm = size[0]; Vehicle.widthCm = size[1]; Vehicle.lengthCm = size[2]; Vehicle.weightT10 = size[3]; Vehicle.axleT10 = size[4] }

    @Test fun plannedAsACarWithItsSize() {
        Vehicle.camper = true; Vehicle.heightCm = 310; Vehicle.widthCm = 230; Vehicle.lengthCm = 720; Vehicle.weightT10 = 42; Vehicle.axleT10 = 24
        assertEquals("&vehicleHeight=3.10&vehicleWidth=2.30&vehicleLength=7.20&vehicleWeight=4200&vehicleAxleWeight=2400", Vehicle.tomtom())
        val req = JSONObject().also { Vehicle.valhalla(it) }
        assertEquals("auto", req.getString("costing"))
        val o = req.getJSONObject("costing_options").getJSONObject("auto")
        assertEquals(3.1, o.getDouble("height"), 1e-9); assertEquals(4.2, o.getDouble("weight"), 1e-9); assertTrue(Vehicle.sized)
        assertTrue(Vehicle.heavy); Vehicle.weightT10 = 35; assertFalse(Vehicle.heavy)
    }

    @Test fun aCarAndALorryAreAsTheyWere() {
        assertEquals("", Vehicle.tomtom()); assertFalse(JSONObject().also { Vehicle.valhalla(it) }.toString().contains("height"))
        Vehicle.lorry = true
        assertEquals("&travelMode=truck&vehicleCommercial=true&vehicleHeight=4.00&vehicleWidth=2.55&vehicleLength=16.50&vehicleWeight=44000&vehicleAxleWeight=11500", Vehicle.tomtom())
    }

    @Test fun tracksOfAnOlderBackup() {
        val t = Backup.oldTrack(JSONObject().put("name", "Alpen").put("g", "Urlaub").put("text", "48.1,11.5\n48.2,11.6\nkaputt"))!!
        assertEquals("Alpen", t.getJSONObject("track").getString("name")); assertEquals("Urlaub", t.getJSONObject("track").getString("group"))
        assertEquals(4, t.getJSONObject("track").getJSONArray("pts").length()); assertTrue(t.getJSONObject("track").getDouble("len") > 10_000)
        assertTrue(Regex("^[A-Za-z0-9_-]{1,80}$").matches(t.getString("id")))
        assertNull(Backup.oldTrack(JSONObject().put("name", "leer").put("text", "")))
        assertEquals(t.getString("id"), Backup.oldTrack(JSONObject().put("name", "Alpen").put("g", "Urlaub").put("text", "48.1,11.5\n48.2,11.6"))!!.getString("id"))
    }

    @Test fun aBackupLeavesTheBatteryWidgetAlone() {
        fun file(id: Int, vararg cars: Int) = JSONObject().put("evwidget", "$id").put("evnow", "40").put("evcharge", "80")
            .put(PreferenceKeys.VEH_PROFILES, JSONArray(cars.map { JSONObject().put("id", "c$it").put("data", JSONObject().put("evwidget", "$it").put("evcar", "ID.3")) }).toString())
        fun left(o: JSONObject) = JSONArray(o.getString(PreferenceKeys.VEH_PROFILES)).let { a -> (0 until a.length()).map { a.getJSONObject(it).getJSONObject("data").optString("evwidget") } }
        // from another phone, or from before the app was installed again: nothing of it is taken, everything else is
        val a = file(5, 5); Backup.keepWidgets(a, 12, setOf(12))
        assertFalse(a.has("evwidget")); assertFalse(a.has("evnow")); assertEquals("80", a.getString("evcharge")); assertEquals(listOf(""), left(a))
        // this device's own: the one in use keeps its newer reading, the other car's widget comes with that car
        val b = file(12, 12, 15); Backup.keepWidgets(b, 12, setOf(12, 15)); assertFalse(b.has("evwidget")); assertEquals(listOf("12", "15"), left(b))
        val c = file(15); Backup.keepWidgets(c, 12, setOf(12, 15)); assertEquals("15", c.getString("evwidget"))
        // no cars in it
        val d = JSONObject().put("evwidget", "3"); Backup.keepWidgets(d, -1, emptySet()); assertFalse(d.has("evwidget")); assertFalse(d.has(PreferenceKeys.VEH_PROFILES))
    }

    /** A whole backup as the app wrote it before it was rebuilt, through all the steps up to the settings. */
    @Test fun anOldBackupFromTopToBottom() {
        val o = JSONObject("""{"arrowmerged":"true","vehicle":"camper","veh_camper_h":"3.05","veh_camper_axlekg":"2100","home":"48.1,11.5","evwidget":"9","turnArrowSize":"120",
            "gpx_tracks":[{"name":"Tour","g":"","text":"48.1,11.5\n48.2,11.6"}]}""")
        assertEquals(1, o.getJSONArray("gpx_tracks").length()); o.remove("gpx_tracks")
        Backup.dropLists(o); Backup.keepWidgets(o, 12, setOf(12))
        val n = SettingsMigration.run(o.keys().asSequence().associateWith { o.getString(it) })
        assertEquals("camper", n["vehicle"]); assertEquals("305", n["camperh"]); assertEquals("21", n["camperaxle"]); assertEquals("48.1,11.5", n["home"]); assertEquals("120", n["turnarrow"])
        assertNull(n["evwidget"])
    }

    @Test fun aListInTheFileDoesNotSpoilTheRest() {
        val o = JSONObject().put("vehicle", "camper").put("something", JSONArray().put(1)).put("other", JSONObject())
        Backup.dropLists(o); assertEquals(setOf("vehicle"), o.keys().asSequence().toSet())
    }
}
