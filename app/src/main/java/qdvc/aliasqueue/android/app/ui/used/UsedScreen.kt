package qdvc.aliasqueue.android.app.ui.used

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.ui.components.EmptyState
import qdvc.aliasqueue.android.app.ui.components.SectionLabel
import qdvc.aliasqueue.android.app.ui.components.SlideNavHost
import qdvc.aliasqueue.android.app.ui.components.appBarColors
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.ui.components.rememberWhenFormatter
import qdvc.aliasqueue.android.app.ui.components.topOnlyInsets
import qdvc.aliasqueue.android.app.util.Messages
import qdvc.aliasqueue.android.app.ui.components.AddressText
import qdvc.aliasqueue.android.app.ui.components.IconLabelButton

/**
 * Slot 3: what each alias was used for. Two levels — the list, and one record —
 * moved between with the depth slide. The toolbar back arrow and the system back
 * button share one lambda ([onCloseRecord]), so they can never disagree (spec A2).
 */
@Composable
fun UsedScreen(
    loaded: Boolean,
    used: List<Alias>,
    detailId: String?,
    listState: LazyListState,
    onOpenRecord: (String) -> Unit,
    onCloseRecord: () -> Unit,
    onCopy: (Alias) -> Unit,
    onShowLarge: (Alias) -> Unit,
    onEdit: (Alias) -> Unit,
    onReturnToQueue: (Alias) -> Unit,
    onDelete: (Alias) -> Unit,
) {
    BackHandler(enabled = detailId != null) { onCloseRecord() }

    SlideNavHost(target = detailId, depthOf = { if (it == null) 0 else 1 }) { shownId ->
        if (shownId == null) {
            UsedList(loaded, used, listState, onOpenRecord)
        } else {
            RecordView(
                // Never fall back to another record if this one has gone (spec A8).
                alias = used.firstOrNull { it.id == shownId },
                onBack = onCloseRecord,
                onCopy = onCopy,
                onShowLarge = onShowLarge,
                onEdit = onEdit,
                onReturnToQueue = onReturnToQueue,
                onDelete = onDelete,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UsedList(
    loaded: Boolean,
    used: List<Alias>,
    listState: LazyListState,
    onOpenRecord: (String) -> Unit,
) {
    val haptics = rememberHaptics()
    val whenText = rememberWhenFormatter()
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(used, query) {
        val q = query.trim()
        if (q.isEmpty()) used else used.filter {
            it.address.contains(q, ignoreCase = true) ||
                (it.service?.contains(q, ignoreCase = true) ?: false) ||
                (it.note?.contains(q, ignoreCase = true) ?: false)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Used")
                        if (loaded) {
                            Text(
                                Messages.aliases(used.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            !loaded -> Box(Modifier.padding(padding).fillMaxSize())
            used.isEmpty() -> EmptyState(
                message = "Nothing used yet.\n\nWhen you hand out an alias from Next, it " +
                    "appears here with what it was for.",
                modifier = Modifier.padding(padding),
            )
            else -> Column(Modifier.padding(padding).fillMaxSize()) {
                // The search field sits above the list rather than inside it, so the
                // list's own scroll position stays a plain row index.
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search services, aliases and notes") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
                if (shown.isEmpty()) {
                    EmptyState("Nothing matches “${query.trim()}”.")
                } else {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(shown, key = { it.id }) { alias ->
                            UsedRow(
                                alias = alias,
                                usedText = alias.usedAt?.let(whenText) ?: "",
                                onClick = { haptics.tap(); onOpenRecord(alias.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsedRow(alias: Alias, usedText: String, onClick: () -> Unit) {
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                alias.service ?: "No service recorded",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (alias.service != null) FontWeight.SemiBold else FontWeight.Normal,
                color = if (alias.service != null) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AddressText(
                alias.address,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                usedText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordView(
    alias: Alias?,
    onBack: () -> Unit,
    onCopy: (Alias) -> Unit,
    onShowLarge: (Alias) -> Unit,
    onEdit: (Alias) -> Unit,
    onReturnToQueue: (Alias) -> Unit,
    onDelete: (Alias) -> Unit,
) {
    val haptics = rememberHaptics()
    val whenText = rememberWhenFormatter()
    var menuOpen by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(alias?.service ?: "Record") },
                navigationIcon = {
                    IconButton(onClick = { haptics.tap(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (alias != null) {
                        IconButton(onClick = { haptics.tap(); onEdit(alias) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit record")
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Put back in the queue…") },
                                    leadingIcon = { Icon(Icons.Filled.Restore, contentDescription = null) },
                                    onClick = { menuOpen = false; haptics.tap(); onReturnToQueue(alias) },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete…") },
                                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                    onClick = { menuOpen = false; haptics.tap(); onDelete(alias) },
                                )
                            }
                        }
                    }
                },
                colors = appBarColors(),
            )
        },
        contentWindowInsets = topOnlyInsets,
    ) { padding ->
        if (alias == null) {
            EmptyState("This record no longer exists.", modifier = Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            SectionLabel("Alias")
            AddressText(
                alias.address,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Row(Modifier.padding(horizontal = 4.dp)) {
                IconLabelButton(Icons.Filled.ContentCopy, "Copy", { onCopy(alias) })
                IconLabelButton(Icons.Filled.Fullscreen, "Show large", { haptics.tap(); onShowLarge(alias) })
            }
            Field("Used for", alias.service ?: "Not recorded", dim = alias.service == null)
            Field("Used", alias.usedAt?.let(whenText) ?: "")
            Field("Added to the queue", whenText(alias.addedAt))
            if (alias.note != null) Field("Note", alias.note)
        }
    }
}

@Composable
private fun Field(label: String, value: String, dim: Boolean = false) {
    SectionLabel(label)
    Text(
        value,
        style = MaterialTheme.typography.bodyLarge,
        color = if (dim) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
