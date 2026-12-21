package qdvc.aliasqueue.android.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import qdvc.aliasqueue.android.app.data.AliasRepository
import qdvc.aliasqueue.android.app.data.SettingsRepository
import qdvc.aliasqueue.android.app.data.ThemeMode
import qdvc.aliasqueue.android.app.data.ThemeRepository
import qdvc.aliasqueue.android.app.data.ThemeSpec
import qdvc.aliasqueue.android.app.model.Alias
import qdvc.aliasqueue.android.app.model.AliasBook
import qdvc.aliasqueue.android.app.util.AliasParsing
import qdvc.aliasqueue.android.app.util.DateFormatting
import qdvc.aliasqueue.android.app.util.Messages
import java.time.ZoneId
import java.util.UUID

/** The three bottom-bar slots. All are destinations; there is no action slot. */
enum class Tab { NEXT, QUEUE, USED }

/** A dialog asking the user for something. Only one is shown at a time. */
sealed interface Prompt {
    data object AddAliases : Prompt
    data class MarkUsed(val aliasId: String) : Prompt
    data class DeleteAlias(val aliasId: String) : Prompt
    data class ReturnToQueue(val aliasId: String) : Prompt
    data class EditRecord(val aliasId: String) : Prompt
}

/** A full-screen view laid over the tabs. */
sealed interface Overlay {
    data object Settings : Overlay
    data class ShowLarge(val aliasId: String) : Overlay
}

/** Something to undo from the snackbar. */
sealed interface Undo {
    data class MarkUsed(val aliasId: String, val queueIndex: Int) : Undo
}

/** A snackbar message; [id] makes two identical messages distinct events. */
data class Snack(val id: Long, val message: String, val undo: Undo? = null)

/**
 * Owns all application state (spec B1). Screens are stateless projections of the
 * flows here, and call back into the plain functions below.
 *
 * Every change to the alias list goes through [commit], which runs one change at
 * a time: it computes the new list from the current one, writes it to disk, and
 * only then publishes it. A failed write therefore changes nothing on screen and
 * tells the user (spec A8: failed writes are never silent). Writing a list of a
 * few dozen entries takes milliseconds, so there is no optimistic update to roll
 * back.
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AliasRepository(app)
    private val settings = SettingsRepository(app)
    private val themes = ThemeRepository(app)
    private val clock: () -> Long = System::currentTimeMillis
    private val newId: () -> String = { UUID.randomUUID().toString() }

    private val _aliases = MutableStateFlow<List<Alias>>(emptyList())
    val aliases: StateFlow<List<Alias>> = _aliases.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _tab = MutableStateFlow(Tab.NEXT)
    val tab: StateFlow<Tab> = _tab.asStateFlow()

    /** The record open on the Used tab, or null for the list. */
    private val _usedDetailId = MutableStateFlow<String?>(null)
    val usedDetailId: StateFlow<String?> = _usedDetailId.asStateFlow()

    private val _prompt = MutableStateFlow<Prompt?>(null)
    val prompt: StateFlow<Prompt?> = _prompt.asStateFlow()

    private val _overlay = MutableStateFlow<Overlay?>(null)
    val overlay: StateFlow<Overlay?> = _overlay.asStateFlow()

    private val _snack = MutableStateFlow<Snack?>(null)
    val snack: StateFlow<Snack?> = _snack.asStateFlow()
    private var snackSeq = 0L

    val themeMode: StateFlow<ThemeMode> =
        settings.themeMode.stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.AUTOMATIC)
    val lightThemeId: StateFlow<String?> =
        settings.lightThemeId.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val darkThemeId: StateFlow<String?> =
        settings.darkThemeId.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val nextCount: StateFlow<Int> =
        settings.nextCount.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_NEXT_COUNT)
    val lowStockAt: StateFlow<Int> =
        settings.lowStockAt.stateIn(viewModelScope, SharingStarted.Eagerly, SettingsRepository.DEFAULT_LOW_STOCK_AT)

    /** Serialises loading and every change, so writes can never land out of order. */
    private val lock = Mutex()

    /**
     * Set when the saved file couldn't be read *and* couldn't be preserved. Writing
     * would then destroy the only copy, so changes are refused until the app is
     * restarted (by which time the problem may have cleared).
     */
    private var writesBlocked = false

    init {
        viewModelScope.launch {
            lock.withLock {
                when (val r = repo.load()) {
                    is AliasRepository.LoadResult.Ok -> _aliases.value = r.aliases
                    is AliasRepository.LoadResult.Unreadable -> {
                        _aliases.value = emptyList()
                        if (r.keptAs != null) {
                            showMessage(
                                "Your saved aliases couldn't be read, so the app started empty. " +
                                    "The damaged file was kept as ${r.keptAs}."
                            )
                        } else {
                            writesBlocked = true
                            showMessage(
                                "Your saved aliases couldn't be read. Changes are paused so " +
                                    "nothing is overwritten; please restart the app."
                            )
                        }
                    }
                }
                _loaded.value = true
            }
        }
    }

    // --- themes ------------------------------------------------------------ //

    fun lightThemes(): List<ThemeSpec> = themes.light()
    fun darkThemes(): List<ThemeSpec> = themes.dark()
    fun themeFor(dark: Boolean): ThemeSpec? =
        themes.resolve(dark, if (dark) darkThemeId.value else lightThemeId.value)

    // --- navigation -------------------------------------------------------- //

    fun selectTab(tab: Tab) {
        // Re-tapping Used while a record is open goes back to the list (spec A2's
        // "re-tap to go to the top", applied to the one slot that has depth).
        if (tab == Tab.USED && _tab.value == Tab.USED) _usedDetailId.value = null
        _tab.value = tab
    }

    /** System back on a non-Next tab returns to Next; on Next the app closes. */
    fun backToNext() {
        _tab.value = Tab.NEXT
    }

    fun openRecord(id: String) {
        _usedDetailId.value = id
    }

    fun closeRecord() {
        _usedDetailId.value = null
    }

    fun openSettings() {
        _overlay.value = Overlay.Settings
    }

    fun openShowLarge(id: String) {
        _overlay.value = Overlay.ShowLarge(id)
    }

    fun closeOverlay() {
        _overlay.value = null
    }

    // --- prompts ----------------------------------------------------------- //

    fun askAddAliases() { _prompt.value = Prompt.AddAliases }
    fun askMarkUsed(id: String) { _prompt.value = Prompt.MarkUsed(id) }
    fun askDelete(id: String) { _prompt.value = Prompt.DeleteAlias(id) }
    fun askReturnToQueue(id: String) { _prompt.value = Prompt.ReturnToQueue(id) }
    fun askEditRecord(id: String) { _prompt.value = Prompt.EditRecord(id) }
    fun dismissPrompt() { _prompt.value = null }

    // --- changes to the list ---------------------------------------------- //

    fun addAliases(text: String) {
        _prompt.value = null
        val parsed = AliasParsing.parse(text)
        commit<AliasBook.AddResult>({ list ->
            val r = AliasBook.add(list, parsed.valid, clock(), newId)
            r.list to r
        }) { r ->
            showMessage(Messages.added(r.added.size, r.duplicates.size, parsed.invalid.size))
        }
    }

    fun markUsed(id: String, service: String, note: String) {
        _prompt.value = null
        commit<Int>({ list ->
            val index = AliasBook.queueIndexOf(list, id)
            AliasBook.markUsed(list, id, service, note, clock())?.let { it to index }
        }) { index ->
            val o = _overlay.value
            if (o is Overlay.ShowLarge && o.aliasId == id) _overlay.value = null
            showMessage(Messages.markedUsed(service), Undo.MarkUsed(id, index))
        }
    }

    fun undo(undo: Undo) {
        when (undo) {
            is Undo.MarkUsed -> commit<Unit>({ list ->
                AliasBook.returnToQueue(list, undo.aliasId, undo.queueIndex)?.let { it to Unit }
            }) { showMessage("Back in the queue.") }
        }
    }

    fun returnToQueue(id: String) {
        _prompt.value = null
        commit<Unit>({ list -> AliasBook.returnToQueue(list, id, 0)?.let { it to Unit } }) {
            if (_usedDetailId.value == id) _usedDetailId.value = null
            showMessage("Back at the front of the queue.")
        }
    }

    fun editRecord(id: String, service: String, note: String) {
        _prompt.value = null
        commit<Unit>({ list -> AliasBook.editRecord(list, id, service, note)?.let { it to Unit } }) {
            showMessage("Record updated.")
        }
    }

    fun delete(id: String) {
        _prompt.value = null
        commit<Unit>({ list -> AliasBook.delete(list, id)?.let { it to Unit } }) {
            if (_usedDetailId.value == id) _usedDetailId.value = null
            val o = _overlay.value
            if (o is Overlay.ShowLarge && o.aliasId == id) _overlay.value = null
            showMessage("Deleted.")
        }
    }

    fun moveToFront(id: String) {
        commit<Unit>({ list -> AliasBook.moveToFront(list, id)?.let { it to Unit } }) {
            showMessage("Moved to the front of the queue.")
        }
    }

    fun moveToBack(id: String) {
        commit<Unit>({ list -> AliasBook.moveToBack(list, id)?.let { it to Unit } }) {
            showMessage("Moved to the back of the queue.")
        }
    }

    // --- backup ------------------------------------------------------------ //

    fun backupFileName(): String = DateFormatting.backupFileName(clock(), ZoneId.systemDefault())

    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            val snapshot = lock.withLock { _aliases.value }
            val ok = repo.exportTo(uri, snapshot)
            showMessage(
                if (ok) "Backup saved: ${Messages.aliases(snapshot.size)}."
                else "Couldn't write the backup file."
            )
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            when (val r = repo.importFrom(uri)) {
                AliasRepository.ImportResult.Failed -> showMessage("Couldn't read that file.")
                is AliasRepository.ImportResult.NotABackup -> showMessage("${r.reason}, so nothing was imported.")
                is AliasRepository.ImportResult.Ok -> commit<AliasBook.MergeResult>({ list ->
                    val m = AliasBook.merge(list, r.aliases, newId)
                    m.list to m
                }) { m -> showMessage(Messages.imported(m.added, m.skipped)) }
            }
        }
    }

    // --- settings ---------------------------------------------------------- //

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { settings.setThemeMode(mode) } }
    fun setLightTheme(id: String) { viewModelScope.launch { settings.setLightTheme(id) } }
    fun setDarkTheme(id: String) { viewModelScope.launch { settings.setDarkTheme(id) } }
    fun setNextCount(n: Int) { viewModelScope.launch { settings.setNextCount(n) } }
    fun setLowStockAt(n: Int) { viewModelScope.launch { settings.setLowStockAt(n) } }

    // --- messages ---------------------------------------------------------- //

    fun showMessage(text: String, undo: Undo? = null) {
        _snack.value = Snack(++snackSeq, text, undo)
    }

    fun clearSnack(id: Long) {
        if (_snack.value?.id == id) _snack.value = null
    }

    // --- the single write path -------------------------------------------- //

    /**
     * Applies [change] to the current list and saves the result. [change] returns
     * null when it doesn't apply (the alias has gone, or nothing would change),
     * in which case nothing is written and [onSaved] is not called.
     */
    private fun <R> commit(change: (List<Alias>) -> Pair<List<Alias>, R>?, onSaved: (R) -> Unit) {
        viewModelScope.launch {
            lock.withLock {
                if (writesBlocked) {
                    showMessage("Changes are paused because your saved aliases couldn't be read.")
                    return@withLock
                }
                val (next, result) = change(_aliases.value) ?: return@withLock
                if (repo.save(next)) {
                    _aliases.value = next
                    onSaved(result)
                } else {
                    showMessage("Couldn't save, so nothing was changed. Please try again.")
                }
            }
        }
    }
}
