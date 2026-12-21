package qdvc.aliasqueue.android.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import qdvc.aliasqueue.android.app.data.SettingsRepository
import qdvc.aliasqueue.android.app.data.ThemeMode
import qdvc.aliasqueue.android.app.data.ThemeSpec
import qdvc.aliasqueue.android.app.ui.components.SectionLabel
import qdvc.aliasqueue.android.app.ui.components.SlideNavHost
import qdvc.aliasqueue.android.app.ui.components.appBarColors
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.util.Messages

private enum class SettingsPage(val depth: Int) {
    ROOT(0), APPEARANCE(1), LIGHT_THEME(1), DARK_THEME(1)
}

/**
 * Menu-based, hierarchical Settings (spec A5), moved through with the same depth
 * slide as elsewhere. The toolbar arrow and system back share [goBack]: up a page,
 * or close at the root. A full-screen view, so its Scaffold keeps default insets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    lightThemeId: String?,
    darkThemeId: String?,
    lightThemes: List<ThemeSpec>,
    darkThemes: List<ThemeSpec>,
    nextCount: Int,
    lowStockAt: Int,
    queuedCount: Int,
    usedCount: Int,
    onSetMode: (ThemeMode) -> Unit,
    onSetLight: (String) -> Unit,
    onSetDark: (String) -> Unit,
    onSetNextCount: (Int) -> Unit,
    onSetLowStockAt: (Int) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onClose: () -> Unit,
    snackbarHost: SnackbarHostState,
) {
    val haptics = rememberHaptics()
    var page by remember { mutableStateOf(SettingsPage.ROOT) }
    val goBack: () -> Unit = {
        if (page == SettingsPage.ROOT) onClose() else page = SettingsPage.ROOT
    }
    BackHandler { goBack() }

    val title = when (page) {
        SettingsPage.ROOT -> "Settings"
        SettingsPage.APPEARANCE -> "Appearance"
        SettingsPage.LIGHT_THEME -> "Light mode style"
        SettingsPage.DARK_THEME -> "Dark mode style"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = { haptics.tap(); goBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = appBarColors(),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHost) },
    ) { padding ->
        SlideNavHost(
            target = page,
            depthOf = { it.depth },
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) { p ->
            val open: (SettingsPage) -> Unit = { haptics.tap(); page = it }
            when (p) {
                SettingsPage.ROOT -> LazyColumn(Modifier.fillMaxSize()) {
                    item { SectionLabel("Appearance") }
                    item {
                        SettingRow(
                            title = "Appearance",
                            subtitle = modeLabel(themeMode),
                            icon = Icons.Filled.Palette,
                            onClick = { open(SettingsPage.APPEARANCE) },
                        )
                    }
                    item {
                        SettingRow(
                            title = "Light mode style",
                            subtitle = nameOf(lightThemes, lightThemeId, "light"),
                            icon = Icons.Filled.LightMode,
                            onClick = { open(SettingsPage.LIGHT_THEME) },
                        )
                    }
                    item {
                        SettingRow(
                            title = "Dark mode style",
                            subtitle = nameOf(darkThemes, darkThemeId, "dark"),
                            icon = Icons.Filled.DarkMode,
                            onClick = { open(SettingsPage.DARK_THEME) },
                        )
                    }

                    item { SectionLabel("Queue") }
                    item {
                        StepperRow(
                            title = "Shown on Next",
                            subtitle = Messages.aliases(nextCount),
                            icon = Icons.Filled.ViewAgenda,
                            value = nextCount,
                            min = SettingsRepository.MIN_NEXT_COUNT,
                            max = SettingsRepository.MAX_NEXT_COUNT,
                            onChange = { haptics.tap(); onSetNextCount(it) },
                        )
                    }
                    item {
                        StepperRow(
                            title = "Low-stock warning",
                            subtitle = if (lowStockAt == 0) "Off"
                            else "When ${lowStockAt} or fewer are left",
                            icon = Icons.Filled.Warning,
                            value = lowStockAt,
                            min = SettingsRepository.MIN_LOW_STOCK_AT,
                            max = SettingsRepository.MAX_LOW_STOCK_AT,
                            onChange = { haptics.tap(); onSetLowStockAt(it) },
                        )
                    }

                    item { SectionLabel("Backup") }
                    item {
                        SettingRow(
                            title = "Export backup…",
                            subtitle = "Save all ${Messages.aliases(queuedCount + usedCount)} " +
                                "and their records to a file",
                            icon = Icons.Filled.FileUpload,
                            onClick = { haptics.tap(); onExport() },
                        )
                    }
                    item {
                        SettingRow(
                            title = "Import backup…",
                            subtitle = "Add aliases from a backup file; ones already here are skipped",
                            icon = Icons.Filled.FileDownload,
                            onClick = { haptics.tap(); onImport() },
                        )
                    }

                    item { SectionLabel("About") }
                    item {
                        SettingRow(
                            title = "Where your aliases are kept",
                            subtitle = "Only on this phone, in the app's private storage (and in " +
                                "Android's own app backup, if you use it). Export a backup to keep " +
                                "a copy of your own.",
                            icon = Icons.Filled.Info,
                            onClick = null,
                        )
                    }
                }
                SettingsPage.APPEARANCE -> LazyColumn(Modifier.fillMaxSize()) {
                    items(ThemeMode.entries) { m ->
                        ChoiceRow(modeLabel(m), m == themeMode) { haptics.tap(); onSetMode(m) }
                    }
                }
                SettingsPage.LIGHT_THEME -> ThemeChoices(lightThemes, lightThemeId, "light") {
                    haptics.tap(); onSetLight(it)
                }
                SettingsPage.DARK_THEME -> ThemeChoices(darkThemes, darkThemeId, "dark") {
                    haptics.tap(); onSetDark(it)
                }
            }
        }
    }
}

private fun modeLabel(m: ThemeMode) = when (m) {
    ThemeMode.AUTOMATIC -> "Automatic"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

/** The selected theme's id, falling back the same way ThemeRepository.resolve does. */
private fun effectiveId(themes: List<ThemeSpec>, selectedId: String?, defaultId: String): String? =
    themes.firstOrNull { it.id == selectedId }?.id
        ?: themes.firstOrNull { it.id == defaultId }?.id
        ?: themes.firstOrNull()?.id

private fun nameOf(themes: List<ThemeSpec>, selectedId: String?, defaultId: String): String {
    val id = effectiveId(themes, selectedId, defaultId)
    return themes.firstOrNull { it.id == id }?.name ?: "Default"
}

@Composable
private fun ThemeChoices(
    themes: List<ThemeSpec>,
    selectedId: String?,
    defaultId: String,
    onSet: (String) -> Unit,
) {
    val effective = effectiveId(themes, selectedId, defaultId)
    LazyColumn(Modifier.fillMaxSize()) {
        items(themes, key = { it.id }) { t ->
            ChoiceRow(t.name, t.id == effective) { onSet(t.id) }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    onClick: (() -> Unit)?,
    trailing: @Composable (() -> Unit)? = null,
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(start = 16.dp, end = if (trailing != null) 4.dp else 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 16.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null) trailing()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    }
}

@Composable
private fun StepperRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
) {
    SettingRow(title = title, subtitle = subtitle, icon = icon, onClick = null) {
        // A stepper at its limit is disabled, and a disabled control is silent (A9).
        IconButton(onClick = { onChange(value - 1) }, enabled = value > min) {
            Icon(Icons.Filled.Remove, contentDescription = "Decrease $title")
        }
        Text(
            "$value",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp),
        )
        IconButton(onClick = { onChange(value + 1) }, enabled = value < max) {
            Icon(Icons.Filled.Add, contentDescription = "Increase $title")
        }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
        }
    }
}
