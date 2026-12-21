package qdvc.aliasqueue.android.app.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import qdvc.aliasqueue.android.app.Tab

/**
 * The bottom navigation bar.
 *
 * It blends into the system navigation bar (back/home/recents) like this: the
 * system bar is made fully transparent with its contrast scrim off (see
 * MainActivity), and this bar keeps its default `windowInsets`, so it extends
 * down behind the system buttons and its own colour shows through. The colour is
 * the plain `surface` with `tonalElevation = 0.dp`, because Material 3 otherwise
 * tints the bar, and the top app bars use the same `surface`, so the top and
 * bottom of the screen read as one continuous surface (spec A6/B2/B4).
 */
@Composable
fun BottomBar(
    current: Tab,
    onSelect: (Tab) -> Unit,
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        NavItem(current, Tab.NEXT, "Next", Icons.Filled.AlternateEmail, onSelect)
        NavItem(current, Tab.QUEUE, "Queue", Icons.AutoMirrored.Filled.List, onSelect)
        NavItem(current, Tab.USED, "Used", Icons.Filled.History, onSelect)
    }
}

@Composable
private fun RowScope.NavItem(
    current: Tab,
    tab: Tab,
    label: String,
    icon: ImageVector,
    onSelect: (Tab) -> Unit,
) {
    val haptics = rememberHaptics()
    NavigationBarItem(
        selected = current == tab,
        onClick = { haptics.tap(); onSelect(tab) },
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
    )
}
