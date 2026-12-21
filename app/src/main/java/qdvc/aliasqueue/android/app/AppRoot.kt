package qdvc.aliasqueue.android.app

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.model.AliasBook
import qdvc.aliasqueue.android.app.ui.components.BottomBar
import qdvc.aliasqueue.android.app.ui.components.OverlayHost
import qdvc.aliasqueue.android.app.ui.components.SlotSwitchHost
import qdvc.aliasqueue.android.app.ui.components.rememberHaptics
import qdvc.aliasqueue.android.app.ui.dialogs.AddAliasesDialog
import qdvc.aliasqueue.android.app.ui.dialogs.ConfirmDialog
import qdvc.aliasqueue.android.app.ui.dialogs.EditRecordDialog
import qdvc.aliasqueue.android.app.ui.dialogs.MarkUsedDialog
import qdvc.aliasqueue.android.app.ui.next.NextScreen
import qdvc.aliasqueue.android.app.ui.queue.QueueScreen
import qdvc.aliasqueue.android.app.ui.settings.SettingsScreen
import qdvc.aliasqueue.android.app.ui.showlarge.ShowLargeScreen
import qdvc.aliasqueue.android.app.ui.theme.QDVCTheme
import qdvc.aliasqueue.android.app.ui.theme.resolveDark
import qdvc.aliasqueue.android.app.ui.used.UsedScreen

@Composable
fun AppRoot(vm: AppViewModel, onDarkResolved: (Boolean) -> Unit) {
    val mode by vm.themeMode.collectAsStateWithLifecycle()
    val lightId by vm.lightThemeId.collectAsStateWithLifecycle()
    val darkId by vm.darkThemeId.collectAsStateWithLifecycle()
    val dark = resolveDark(mode)
    // Keep the system-bar icon contrast in step with the app's own light/dark mode.
    LaunchedEffect(dark) { onDarkResolved(dark) }
    // The ids are keys so that choosing another style re-resolves the theme.
    val spec = remember(dark, lightId, darkId) { vm.themeFor(dark) }

    QDVCTheme(spec = spec, darkTheme = dark) {
        // The root Surface also provides LocalContentColor, so no Text anywhere
        // falls back to black in dark mode (Cursed Knowledge).
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AppContent(vm)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppContent(vm: AppViewModel) {
    val context = LocalContext.current
    val haptics = rememberHaptics()

    val aliases by vm.aliases.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val tab by vm.tab.collectAsStateWithLifecycle()
    val usedDetailId by vm.usedDetailId.collectAsStateWithLifecycle()
    val prompt by vm.prompt.collectAsStateWithLifecycle()
    val overlay by vm.overlay.collectAsStateWithLifecycle()
    val snack by vm.snack.collectAsStateWithLifecycle()
    val nextCount by vm.nextCount.collectAsStateWithLifecycle()
    val lowStockAt by vm.lowStockAt.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val lightId by vm.lightThemeId.collectAsStateWithLifecycle()
    val darkId by vm.darkThemeId.collectAsStateWithLifecycle()

    val queue = remember(aliases) { AliasBook.queue(aliases) }
    val used = remember(aliases) { AliasBook.used(aliases) }

    // List positions are held here, above the AnimatedContent that swaps tabs,
    // because that discards the outgoing tab's composition: anything remembered
    // inside a tab would be back at the top on every visit (spec B2).
    val nextListState = rememberLazyListState()
    val queueListState = rememberLazyListState()
    val usedListState = rememberLazyListState()

    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(snack) {
        val s = snack ?: return@LaunchedEffect
        val undo = s.undo
        val result = snackbarHost.showSnackbar(
            message = s.message,
            actionLabel = if (undo != null) "Undo" else null,
            duration = if (undo != null) SnackbarDuration.Long else SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed && undo != null) {
            haptics.reject()
            vm.undo(undo)
        }
        vm.clearSnack(s.id)
    }

    val copy: (Alias) -> Unit = { alias ->
        haptics.tap()
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("Email alias", alias.address))
        // From Android 13 the system shows its own confirmation of a copy.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            vm.showMessage("Copied ${alias.address}")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.exportTo(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) vm.importFrom(uri) }

    // System back on Queue or Used returns to Next; on Next it closes the app.
    // The Used record view and the overlays register their own handlers, each
    // sharing one lambda with its toolbar arrow (spec A2/B2).
    BackHandler(enabled = overlay == null && tab != Tab.NEXT &&
        !(tab == Tab.USED && usedDetailId != null)) {
        vm.backToNext()
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                // Hidden while the keyboard is up, so nothing sits between a field
                // and the keyboard and the content gets the bar's height back
                // (spec B2; Cursed Knowledge "The keyboard leaves a huge gap").
                if (!WindowInsets.isImeVisible) {
                    BottomBar(current = tab, onSelect = vm::selectTab)
                }
            },
            snackbarHost = { SnackbarHost(snackbarHost) },
            // The outer Scaffold owns no inset: the bottom bar owns the bottom edge,
            // each screen's top bar owns the top (spec B2).
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
                SlotSwitchHost(target = tab) { shownTab ->
                    when (shownTab) {
                        Tab.NEXT -> NextScreen(
                            loaded = loaded,
                            queue = queue,
                            shownCount = nextCount,
                            lowStockAt = lowStockAt,
                            listState = nextListState,
                            onMarkUsed = { vm.askMarkUsed(it.id) },
                            onCopy = copy,
                            onShowLarge = { vm.openShowLarge(it.id) },
                            onAddAliases = vm::askAddAliases,
                            onOpenSettings = vm::openSettings,
                        )
                        Tab.QUEUE -> QueueScreen(
                            loaded = loaded,
                            queue = queue,
                            listState = queueListState,
                            onAddAliases = vm::askAddAliases,
                            onMarkUsed = { vm.askMarkUsed(it.id) },
                            onCopy = copy,
                            onShowLarge = { vm.openShowLarge(it.id) },
                            onMoveToFront = { vm.moveToFront(it.id) },
                            onMoveToBack = { vm.moveToBack(it.id) },
                            onDelete = { vm.askDelete(it.id) },
                        )
                        Tab.USED -> UsedScreen(
                            loaded = loaded,
                            used = used,
                            detailId = usedDetailId,
                            listState = usedListState,
                            onOpenRecord = vm::openRecord,
                            onCloseRecord = vm::closeRecord,
                            onCopy = copy,
                            onShowLarge = { vm.openShowLarge(it.id) },
                            onEdit = { vm.askEditRecord(it.id) },
                            onReturnToQueue = { vm.askReturnToQueue(it.id) },
                            onDelete = { vm.askDelete(it.id) },
                        )
                    }
                }
            }
        }

        OverlayHost(target = overlay) { shown ->
            when (shown) {
                null -> Unit
                Overlay.Settings -> SettingsScreen(
                    themeMode = themeMode,
                    lightThemeId = lightId,
                    darkThemeId = darkId,
                    lightThemes = vm.lightThemes(),
                    darkThemes = vm.darkThemes(),
                    nextCount = nextCount,
                    lowStockAt = lowStockAt,
                    queuedCount = queue.size,
                    usedCount = used.size,
                    onSetMode = vm::setThemeMode,
                    onSetLight = vm::setLightTheme,
                    onSetDark = vm::setDarkTheme,
                    onSetNextCount = vm::setNextCount,
                    onSetLowStockAt = vm::setLowStockAt,
                    onExport = { exportLauncher.launch(vm.backupFileName()) },
                    onImport = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    onClose = vm::closeOverlay,
                    snackbarHost = snackbarHost,
                )
                is Overlay.ShowLarge -> ShowLargeScreen(
                    alias = aliases.firstOrNull { it.id == shown.aliasId },
                    onClose = vm::closeOverlay,
                    onMarkUsed = { vm.askMarkUsed(it.id) },
                    onCopy = copy,
                    snackbarHost = snackbarHost,
                )
            }
        }
    }

    Prompts(
        prompt = prompt,
        aliases = aliases,
        vm = vm,
    )
}

/** Renders the current dialog, if any. Dialogs are their own windows, so they sit above everything. */
@Composable
private fun Prompts(prompt: Prompt?, aliases: List<Alias>, vm: AppViewModel) {
    fun find(id: String) = aliases.firstOrNull { it.id == id }
    when (prompt) {
        null -> Unit
        Prompt.AddAliases -> AddAliasesDialog(
            existing = remember(aliases) { aliases.mapTo(HashSet()) { it.address.lowercase() } },
            onAdd = vm::addAliases,
            onDismiss = vm::dismissPrompt,
        )
        is Prompt.MarkUsed -> {
            val alias = find(prompt.aliasId)
            if (alias == null || alias.isUsed) {
                LaunchedEffect(prompt) { vm.dismissPrompt() }
            } else {
                MarkUsedDialog(
                    alias = alias,
                    onConfirm = { service, note -> vm.markUsed(alias.id, service, note) },
                    onDismiss = vm::dismissPrompt,
                )
            }
        }
        is Prompt.DeleteAlias -> {
            val alias = find(prompt.aliasId)
            if (alias == null) {
                LaunchedEffect(prompt) { vm.dismissPrompt() }
            } else {
                ConfirmDialog(
                    title = if (alias.isUsed) "Delete this record?" else "Delete this alias?",
                    message = (if (alias.isUsed) {
                        "${alias.address} and its record will be removed from this app."
                    } else {
                        "${alias.address} will be removed from the queue."
                    }) + " The alias itself still exists at your email provider.",
                    confirmLabel = "Delete",
                    destructive = true,
                    onConfirm = { vm.delete(alias.id) },
                    onDismiss = vm::dismissPrompt,
                )
            }
        }
        is Prompt.ReturnToQueue -> {
            val alias = find(prompt.aliasId)
            if (alias == null || !alias.isUsed) {
                LaunchedEffect(prompt) { vm.dismissPrompt() }
            } else {
                ConfirmDialog(
                    title = "Put back in the queue?",
                    message = "${alias.address} goes to the front of the queue, and its record " +
                        "(what it was used for, and when) is cleared. Use this if it was never " +
                        "actually handed out.",
                    confirmLabel = "Put back",
                    destructive = false,
                    onConfirm = { vm.returnToQueue(alias.id) },
                    onDismiss = vm::dismissPrompt,
                )
            }
        }
        is Prompt.EditRecord -> {
            val alias = find(prompt.aliasId)
            if (alias == null || !alias.isUsed) {
                LaunchedEffect(prompt) { vm.dismissPrompt() }
            } else {
                EditRecordDialog(
                    alias = alias,
                    onSave = { service, note -> vm.editRecord(alias.id, service, note) },
                    onDismiss = vm::dismissPrompt,
                )
            }
        }
    }
}
