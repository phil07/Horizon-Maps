package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Emergency
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine

/** In an emergency: where you are, to read out, and the call, the position to send and the nearest hospital each one tap away. */
@Composable
internal fun EmergencyDialog(engine: NavEngine, close: () -> Unit) {
    val c = LocalVw.current; val ctx = LocalContext.current
    androidx.compose.ui.window.Dialog(onDismissRequest = close) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookHeader(Lang.t("Notfall", "Emergency"), Lang.t("Das ist dein Standort", "This is where you are"), close)
            val p = engine.fix?.pos
            if (p == null) Text(L.t("Waiting for GPS"), color = c.sub, fontSize = 16.sp)
            else {
                Emergency.road(engine).takeIf { it.isNotBlank() }?.let { Text(it, color = c.text, fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                androidx.compose.foundation.text.selection.SelectionContainer { Text(Emergency.coordinates(p), color = c.text, fontSize = 20.sp) }
            }
            @Composable fun button(text: String, bg: Color, fg: Color, act: () -> Unit) = Text(text, color = fg, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(Look.TileShape).background(bg).pressClick(act).padding(16.dp))
            button(Lang.t("${Emergency.number(engine.detectedCountry)} anrufen", "Call ${Emergency.number(engine.detectedCountry)}"), Color(0xFFC62828), Color.White) { Emergency.call(ctx, engine) }
            if (p != null) button(Lang.t("Standort senden", "Send where I am"), c.tile, c.text) { Emergency.share(ctx, engine) }
            button(Lang.t("Nächstes Krankenhaus", "Nearest hospital"), c.tile, c.text) { close(); engine.loadNearby("hospital", false) }
        }
    }
}
