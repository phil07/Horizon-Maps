package com.headunit.launcher.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.headunit.launcher.KeyTest
import com.headunit.launcher.Lang
import com.headunit.launcher.Prefs
import kotlinx.coroutines.launch

/** Settings › Keys & accounts: tests every key you entered with one tap. */
@Composable
internal fun KeyTestGroup(prefs: Prefs) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<KeyTest.Result>?>(null) }
    SGroup(Lang.t("Schlüssel prüfen", "Check your keys")) {
        SItem(Lang.t("Alle Schlüssel testen", "Test all keys"), Lang.t("Eine kleine Anfrage je Schlüssel, direkt an den jeweiligen Dienst", "One small request per key, straight to its own service")) {
            SButton(if (busy) Lang.t("Wird geprüft …", "Checking …") else Lang.t("Testen", "Test"), primary = true) {
                if (!busy) { busy = true; scope.launch { try { results = KeyTest.all(prefs) } finally { busy = false } } }
            }
        }
        val shown = results
        if (shown != null && shown.isEmpty()) SNote(Lang.t("Noch kein eigener Schlüssel eingetragen.", "No key of your own entered yet."))
        shown?.forEach { r ->
            SItem(r.name, r.note) {
                val (mark, tint) = when (r.state) { KeyTest.State.OK -> "✓" to Good; KeyTest.State.REFUSED -> "✗" to Bad; KeyTest.State.UNSURE -> "?" to Warn }
                Text(mark, color = tint, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
