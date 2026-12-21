package qdvc.aliasqueue.android.app.ui.queue

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.ui.components.EmptyState
import qdvc.aliasqueue.android.app.ui.components.appBarColors
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.ui.components.rememberWhenFormatter
import qdvc.aliasqueue.android.app.ui.components.topOnlyInsets
import qdvc.aliasqueue.android.app.util.Messages
import qdvc.aliasqueue.android.app.ui.components.AddressText

/** Slot 2: every queued alias, in order, with ways to add, reorder and remove. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    loaded: Boolean,
    queue: List<Alias>,
    listState: LazyListState,
    onAddAliases: () -> Unit,
    onMarkUsed: (Alias) -> Unit,
    onCopy: (Alias) -> Unit,
    onShowLarge: (Alias) -> Unit,
    onMoveToFront: (Alias) -> Unit,
    onMoveToBack: (Alias) -> Unit,
    onDelete: (Alias) -> Unit,
) {
    val haptics = rememberHaptics()
    val whenText = rememberWhenFormatter()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Queue")
                        if (loaded) {
                            Text(
                                Messages.aliases(queue.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { haptics.tap(); onAddAliases() }) {
                        Icon(Icons.Filled.Add, contentDescription = "Add aliases")
                    }
                },
                colors = appBarColors(),
            )
        },
        contentWindowInsets = topOnlyInsets,
    ) { padding ->
        when {
            !loaded -> Box(Modifier.padding(padding).fillMaxSize())
            queue.isEmpty() -> EmptyState(
                message = "No aliases queued.\n\nCreate a few in your alias service, then " +
                    "paste them all here in one go.",
                modifier = Modifier.padding(padding),
                actionLabel = "Add aliases",
                onAction = { haptics.tap(); onAddAliases() },
            )
            else -> LazyColumn(state = listState, modifier = Modifier.padding(padding).fillMaxSize()) {
                itemsIndexed(queue, key = { _, a -> a.id }) { index, alias ->
                    QueueRow(
                        position = index,
                        alias = alias,
                        isLast = index == queue.lastIndex,
                        addedText = whenText(alias.addedAt),
                        onMarkUsed = { haptics.tap(); onMarkUsed(alias) },
                        onCopy = { onCopy(alias) },
                        onShowLarge = { haptics.tap(); onShowLarge(alias) },
                        onMoveToFront = { haptics.tap(); onMoveToFront(alias) },
                        onMoveToBack = { haptics.tap(); onMoveToBack(alias) },
                        onDelete = { haptics.tap(); onDelete(alias) },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    position: Int,
    alias: Alias,
    isLast: Boolean,
    addedText: String,
    onMarkUsed: () -> Unit,
    onCopy: () -> Unit,
    onShowLarge: () -> Unit,
    onMoveToFront: () -> Unit,
    onMoveToBack: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onMarkUsed)
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${position + 1}",
                style = MaterialTheme.typography.titleMedium,
                color = if (position == 0) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.width(28.dp),
            )
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                AddressText(
                    alias.address,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "Added $addedText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Options for ${alias.address}")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MenuItem("Mark as used…", Icons.Filled.CheckCircle) { menuOpen = false; onMarkUsed() }
                    MenuItem("Show large", Icons.Filled.Fullscreen) { menuOpen = false; onShowLarge() }
                    MenuItem("Copy", Icons.Filled.ContentCopy) { menuOpen = false; onCopy() }
                    if (position > 0) {
                        MenuItem("Move to front", Icons.Filled.VerticalAlignTop) { menuOpen = false; onMoveToFront() }
                    }
                    if (!isLast) {
                        MenuItem("Move to back", Icons.Filled.VerticalAlignBottom) { menuOpen = false; onMoveToBack() }
                    }
                    MenuItem("Delete…", Icons.Filled.Delete) { menuOpen = false; onDelete() }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    }
}

@Composable
private fun MenuItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
    )
}
