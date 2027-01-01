package com.headunit.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.headunit.launcher.L
import com.headunit.launcher.MapLibreEngine
import com.headunit.launcher.OfflinePostcodes
import com.headunit.launcher.OfflineRouter
import com.headunit.launcher.OfflineSearchDb
import com.headunit.launcher.PackRegions
import com.headunit.launcher.SearchFiles
import org.json.JSONObject

/** One source of a downloaded search file, as its manifest entry gives it (credit lines in the source's own words). */
private class CreditSource(val name: String, val lines: List<String>, val note: String, val licence: String, val licenceUrl: String)

/** One downloaded search file: its area, kind, build date, download size and path in the storage, and its sources. */
private class CreditFile(val area: String, val kind: String, val built: String, val size: Long, val file: String, val sources: List<CreditSource>)

/** Reads the manifest entries kept beside each area's search files (search-<kind>.json). Off the main thread. */
private fun readCreditFiles(ctx: android.content.Context): List<CreditFile> = try {
    // the downloaded areas, and the areas searched in small pieces with nothing downloaded
    val areas = OfflineRouter.installedIds(ctx).map { id -> OfflineRouter.packDir(ctx, id) to (try { PackRegions.byId(id).name } catch (e: Exception) { id }) }
    val pieces = com.headunit.launcher.SearchPieces.creditsDirs(ctx)
    (areas.map { Triple(it.first, it.second, false) } + pieces.map { (id, d) -> Triple(d, try { PackRegions.byId(id.removePrefix("pack-")).name } catch (e: Exception) { id }, true) }).flatMap { (d, name, small) ->
        OfflineSearchDb.KINDS.mapNotNull { kind ->
            val f = SearchFiles.infoFile(d, kind)
            if (!f.exists() || !small && !OfflineSearchDb.file(d, kind).exists()) return@mapNotNull null
            try {
                val j = JSONObject(f.readText())
                val src = j.optJSONArray("sources")
                val sources = (0 until (src?.length() ?: 0)).mapNotNull { i ->
                    val s = src!!.optJSONObject(i) ?: return@mapNotNull null
                    val cr = s.optJSONArray("credit")
                    val lines = (0 until (cr?.length() ?: 0)).map { cr!!.optString(it) }.filter { it.isNotBlank() }
                    CreditSource(s.optString("name"), lines, s.optString("note"), s.optString("licence"), s.optString("licence_url"))
                }
                CreditFile(name, kind, j.optString("built"), j.optLong("size"), j.optString("file"), sources)
            } catch (e: Exception) { null }
        }
    }
} catch (e: Exception) { emptyList() }

internal fun openLink(ctx: android.content.Context, url: String) {
    if (!url.startsWith("https://")) return
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
}

/**
 * Data and credits: the map's sources, then one group per downloaded area's search file, made from that file's own manifest entry, so a
 * new country's credits show up by themselves. Credit and licence text stays in each source's own words (English).
 */
@Composable
internal fun DataCreditsDialog(tomTom: Boolean, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    val files by produceState<List<CreditFile>>(emptyList()) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { readCreditFiles(ctx.applicationContext) }
    }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(c.bg), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(Modifier.padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, L.t("Back"), tint = c.text,
                        modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose).padding(9.dp))
                    Text(L.t("Data and credits"), color = c.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
                }
                SGroup(L.t("Map")) {
                    SItem("OpenStreetMap", "© OpenStreetMap contributors. Map tiles by OpenFreeMap © OpenMapTiles.\nOpen Database License (ODbL) 1.0",
                        onClick = { openLink(ctx, "https://www.openstreetmap.org/copyright") })
                    SItem(L.t("Towns and villages"), "Boundaries: Overture Maps Foundation, © OpenStreetMap contributors, geoBoundaries, Esri Community Maps contributors.\nOpen Database License (ODbL) 1.0",
                        onClick = { openLink(ctx, "https://docs.overturemaps.org/attribution") })
                    if (com.headunit.launcher.ExtraBuildings.base.isNotBlank()) SItem(L.t("3D buildings"), "Extra buildings: Overture Maps Foundation, from Microsoft, Google and Esri building outlines.\nOpen Database License (ODbL) 1.0\nGreat Britain: contains OS data © Crown copyright and database right 2026. Open Government Licence v3.0\nLithuania: GRPK, National Land Service and Construction Sector Development Agency, CC BY 4.0",
                        onClick = { openLink(ctx, "https://docs.overturemaps.org/attribution") })
                    SItem(L.t("Satellite photos"), com.headunit.launcher.SatProvider.EOX.credit + ", CC BY 4.0" + (if (tomTom) "\n" + com.headunit.launcher.SatProvider.TOMTOM.credit else "") +
                        "\nWith your own key: " + com.headunit.launcher.SatProvider.ESRI.credit + "; " + com.headunit.launcher.SatProvider.MAPTILER.credit +
                        "\nGermany: " + com.headunit.launcher.SatelliteSources.states.joinToString(", ") { it.credit },
                        onClick = { openLink(ctx, "https://s2maps.eu") })
                    // (only shown with Settings › Hill shading on, the one time those tiles are used)
                    if (MapLibreEngine.hillsUsed) SItem(L.t("Hill shading"), MapLibreEngine.HILLS_CREDIT,
                        onClick = { openLink(ctx, "https://registry.opendata.aws/terrain-tiles/") })
                    if (com.headunit.launcher.RoadEvents.base.isNotBlank()) SItem(L.t("Roadworks and incidents"), com.headunit.launcher.RoadEvents.CREDIT,
                        onClick = { openLink(ctx, "https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/") })
                    SItem(L.t("Weather"), "Weather data by Open-Meteo.com, licence CC BY 4.0", onClick = { openLink(ctx, "https://open-meteo.com/") })
                    if (com.headunit.launcher.LiveChargers.offered) SItem(L.t("Live chargers"), com.headunit.launcher.LiveChargers.CREDIT)
                    SItem(L.t("Map and postcode data"), OfflinePostcodes.attribution() + " US ZIP codes: U.S. Census Bureau.")
                }
                SGroup(com.headunit.launcher.Lang.t("Schrift", "Typeface")) {
                    SItem("Rajdhani", com.headunit.launcher.Lang.t("Im Aussehen „Neon“. ", "In the Neon look. ") + "© 2014 Indian Type Foundry, SIL Open Font License 1.1", onClick = { openLink(ctx, "https://openfontlicense.org") })
                }
                SGroup(com.headunit.launcher.Lang.t("Warnungen und Tempolimits", "Warnings and speed limits")) {
                    SItem(com.headunit.launcher.Lang.t("Amtliche Warnungen, Rastplätze, Pegel, Sehenswertes, Ladepreise", "Official warnings, rest areas, water levels, sights, charging prices"),
                        "Bundesamt für Bevölkerungsschutz und Katastrophenhilfe (warnung.bund.de), Länderübergreifendes Hochwasserportal, Die Autobahn GmbH des Bundes, WSV Pegelonline (DL-DE Zero 2.0), Wikipedia (CC BY-SA 4.0), MobiData BW")
                    SItem(com.headunit.launcher.Lang.t("Wetterwarnungen", "Weather warnings"), "Deutscher Wetterdienst (dwd.de), GeoSphere Austria (CC BY 4.0), EUMETNET – MeteoAlarm (CC BY 4.0), US National Weather Service, Environment and Climate Change Canada, Japan Meteorological Agency (jma.go.jp). Shortened by this app; the services themselves have the full, current warnings.",
                        onClick = { openLink(ctx, "https://meteoalarm.org") })
                    SItem(com.headunit.launcher.Lang.t("Ländergrenzen und Feiertage", "Borders and public holidays"), "Natural Earth (public domain), Nager.Date, OpenHolidays API (ODbL)")
                    SItem(com.headunit.launcher.Lang.t("Freie Parkplätze", "Free parking spaces"), "MobiData BW (ParkAPI), ParkenDD, Ville de Luxembourg (CC0), Stad Gent (Modellicentie Gratis Hergebruik), Open Data Hub South Tyrol. " + com.headunit.launcher.Lang.t("Lkw-Stellplätze: Toll Collect GmbH", "Lorry bays: Toll Collect GmbH"))
                    SItem(com.headunit.launcher.Lang.t("Verkehr", "Traffic"), "Die Autobahn GmbH des Bundes, NDW (Netherlands), DGT (Spain), Straßenbauverwaltung Baden-Württemberg / Landesmeldestelle Baden-Württemberg / MobiData BW (dl-de/by-2-0), Agentschap Wegen en Verkeer / Vlaams Verkeerscentrum (Gratis Open Data Licentie Vlaanderen), Transport for NSW (CC BY 4.0)")
                    SItem(com.headunit.launcher.Lang.t("Unfallschwerpunkte", "Accident black spots"), "Statistische Ämter des Bundes und der Länder, Unfallatlas (dl-de/by-2-0), " + com.headunit.launcher.Lang.t("zusammengefasst", "summarised"), onClick = { openLink(ctx, "https://unfallatlas.statistikportal.de") })
                    SItem(com.headunit.launcher.Lang.t("Fahrplan für Park+Ride", "Timetables for park and ride"), "Transitous, transitous.org/sources", onClick = { openLink(ctx, "https://transitous.org/sources/") })
                    SItem(com.headunit.launcher.Lang.t("Straßenfotos und Bewertungen", "Street photos and reviews"), "Panoramax (Licence Ouverte 2.0, CC BY-SA 4.0), Mapillary (CC BY-SA 4.0), Mangrove (CC BY 4.0)")
                    SItem("Webcams", "Autostrada del Brennero S.p.A., Open Data Hub South Tyrol (CC0)")
                    SItem(com.headunit.launcher.Lang.t("Norwegen", "Norway"), com.headunit.launcher.Lang.t("Maut, Blitzer und Tempolimits: ", "Tolls, speed cameras and speed limits: ") + "Contains data under the Norwegian licence for Open Government data (NLOD) distributed by the Norwegian Public Roads Administration (Statens vegvesen)",
                        onClick = { openLink(ctx, "https://data.norge.no/nlod") })
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Westaustralien", "Fuel prices in Western Australia"), "FuelWatch, www.fuelwatch.wa.gov.au", onClick = { openLink(ctx, "https://www.fuelwatch.wa.gov.au") })
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Mexiko", "Fuel prices in Mexico"), "Comisión Nacional de Energía, www.cne.gob.mx")
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Dänemark", "Fuel prices in Denmark"), "OK, Shell, Circle K, INGO, Q8, F24, OIL!")
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Québec", "Fuel prices in Québec"), "Régie de l'énergie, regieessencequebec.ca (CC BY 4.0)", onClick = { openLink(ctx, "https://regieessencequebec.ca") })
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Slowenien", "Fuel prices in Slovenia"), "goriva.si", onClick = { openLink(ctx, "https://goriva.si") })
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Malaysia", "Fuel prices in Malaysia"), "data.gov.my (CC BY 4.0)", onClick = { openLink(ctx, "https://data.gov.my/data-catalogue/fuelprice") })
                    SItem(com.headunit.launcher.Lang.t("Toiletten in Großbritannien", "Toilets in the UK"), "Contains data from the Toilet Map © 2025 – CC BY 4.0", onClick = { openLink(ctx, "https://www.toiletmap.org.uk/dataset") })
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Kroatien", "Fuel prices in Croatia"), "Izvor podataka: Ministarstvo gospodarstva, mzoe-gor.hr", onClick = { openLink(ctx, "https://mzoe-gor.hr") })
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Moldau", "Fuel prices in Moldova"), "ANRE, ecarburanti.anre.md")
                    SItem(com.headunit.launcher.Lang.t("Spritpreise in Island", "Fuel prices in Iceland"), "Gasvaktin (MIT), Copyright (c) 2016 gasvaktin", onClick = { openLink(ctx, "https://github.com/gasvaktin/gasvaktin") })
                    SItem(L.t("Speed limits"), "OpenStreetMap, Rijkswaterstaat (CC0), Statens vegvesen (NLOD). With your own key: HERE, and Mapillary (CC BY-SA 4.0)")
                }
                for (f in files) {
                    SGroup(L.t("Offline search · {0}", f.area), footer = if (f.built.isNotBlank()) L.t("Built {0}", f.built) else null) {
                        for (s in f.sources) {
                            val sub = (s.lines + listOfNotNull(s.note.ifBlank { null }, s.licence.ifBlank { null })).joinToString("\n")
                            SItem(s.name, sub, onClick = if (s.licenceUrl.isNotBlank()) ({ openLink(ctx, s.licenceUrl) }) else null)
                        }
                        // (the OpenStreetMap-made file is offered under the ODbL, so anyone can download it)
                        if (f.kind == "osm" && f.file.isNotBlank() && SearchFiles.enabled) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                                SButton(L.t("Download this file ({0} MB)", (f.size + 524_287) / 1_048_576)) { openLink(ctx, SearchFiles.base + "/" + f.file) }
                            }
                        }
                    }
                }
                Text(L.t("Credits come from each source and stay in its own words, so they are in English."), color = c.sub, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
    }
}
