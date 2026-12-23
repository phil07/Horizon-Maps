package com.headunit.launcher.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.headunit.launcher.KeyBackup
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.Prefs
import com.headunit.launcher.softFail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings › Backup: the API keys in a file of their own, locked with a password. The file is picked first and the password asked after it,
 * so nothing has to be remembered while the file picker is open.
 */
@Composable
internal fun KeyBackupItem(prefs: Prefs) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    /** The file picked, and whether the keys go into it (else they come out of it). */
    var file by remember { mutableStateOf<Pair<Uri, Boolean>?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun say(m: String) = Toast.makeText(ctx, m, Toast.LENGTH_LONG).show()
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { if (it != null) file = it to true }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) file = it to false }
    fun pick(go: () -> Unit) = try { go() } catch (e: ActivityNotFoundException) { say(L.t("No app on this unit can pick a file (try installing a file manager)")) }

    SItem(Lang.t("Schlüssel mit Passwort", "Keys with a password"), Lang.t("Deine API-Schlüssel in einer eigenen Datei, die nur mit deinem Passwort aufgeht. Auch Sicherungen aus der früheren Version",
        "Your API keys in a file of their own that only opens with your password. Backups from the earlier version too")) {
        SButton(L.t("Back up")) { if (!busy) pick { saver.launch("horizon-nav-keys.json") } }
        SButton(L.t("Restore")) { if (!busy) pick { opener.launch(arrayOf("application/json", "text/plain", "*/*")) } }
    }

    val (uri, saving) = file ?: return
    fun drop() {
        // (nothing was written into the new file)
        if (saving) try { android.provider.DocumentsContract.deleteDocument(ctx.contentResolver, uri) } catch (e: Exception) { softFail(e) }
        file = null
    }
    var pw by remember(uri) { mutableStateOf("") }
    var again by remember(uri) { mutableStateOf("") }
    val ok = if (saving) pw.length >= KeyBackup.MIN_PASSWORD && pw == again else pw.isNotEmpty()
    fun go() {
        busy = true; file = null
        scope.launch {
            val msg = withContext(Dispatchers.IO) {
                try {
                    if (saving) {
                        val text = KeyBackup.save(prefs, pw)
                        ctx.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) }
                        Lang.t("Schlüssel gesichert. Ohne das Passwort lassen sie sich nicht wiederherstellen", "Keys saved. They can't be restored without the password")
                    } else {
                        val n = KeyBackup.restore(prefs, ctx.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }, pw)
                        Lang.t("$n Schlüssel wiederhergestellt", "$n keys restored")
                    }
                } catch (e: KeyBackup.WrongPassword) { Lang.t("Das Passwort stimmt nicht, oder die Datei ist beschädigt", "Wrong password, or the file is damaged") }
                catch (e: Exception) {
                    softFail(e)
                    if (saving) Lang.t("Die Schlüssel konnten nicht gesichert werden", "Couldn't save the keys") else Lang.t("Das ist keine Schlüssel-Sicherung", "That isn't a key backup")
                }
            }
            busy = false
            say(msg)
        }
    }
    AlertDialog(
        onDismissRequest = ::drop,
        title = { Text(if (saving) Lang.t("Passwort festlegen", "Choose a password") else Lang.t("Passwort der Sicherung", "The backup's password")) },
        text = {
            Column {
                @Composable
                fun field(v: String, label: String, on: (String) -> Unit) = OutlinedTextField(v, on, label = { Text(label) }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.padding(bottom = 8.dp))
                field(pw, if (saving) Lang.t("Mindestens ${KeyBackup.MIN_PASSWORD} Zeichen", "At least ${KeyBackup.MIN_PASSWORD} characters") else Lang.t("Passwort", "Password")) { pw = it }
                if (saving) field(again, Lang.t("Wiederholen", "Again")) { again = it }
            }
        },
        confirmButton = { TextButton(::go, enabled = ok) { Text(if (saving) L.t("Back up") else L.t("Restore")) } },
        dismissButton = { TextButton(::drop) { Text(L.t("Cancel")) } },
    )
}
