package qdvc.aliasqueue.android.app.data

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import qdvc.aliasqueue.android.app.model.Alias
import java.io.File
import java.io.FileNotFoundException
import java.io.FileOutputStream

/**
 * Stores the alias list in the app's private files folder, as one JSON file.
 *
 * Writes go through [AtomicFile], so a crash or a full disk mid-write leaves the
 * previous version intact rather than a half-written file. Everything runs on
 * [Dispatchers.IO].
 *
 * The private folder is included in Android's own app backup (if the user has
 * it turned on), and [exportTo]/[importFrom] give the user a file of their own.
 */
class AliasRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dir: File = appContext.filesDir
    private val file = AtomicFile(File(dir, FILE_NAME))

    sealed interface LoadResult {
        data class Ok(val aliases: List<Alias>) : LoadResult

        /**
         * The file exists but could not be read. [keptAs] names the copy the damaged
         * file was preserved under, or is null if even that failed — in which case
         * the caller must not write, or the only copy would be lost.
         */
        data class Unreadable(val keptAs: String?) : LoadResult
    }

    suspend fun load(): LoadResult = withContext(Dispatchers.IO) {
        val bytes = try {
            file.readFully()
        } catch (_: FileNotFoundException) {
            return@withContext LoadResult.Ok(emptyList()) // first launch
        } catch (_: Exception) {
            return@withContext LoadResult.Unreadable(preserveDamagedFile())
        }
        try {
            LoadResult.Ok(AliasJson.decode(bytes.toString(Charsets.UTF_8)))
        } catch (_: Exception) {
            LoadResult.Unreadable(preserveDamagedFile())
        }
    }

    /** Replaces the stored list. Returns false (and changes nothing) on failure. */
    suspend fun save(list: List<Alias>): Boolean = withContext(Dispatchers.IO) {
        var out: FileOutputStream? = null
        try {
            out = file.startWrite()
            out.write(AliasJson.encode(list).toByteArray(Charsets.UTF_8))
            file.finishWrite(out)
            true
        } catch (_: Exception) {
            out?.let { file.failWrite(it) }
            false
        }
    }

    /** Writes a backup to a document the user picked. */
    suspend fun exportTo(uri: Uri, list: List<Alias>): Boolean = withContext(Dispatchers.IO) {
        try {
            // "wt" (write + truncate), not "w": some document providers don't
            // truncate on "w", which would leave the tail of a longer old file.
            val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: return@withContext false
            stream.use { it.write(AliasJson.encode(list).toByteArray(Charsets.UTF_8)) }
            true
        } catch (_: Exception) {
            false
        }
    }

    sealed interface ImportResult {
        data class Ok(val aliases: List<Alias>) : ImportResult
        data class NotABackup(val reason: String) : ImportResult
        data object Failed : ImportResult
    }

    suspend fun importFrom(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val text = try {
            appContext.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return@withContext ImportResult.Failed
        } catch (_: Exception) {
            return@withContext ImportResult.Failed
        }
        try {
            ImportResult.Ok(AliasJson.decode(text))
        } catch (e: AliasJson.NotOurFormat) {
            ImportResult.NotABackup(e.message ?: "Not a backup file")
        } catch (_: Exception) {
            ImportResult.NotABackup("Not a backup file")
        }
    }

    private fun preserveDamagedFile(): String? = try {
        val name = "aliases-unreadable-${System.currentTimeMillis()}.json"
        file.baseFile.copyTo(File(dir, name), overwrite = false)
        name
    } catch (_: Exception) {
        null
    }

    companion object {
        const val FILE_NAME = "aliases.json"
    }
}
