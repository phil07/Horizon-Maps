package com.headunit.launcher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import com.headunit.launcher.PreferenceKeys

/** The trip card's figures with a picture beside each instead of a word under it (Settings › Cards › Trip card, original #655). */
internal object TripIcon {
    val LEFT: ImageVector get() = Icons.Rounded.Timelapse
    val ARRIVE: ImageVector get() = Icons.Rounded.SportsScore
    val DIST: ImageVector get() = Icons.Rounded.Route
    val BATTERY: ImageVector get() = Icons.Rounded.BatteryStd
}

internal fun tripIcons(): Boolean = AppLook.prefs?.b(PreferenceKeys.TRIP_ICONS, false) == true

/** [figure] with [icon] before it; [label] is what TalkBack reads for it. */
@Composable
internal fun FigureIcon(icon: ImageVector, label: String, size: Dp, modifier: Modifier = Modifier, figure: @Composable () -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, label, tint = LocalVw.current.sub, modifier = Modifier.size(size))
        Column(Modifier.padding(start = 5.dp)) { figure() }
    }
}
