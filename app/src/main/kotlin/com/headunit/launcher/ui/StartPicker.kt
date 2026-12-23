package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import kotlinx.coroutines.delay

/** On the route choice: where the route starts, tapped to start somewhere else (original #637). */
@Composable
internal fun StartLine(engine: NavEngine, onOpen: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpen).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.TripOrigin, null, tint = c.accent, modifier = Modifier.size(14.dp))
        Text(Lang.t("Von: ", "From: ") + (engine.startFrom?.name ?: L.t("Your location")), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp).weight(1f, fill = false))
        Icon(Icons.Rounded.KeyboardArrowDown, Lang.t("Start ändern", "Change the start"), tint = c.sub, modifier = Modifier.size(18.dp))
    }
}

/** Where to start from: here, one of your places, a recent one, or an address typed in. The route is planned again as soon as one is picked. */
@Composable
internal fun StartPicker(engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    var q by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Place>?>(null) }
    LaunchedEffect(q) {
        found = null
        if (q.trim().length < 3) return@LaunchedEffect
        delay(450)
        found = try { engine.findPlaces(q) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }
    }
    fun pick(p: Place?) { onClose(); engine.planFrom(p) }
    @Composable
    fun row(icon: ImageVector, name: String, sub: String, on: () -> Unit) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.tile).clickable(onClick = on).padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.accent, modifier = Modifier.size(22.dp))
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (sub.isNotBlank()) Text(sub, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LookDialogTitle(Lang.t("Start der Route", "Start of the route"), Icons.Rounded.TripOrigin)
            SField(q, { q = it }, placeholder = L.t("Search for the address or postcode"), width = 476.dp, fill = true)
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val hits = found
                if (q.trim().length >= 3) {
                    if (hits == null) Text("…", color = c.sub, fontSize = 15.sp)
                    else if (hits.isEmpty()) Text(Lang.t("Nichts gefunden", "Nothing found"), color = c.sub, fontSize = 15.sp)
                    else for (p in hits.take(8)) row(Icons.Rounded.Place, p.name, p.sub) { pick(p) }
                } else {
                    row(Icons.Rounded.MyLocation, L.t("Your location"), "") { pick(null) }
                    engine.places.slot("home")?.let { p -> row(Icons.Rounded.Home, L.t("Home"), p.name) { pick(p) } }
                    engine.places.slot("work")?.let { p -> row(Icons.Rounded.Work, L.t("Work"), p.name) { pick(p) } }
                    for (p in engine.places.favourites().take(5)) row(Icons.Rounded.Star, p.name, p.sub) { pick(p) }
                    for (p in engine.places.recents().take(6)) row(Icons.Rounded.History, p.name, p.sub) { pick(p) }
                }
            }
            LookTextButton(L.t("Cancel"), onClose)
        }
    }
}
