package com.headunit.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.Clock
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OsmNote
import com.headunit.launcher.ParkRide
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.StreetPhoto
import com.headunit.launcher.softFail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The place card's further buttons, only while standing: a photo of the street, park and ride, shutting the road off, a note about the map. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HereMoreActions(engine: NavEngine, h: NavEngine.HereCard, dropped: Boolean) {
    if ((engine.fix?.speed ?: 0.0) > 1.5) return
    val c = LocalVw.current
    var open by remember(h.place) { mutableStateOf("") }
    val online = engine.online()
    if (online || dropped) FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp, end = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (online) RoundAction(Icons.Rounded.PhotoCamera, Lang.t("Straßenfoto", "Street photo"), c.text) { open = "photo" }
        if (online && engine.route == null && h.distM > 5_000) RoundAction(Icons.Rounded.Train, "Park+Ride", c.text) { open = "ride" }
        if (dropped) RoundAction(Icons.Rounded.Block, Lang.t("Straße sperren", "Shut the road off"), c.text) { open = "block" }
        if (online) RoundAction(Icons.Rounded.EditLocationAlt, Lang.t("Kartenfehler", "Map mistake"), c.text) { open = "note" }
    }
    val close = { open = "" }
    when (open) {
        "photo" -> PhotoDialog(engine, h.place, close)
        "ride" -> RideDialog(engine, h.place, if (dropped) h.road else h.place.name, close)
        "block" -> BlockDialog(engine, h, close)
        "note" -> NoteDialog(engine, h.place, close)
    }
}

@Composable
private fun Box22(onClose: () -> Unit, content: @Composable () -> Unit) = Dialog(onDismissRequest = onClose) {
    Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(Look.PanelShape).background(LocalVw.current.panel).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
}

/** What an answer from the net is while it's on its way, and when it failed. */
private class Answer<T>(val value: T? = null, val done: Boolean = false, val failed: Boolean = false)

@Composable
private fun <T> answer(key: Any, get: () -> T?): Answer<T> {
    val a by produceState(Answer<T>(), key) { value = withContext(Dispatchers.IO) { try { Answer(get(), true) } catch (e: Exception) { softFail(e); Answer(null, true, true) } } }
    return a
}

@Composable
private fun PhotoDialog(engine: NavEngine, p: Place, onClose: () -> Unit) = Box22(onClose) {
    val c = LocalVw.current
    val got = answer(p.pos) { StreetPhoto.find(p.pos, engine.prefs.s(PreferenceKeys.MAPILLARY_KEY, "").trim())?.let { f -> f to StreetPhoto.picture(f, p.pos) } }
    LookDialogTitle(Lang.t("Straßenfoto", "Street photo"), Icons.Rounded.PhotoCamera)
    val f = got.value?.first; val b = got.value?.second
    if (f != null && b != null) {
        Image(b.asImageBitmap(), Lang.t("Straßenfoto", "Street photo"), Modifier.fillMaxWidth().aspectRatio(b.width.toFloat() / b.height).clip(RoundedCornerShape(14.dp)))
        Text(listOf(f.date, f.by, f.source, f.licence).filter { it.isNotBlank() }.joinToString(" · "), color = c.sub, fontSize = 12.sp)
    } else Text(if (!got.done) Lang.t("Wird geladen …", "Loading …") else if (got.failed || f != null) Lang.t("Der Bilddienst antwortet gerade nicht", "The picture service isn't answering just now")
        else Lang.t("Hier gibt es noch kein Foto", "There's no photo here yet"), color = c.text, fontSize = 15.sp)
    LookTextButton(L.t("Close"), onClose)
}

@Composable
private fun RideDialog(engine: NavEngine, p: Place, name: String, onClose: () -> Unit) = Box22(onClose) {
    val c = LocalVw.current; val ctx = LocalContext.current
    val from = remember { engine.fix?.pos }
    val got = answer(p.pos) { from?.let { ParkRide.options(it, p.pos, engine::driveSecs) } }
    LookDialogTitle("Park+Ride", Icons.Rounded.Train, sub = name)
    val l = got.value.orEmpty()
    if (l.isEmpty()) Text(if (!got.done) Lang.t("Parkplätze und Verbindungen werden gesucht …", "Looking for car parks and connections …") else if (got.failed) Lang.t("Der Dienst antwortet gerade nicht", "The service isn't answering just now")
        else Lang.t("Kein passender Park+Ride-Platz mit Verbindung gefunden", "No park and ride with a connection found"), color = c.text, fontSize = 15.sp)
    for (o in l) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.tile).clickable {
        onClose(); engine.here = null; engine.startRoute(Place(o.spot.name, Lang.t("dann ", "then ") + o.ride.lines.joinToString(", "), o.spot.pos))
    }.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(o.spot.name, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(Lang.t("${Geo.fmtDur(o.driveSecs)} Fahrt, ab ${Clock.hm(o.ride.start)} mit ${o.ride.lines.joinToString(", ")}, an ${Clock.hm(o.ride.end)}",
            "${Geo.fmtDur(o.driveSecs)} by car, from ${Clock.hm(o.ride.start)} on ${o.ride.lines.joinToString(", ")}, there at ${Clock.hm(o.ride.end)}"), color = c.text, fontSize = 14.sp)
        val more = listOfNotNull(if (o.ride.walkSecs >= 60) Lang.t("${o.ride.walkSecs / 60} min zu Fuß", "${o.ride.walkSecs / 60} min on foot") else null,
            if (o.spot.spaces > 0) Lang.t("${o.spot.spaces} Plätze", "${o.spot.spaces} spaces") else null, if (o.spot.fee) Lang.t("kostet etwas", "charges a fee") else null)
        if (more.isNotEmpty()) Text(more.joinToString(" · "), color = c.sub, fontSize = 13.sp)
    }
    if (l.isNotEmpty()) Text(Lang.t("Antippen startet die Route zum Parkplatz.", "Tap one to start the route to the car park."), color = c.sub, fontSize = 13.sp)
    Text(Lang.t("Fahrplan: Transitous, Quellen auf transitous.org/sources", "Timetables: Transitous, sources at transitous.org/sources"), color = c.sub, fontSize = 12.sp, modifier = Modifier.clickable {
        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://transitous.org/sources/")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: android.content.ActivityNotFoundException) { softFail(e) }
    })
    LookTextButton(L.t("Close"), onClose)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockDialog(engine: NavEngine, h: NavEngine.HereCard, onClose: () -> Unit) = Box22(onClose) {
    val c = LocalVw.current
    var days by remember { mutableStateOf(0) }
    LookDialogTitle(Lang.t("Straße sperren", "Shut the road off"), Icons.Rounded.Block, sub = h.road)
    Text(Lang.t("Deine Routen führen dann nicht mehr über diese Stelle. Das gilt nur für dich.", "Your routes then no longer go over this spot. Only for you."), color = c.text, fontSize = 15.sp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((d, t) in listOf(1 to Lang.t("1 Tag", "1 day"), 7 to Lang.t("1 Woche", "1 week"), 30 to Lang.t("1 Monat", "1 month"), 180 to Lang.t("6 Monate", "6 months"), 0 to Lang.t("Dauerhaft", "For good")))
            Pill(t, days == d, { days = d })
    }
    LookDialogButtons(Lang.t("Sperren", "Shut off"), { onClose(); engine.here = null; engine.blockRoad(h.place.pos, h.road, days) }, others = listOf(L.t("Cancel") to onClose))
}

private const val TOMTOM_FIX = "https://www.tomtom.com/mapshare/tools"
private fun web(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
/** Whether anything here can open a web page (some head units have no browser). */
private fun opens(ctx: android.content.Context, url: String) = web(url).resolveActivity(ctx.packageManager) != null

@Composable
private fun NoteDialog(engine: NavEngine, p: Place, onClose: () -> Unit) = Box22(onClose) {
    val c = LocalVw.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var failed by remember { mutableStateOf(false) }
    LookDialogTitle(Lang.t("Kartenfehler melden", "Report a map mistake"), Icons.Rounded.EditLocationAlt)
    Text(Lang.t("Geht an die Freiwilligen von OpenStreetMap, die diese Karte zeichnen. Der Hinweis ist öffentlich, mit dieser Stelle und ohne deinen Namen. Schreib nichts Persönliches hinein. Staus und Baustellen von heute gehören nicht hierher.",
        "Goes to the volunteers of OpenStreetMap who draw this map. The note is public, with this spot and without your name. Don't write anything personal. Today's jams and roadworks don't belong here."), color = c.text, fontSize = 14.sp)
    OutlinedTextField(text, { text = it.take(OsmNote.MAX) }, Modifier.fillMaxWidth(), minLines = 3, textStyle = androidx.compose.ui.text.TextStyle(color = c.text, fontSize = 15.sp),
        placeholder = { Text(Lang.t("Zum Beispiel: Hier ist jetzt Einbahnstraße Richtung Bahnhof", "For example: this is a one-way street towards the station now"), color = c.sub, fontSize = 14.sp) })
    // (a wrong route planned with your key comes from TomTom's own map: told there, on its own page)
    val tomtom = engine.hasKey && remember { opens(ctx, TOMTOM_FIX) }
    if (tomtom) Text(L.t("Routes with your API key use TomTom's own map, so tell TomTom about a wrong route. You need a free TomTom account."), color = c.sub, fontSize = 13.sp)
    if (failed) Text(Lang.t("Der Hinweis kam nicht an. Versuche es später noch einmal.", "The note didn't get through. Try again later."), color = Bad, fontSize = 14.sp)
    LookDialogButtons(if (busy) Lang.t("Wird gesendet …", "Sending …") else Lang.t("Öffentlich senden", "Send publicly"), {
        busy = true; failed = false
        scope.launch {
            val id = withContext(Dispatchers.IO) { try { OsmNote.send(p.pos, text) } catch (e: Exception) { softFail(e); null } }
            busy = false
            if (id == null) failed = true else { onClose(); engine.toast(Lang.t("Danke. Dein Hinweis steht auf openstreetmap.org/note/$id", "Thank you. Your note is at openstreetmap.org/note/$id"), 7000) }
        }
    }, enabled = !busy && text.trim().length >= 10, others = listOfNotNull(
        if (tomtom) L.t("Tell TomTom") to { onClose(); try { ctx.startActivity(web(TOMTOM_FIX).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: android.content.ActivityNotFoundException) { softFail(e) } } else null,
        L.t("Cancel") to onClose))
}
