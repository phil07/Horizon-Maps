package com.headunit.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Trip
import com.headunit.launcher.TripExport
import com.headunit.launcher.softFail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The trip log as a PDF or a table, to send or save. */
@Composable
internal fun TripExportItem(engine: NavEngine, trips: List<Trip>) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    SItem(Lang.t("Fahrtenbuch senden", "Send the trip log"),
        Lang.t("Alle Fahrten als PDF oder Tabelle. Markiere dienstliche Fahrten unten, die anderen gelten als privat", "All trips as a PDF or a table. Mark business trips below, the others count as private"))
    Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (pdf in listOf(true, false)) SButton(if (pdf) "PDF" else "CSV", primary = true) {
            if (!busy) scope.launch {
                busy = true
                try { TripExport.share(ctx, withContext(Dispatchers.IO) { TripExport.write(ctx, engine.prefs, trips, pdf, engine.imperial) }) }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { softFail(e); engine.toast(Lang.t("Die Datei konnte nicht erstellt werden", "The file couldn't be made"), 3500) }
                busy = false
            }
        }
    }
}
