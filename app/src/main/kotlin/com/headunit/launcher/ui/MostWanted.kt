package com.headunit.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.headunit.launcher.L
import com.headunit.launcher.Lang
import com.headunit.launcher.NavEngine

/** The settings most people look for, in [SettingsIndexTest] too: a title and its page. */
internal val mostWanted = listOf("Vehicle" to 5, "Your fuel" to 11, "TomTom API key" to 16, "Avoid toll roads" to 5, "Spoken guidance" to 8, "Warn when over the limit" to 20,
    "Speed cameras" to 7, "Text and button size" to 13, "Day and night" to 0, "Overall size on the car screen" to 14, "Automatic backup" to 17)

/** At the top of the first page: a way straight to them, as there are several hundred settings. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MostWanted(engine: NavEngine) {
    val go = LocalSettingsGo.current
    SGroup(Lang.t("Am häufigsten gesucht", "Most looked for")) {
        FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (engine.isEv) SButton(Lang.t("Ladestand aus Widget", "Charge level from a widget")) { go(11, Lang.t("Ladestand aus Widget", "Charge level from a widget")) }
            for ((title, page) in mostWanted) SButton(L.t(title)) { go(page, title) }
        }
    }
}
