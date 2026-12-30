package com.headunit.launcher

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Speed camera files from other navigators. */
class CamFilesTest {
    private val madrid = LL(40.41, -3.70)
    private fun read(name: String, s: String, near: LL? = null) = CamFileReader.read(name, s.toByteArray().inputStream(), near)
    private fun at(c: CamFileReader.Cam) = listOf(c.lat, c.lon)

    private fun ov2(vararg p: Triple<Double, Double, String>): ByteArray {
        val o = ByteArrayOutputStream()
        fun int(v: Int) = o.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array())
        o.write(1); int(999); repeat(4) { int(0) }
        for ((la, lo, n) in p) { val b = n.toByteArray(Charsets.ISO_8859_1); o.write(2); int(b.size + 14); int(Math.round(lo * 1e5).toInt()); int(Math.round(la * 1e5).toInt()); o.write(b); o.write(0) }
        return o.toByteArray()
    }

    @Test fun tomTom() {
        val l = CamFileReader.read("Radares/Móviles.ov2", ov2(Triple(40.5, -3.7, "A-6 km 23"), Triple(40.4, -3.6, "Radar fijo @80")).inputStream())
        assertEquals(listOf(40.4, -3.6), at(l[0])); assertEquals(CamFileReader.FIXED, l[0].kind); assertEquals(80, l[0].kmh)
        // (the file's name says mobile, and "km 23" is no limit)
        assertEquals(CamFileReader.MOBILE, l[1].kind); assertEquals(0, l[1].kmh); assertEquals(-1, l[1].dir)
        assertThrows(Exception::class.java) { CamFileReader.read("x.ov2", "hello this is no such file".byteInputStream()) }
    }

    @Test fun igo() {
        val l = read("speedcam.txt", "X,Y,TYPE,SPEED,DIRTYPE,DIRECTION, // 01.12.26\r\n-3.7,40.1,1,80,1,90\r\n-3.7,40.2,5,,0,0\r\n-3.7,40.3,3,50,2,180\r\n-3.7,40.4,6,50,1,10\r\n-3.7,40.5,4,120,1,360\r\n-3.7,40.6,33,60,1,45\r\n")
        assertEquals(listOf(1, 4, 2, 3, 4), l.map { it.kind }); assertEquals(listOf(80, 0, 50, 120, 60), l.map { it.kmh })
        assertEquals(listOf(90, -1, 180, 0, 45), l.map { it.dir }); assertEquals(listOf(false, true, true, false, false), l.map { it.both })
        assertEquals(2, read("es.txt", "-3.7,40.1,1,80,1,90\n-3.8,40.2,1,80,1,90").size)
        // Navitel's gives the way the camera looks: both ways are watched
        assertTrue(read("speedcam.txt", "IDX,X,Y,TYPE,SPEED,DirType,Direction\n0,-58.99,-27.39,5,60,1,197").single().let { it.both && it.lat == -27.39 && it.kmh == 60 })
        assertEquals(48, read("uk mph.txt", "X,Y,TYPE,SPEED,DIRTYPE,DIRECTION\n-1.1,51.1,1,30,0,0").single().kmh)
    }

    @Test fun tables() {
        val g = read("Radar_fijo_100.csv", "-3.70001,40.40002,\"Radar, A-1\",\"km 12\"\n-3.8,40.5,Semáforo@50,x")
        assertEquals(listOf(40.40002, -3.70001), at(g[0])); assertEquals(100, g[0].kmh); assertEquals(CamFileReader.RED, g[1].kind); assertEquals(50, g[1].kmh)
        // the other way round: by the top line, by the numbers, or by where you are
        assertEquals(listOf(40.4, -3.7), at(read("a.csv", "lat;lon;name\n40,4;-3,7;x").single()))
        assertEquals(listOf(40.4, -100.7), at(read("a.asc", "40.4,-100.7,x").single()))
        assertEquals(listOf(40.4, -3.7), at(read("a.csv", "40.4,-3.7,x", madrid).single())); assertEquals(listOf(40.4, -3.7), at(read("a.csv", "-3.7,40.4,x", madrid).single()))
        assertTrue(read("notes.txt", "Hello, there\nthis, is, text").isEmpty()); assertTrue(read("x.csv", "").isEmpty())
    }

    @Test fun gpxAndKml() {
        val g = read("c.gpx", "<?xml version='1.0'?><gpx><wpt lat='40.4' lon='-3.7'><name>Radar de tramo</name><cmt>90 km/h</cmt></wpt><wpt lon=\"-3.8\" lat=\"40.5\"/></gpx>")
        assertEquals(CamFileReader.SECTION, g[0].kind); assertEquals(90, g[0].kmh); assertEquals(CamFileReader.FIXED, g[1].kind)
        val k = read("c.kml", "<kml><Document><Folder><name>Móviles</name><Placemark><name>x</name><Point><coordinates>-3.7,40.4,0</coordinates></Point></Placemark></Folder><Folder><name>Fijos</name><Placemark><name>y</name><Point><coordinates> -3.8,40.5 </coordinates></Point></Placemark><Placemark><LineString><coordinates>1,2 3,4</coordinates></LineString></Placemark></Folder></Document></kml>")
        assertEquals(listOf(4, 1), k.map { it.kind })
    }

    @Test fun aZipOfSeveral() {
        val o = ByteArrayOutputStream()
        ZipOutputStream(o).use { z ->
            fun put(n: String, b: ByteArray) { z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() }
            put("Fijos/Radar_80.ov2", ov2(Triple(40.4, -3.7, "x"))); put("Fijos/Radar_80.csv", "-3.7,40.4,x".toByteArray()); put("Fijos/Radar_80.bmp", ByteArray(500)); put("Moviles.csv", "-3.9,40.6,y".toByteArray())
        }
        val l = CamFileReader.read("todo.zip", o.toByteArray().inputStream())
        assertEquals(2, l.size); assertEquals(listOf(80, 0), l.map { it.kmh }); assertEquals(listOf(1, 4), l.map { it.kind })
    }

    @Test fun keptAndFound() {
        val a = CamFiles.unpack(CamFiles.pack(read("speedcam.txt", "X,Y,TYPE,SPEED,DIRTYPE,DIRECTION\n-3.7,40.42,1,150,1,0\n-3.7,40.5,5,0,0,0\n10,50,1,80,0,0")))
        val b = CamFiles.unpack(CamFiles.pack(read("b.csv", "-3.70005,40.42005,x\n-3.7,40.46,y")))
        val all = CamFiles.join(listOf(a, b))!!
        assertEquals(5, all.lat.size); assertTrue((1 until 5).all { all.lat[it] >= all.lat[it - 1] })
        // the one both files have is there once, with its limit
        val n = CamFiles.near(all, LL(40.42, -3.7), 6000.0); assertEquals(2, n.size); assertEquals(150.0, n[0].kmh, 0.0); assertTrue(n.all { it.kind != 0 && it.id < 0 })
        // on a route north past them: all three; southwards not the one that only watches the way north
        val r = listOf(LL(40.3, -3.7), LL(40.6, -3.7)); fun cum(l: List<LL>) = doubleArrayOf(0.0, Geo.dist(l[0], l[1]))
        val by = CamFiles.by(all, r); assertEquals(3, by.size)
        assertEquals(3, MyCams.along(by, r, cum(r)).size); assertEquals(2, MyCams.along(by, r.reversed(), cum(r)).size)
        assertEquals(1, MyCams.ahead(n.take(1), LL(40.418, -3.7), 0.0, 500.0)?.item?.kind); assertNull(MyCams.ahead(n.take(1), LL(40.422, -3.7), 180.0, 500.0))
    }

    @Test fun aWholeWorldIsQuick() {
        val x = java.util.Random(4); val l = CamFileReader.tidy(List(150_000) { CamFileReader.Cam(35 + x.nextDouble() * 25, -9 + x.nextDouble() * 40, 1, 80, x.nextInt(360), false) })
        val c = CamFiles.unpack(CamFiles.pack(l)); val r = (0..20_000).map { LL(38 + it * 0.0008, -5 + it * 0.0012) }
        val t = System.nanoTime(); repeat(20) { CamFiles.near(c, LL(48.0, 9.0), 8000.0) }; val by = CamFiles.by(c, r); val ms = (System.nanoTime() - t) / 1e6
        assertTrue("$ms ms", ms < 3000); assertTrue(by.size > 100)
    }
}
