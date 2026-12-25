package com.headunit.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.RouteWebcams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Route options on the phone: the motorway cameras on the way. Only while standing: pictures aren't for the drive. */
@Composable
internal fun WebcamsRow(engine: NavEngine) {
    val cams = engine.webcams.list
    val still = (engine.fix?.speed ?: 0.0) < 1.5
    if (cams.isEmpty() || !still) return
    var open by remember { mutableStateOf(false) }
    ImmPill(Lang.t("Webcams an der Strecke (${cams.size})", "Webcams on the way (${cams.size})"), { open = true }, icon = Icons.Rounded.Videocam)
    if (open) androidx.compose.ui.window.Dialog(onDismissRequest = { open = false }) {
        val c = LocalVw.current
        Column(Modifier.widthIn(max = 520.dp).clip(RoundedCornerShape(24.dp)).background(c.surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Lang.t("Webcams an der A22", "Webcams on the A22"), color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(L.t("Close"), color = c.accent, fontSize = 15.sp, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = false }.padding(8.dp))
            }
            LazyColumn(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { items(cams, key = { it.image }) { CamPicture(it) } }
            Text("Autostrada del Brennero S.p.A., Open Data Hub (CC0)", color = c.sub, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CamPicture(cam: RouteWebcams.Cam) {
    val c = LocalVw.current
    val pic by produceState<Pair<Boolean, android.graphics.Bitmap?>>(false to null, cam.image) { value = true to withContext(Dispatchers.IO) { RouteWebcams.picture(cam) } }
    val title = cam.name + if (cam.towards.isEmpty()) "" else Lang.t(", Richtung ${cam.towards}", ", towards ${cam.towards}")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        val b = pic.second
        if (b != null) Image(b.asImageBitmap(), title, Modifier.fillMaxWidth().aspectRatio(b.width.toFloat() / b.height).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
        else Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(c.bg), contentAlignment = Alignment.Center) {
            Text(if (pic.first) Lang.t("Kein Bild", "No picture") else Lang.t("Wird geladen …", "Loading …"), color = c.sub, fontSize = 13.sp)
        }
    }
}
