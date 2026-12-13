package com.abdul3ziz.halaati.media

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.abdul3ziz.halaati.data.SavedItem
import com.abdul3ziz.halaati.data.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

/**
 * Publishing and managing Halaati output files.
 *
 * Default destination: gallery albums Movies/Halaati and Pictures/Halaati via MediaStore
 * (no permission on Android 10+; WRITE_EXTERNAL_STORAGE on 8/9). Optionally a user-chosen
 * SAF tree. Status saves are byte-for-byte copies - never re-encoded.
 */
class MediaRepository(private val context: Context, private val settings: SettingsRepository) {

    sealed interface DeleteOutcome {
        data object Ok : DeleteOutcome
        data class Consent(val sender: IntentSender) : DeleteOutcome
        data object Failed : DeleteOutcome
    }

    /** Publishes an exported clip. Throws on failure (e.g. storage permission missing on API 28-). */
    suspend fun saveVideo(file: File, displayName: String): Uri = withContext(Dispatchers.IO) {
        val tree = settings.current().saveTree
        if (tree != null) saveToTree(Uri.parse(tree), displayName, "video/mp4") { FileInputStream(file) }
        else saveToGallery(displayName, "video/mp4") { FileInputStream(file) }
    }

    /** Copies a watched status (image or video) into the Halaati album without re-encoding. */
    suspend fun saveFrom(source: Uri, displayName: String, mime: String): Uri = withContext(Dispatchers.IO) {
        val tree = settings.current().saveTree
        val open: () -> InputStream = {
            context.contentResolver.openInputStream(source) ?: error("cannot open source")
        }
        if (tree != null) saveToTree(Uri.parse(tree), displayName, mime, open)
        else saveToGallery(displayName, mime, open)
    }

    suspend fun listSaved(): List<SavedItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<SavedItem>()
        val resolver = context.contentResolver
        val collections = listOf(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        )
        for (collection in collections) {
            runCatching {
                if (Build.VERSION.SDK_INT >= 29) {
                    val dirs = if (collection == MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                        arrayOf("Movies/Halaati%") else arrayOf("Pictures/Halaati%")
                    resolver.query(
                        collection,
                        arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                            MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_ADDED),
                        "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", dirs, null,
                    )
                } else {
                    resolver.query(
                        collection,
                        arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME,
                            MediaStore.MediaColumns.MIME_TYPE, MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.DATE_ADDED),
                        "${MediaStore.MediaColumns.DATA} LIKE ?", arrayOf("%/Halaati/%"), null,
                    )
                }?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val mimeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                    val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
                    while (c.moveToNext()) {
                        items += SavedItem(
                            uri = ContentUris.withAppendedId(collection, c.getLong(idCol)),
                            name = c.getString(nameCol).orEmpty(),
                            mime = c.getString(mimeCol).orEmpty().ifBlank { "application/octet-stream" },
                            sizeBytes = c.getLong(sizeCol),
                            dateMs = c.getLong(dateCol) * 1000,
                        )
                    }
                }
            }
        }
        settings.current().saveTree?.let { tree ->
            runCatching {
                DocumentFile.fromTreeUri(context, Uri.parse(tree))?.listFiles()?.forEach { doc ->
                    if (doc.isFile) {
                        val mime = doc.type.orEmpty().ifBlank { mimeFromName(doc.name.orEmpty()) }
                        if (mime.startsWith("image/") || mime.startsWith("video/")) {
                            items += SavedItem(doc.uri, doc.name.orEmpty(), mime, doc.length(), doc.lastModified())
                        }
                    }
                }
            }
        }
        items.sortedByDescending { it.dateMs }
    }

    suspend fun savedNames(): Set<String> = listSaved().map { it.name }.toSet()

    suspend fun findSavedByName(name: String): SavedItem? = listSaved().firstOrNull { it.name == name }

    suspend fun delete(uri: Uri): DeleteOutcome = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        if (uri.authority == MediaStore.AUTHORITY) {
            try {
                if (resolver.delete(uri, null, null) > 0) DeleteOutcome.Ok else DeleteOutcome.Failed
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) {
                    DeleteOutcome.Consent(e.userAction.actionIntent.intentSender)
                } else DeleteOutcome.Failed
            }
        } else if (DocumentsContract.isDocumentUri(context, uri)) {
            runCatching { DocumentsContract.deleteDocument(resolver, uri) }
                .map { if (it) DeleteOutcome.Ok else DeleteOutcome.Failed }
                .getOrDefault(DeleteOutcome.Failed)
        } else DeleteOutcome.Failed
    }

    /** Opens the system file manager at the Halaati album (best effort; caller handles failure). */
    fun openFolderIntent(): Intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(
            DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Movies/Halaati"),
            "vnd.android.document/directory",
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun saveToGallery(name: String, mime: String, open: () -> InputStream): Uri {
        val isVideo = mime.startsWith("video/")
        val dir = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
        val collection = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$dir/Halaati")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = resolver.insert(collection, values) ?: error("MediaStore insert failed")
            try {
                resolver.openOutputStream(uri)?.use { out -> open().use { it.copyTo(out) } } ?: error("no output stream")
            } catch (e: Exception) {
                resolver.delete(uri, null, null) // never leave a half-written gallery file
                throw e
            }
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            return uri
        }
        // Android 8/9: direct write + MediaStore registration (needs WRITE_EXTERNAL_STORAGE).
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            != PackageManager.PERMISSION_GRANTED
        ) throw SecurityException("WRITE_EXTERNAL_STORAGE not granted")
        @Suppress("DEPRECATION")
        var dest = File(Environment.getExternalStoragePublicDirectory(dir), "Halaati/$name")
        if (dest.exists()) {
            dest = File(dest.parentFile, dest.nameWithoutExtension + "_" + System.currentTimeMillis() + "." + dest.extension)
        }
        dest.parentFile?.mkdirs()
        dest.outputStream().use { out -> open().use { it.copyTo(out) } }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DATA, dest.absolutePath)
            put(MediaStore.MediaColumns.DISPLAY_NAME, dest.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
        }
        return resolver.insert(collection, values)
            ?: FileProvider.getUriForFile(context, "${context.packageName}.files", dest)
    }

    private fun saveToTree(tree: Uri, name: String, mime: String, open: () -> InputStream): Uri {
        val parent = DocumentFile.fromTreeUri(context, tree) ?: error("tree unavailable")
        val doc = parent.createFile(mime, name) ?: error("createFile failed")
        context.contentResolver.openOutputStream(doc.uri)?.use { out -> open().use { it.copyTo(out) } }
            ?: error("no output stream")
        return doc.uri
    }

    private fun mimeFromName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "mp4", "m4v" -> "video/mp4"
        "3gp" -> "video/3gpp"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        else -> "application/octet-stream"
    }
}
