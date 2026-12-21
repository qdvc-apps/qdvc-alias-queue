package qdvc.aliasqueue.android.app.ui.next

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.ui.components.AddressText
import qdvc.aliasqueue.android.app.ui.components.EmptyState
import qdvc.aliasqueue.android.app.ui.components.IconLabelButton
import qdvc.aliasqueue.android.app.ui.components.appBarColors
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.ui.components.topOnlyInsets
import qdvc.aliasqueue.android.app.util.Messages

/**
 * Slot 1, the home surface: the next few aliases, ready to hand out. Tapping one
 * asks what it is being used for and marks it used. Settings lives in this
 * screen's overflow menu (spec A2: Settings is reached from the home root).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextScreen(
    loaded: Boolean,
    queue: List<Alias>,
    shownCount: Int,
    lowStockAt: Int,
    listState: LazyListState,
    onMarkUsed: (Alias) -> Unit,
    onCopy: (Alias) -> Unit,
    onShowLarge: (Alias) -> Unit,
    onAddAliases: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val haptics = rememberHaptics()
    var menuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Next up")
                        if (loaded) {
                            Text(
                                "${Messages.aliases(queue.size)} in the queue",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    Box {
                        // Opening a menu is not a change, so it is silent (A9).
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Add aliases") },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = { menuOpen = false; haptics.tap(); onAddAliases() },
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                onClick = { menuOpen = false; haptics.tap(); onOpenSettings() },
                            )
                        }
                    }
                },
                colors = appBarColors(),
            )
        },
        contentWindowInsets = topOnlyInsets,
    ) { padding ->
        when {
            // Loading takes milliseconds; show nothing rather than a flash of the
            // empty state.
            !loaded -> Box(Modifier.padding(padding).fillMaxSize())
            queue.isEmpty() -> EmptyState(
                message = "Your queue is empty.\n\nAdd a few aliases now, so one is ready " +
                    "the next time someone asks for your email address.",
                modifier = Modifier.padding(padding),
                actionLabel = "Add aliases",
                onAction = { haptics.tap(); onAddAliases() },
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val warning = Messages.lowStock(queue.size, lowStockAt)
                if (warning != null) {
                    item(key = "low-stock") {
                        LowStockBanner(warning, onAdd = { haptics.tap(); onAddAliases() })
                    }
                }
                itemsIndexed(queue.take(shownCount), key = { _, a -> a.id }) { index, alias ->
                    AliasCard(
                        alias = alias,
                        position = index,
                        onMarkUsed = { haptics.tap(); onMarkUsed(alias) },
                        onCopy = { onCopy(alias) },
                        onShowLarge = { haptics.tap(); onShowLarge(alias) },
                    )
                }
                val more = queue.size - shownCount
                if (more > 0) {
                    item(key = "more") {
                        Text(
                            "and ${more} more in the queue",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AliasCard(
    alias: Alias,
    position: Int,
    onMarkUsed: () -> Unit,
    onCopy: () -> Unit,
    onShowLarge: () -> Unit,
) {
    val first = position == 0
    Card(
        onClick = onMarkUsed,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = if (first) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
            Text(
                if (first) "NEXT UP: TAP TO MARK AS USED" else "#${position + 1}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (first) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            // The address gets the card's full width, on one line; the buttons
            // sit on their own row below rather than squeezing it.
            AddressText(
                alias.address,
                style = if (first) MaterialTheme.typography.titleLarge
                else MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp),
            )
            // A TextButton has its own 12dp inner padding, so a 4dp row inset lines
            // the icons up with the text above.
            Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                IconLabelButton(Icons.Filled.ContentCopy, "Copy", onCopy)
                IconLabelButton(Icons.Filled.Fullscreen, "Show large", onShowLarge)
            }
        }
    }
}

@Composable
private fun LowStockBanner(text: String, onAdd: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = onAdd) { Text("Add more") }
        }
    }
}
