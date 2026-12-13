package com.abdul3ziz.halaati.media

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.abdul3ziz.halaati.data.SettingsRepository
import com.abdul3ziz.halaati.data.StatusItem
import com.abdul3ziz.halaati.data.WhatsAppApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the hidden `.Statuses` folders that WhatsApp fills with statuses you have watched.
 *
 * Access is granted once per app through the system folder picker (SAF) and persisted.
 * The whole WhatsApp folder is requested (not just one `.Statuses`) so second accounts
 * under `accounts/<n>/Media/.Statuses` are covered too. No system permission is needed,
 * on any Android version. Nothing is uploaded anywhere.
 */
class StatusRepository(private val context: Context, private val settings: SettingsRepository) {

    companion object {
        private const val EXTERNAL_STORAGE = "com.android.externalstorage.documents"
    }

    /** Where the system folder picker should open for each WhatsApp flavour. */
    fun pickerStart(app: WhatsAppApp): Uri = DocumentsContract.buildDocumentUri(
        EXTERNAL_STORAGE,
        when {
            Build.VERSION.SDK_INT < 30 && app == WhatsAppApp.PERSONAL -> "primary:WhatsApp"
            Build.VERSION.SDK_INT < 30 -> "primary:WhatsApp Business"
            else -> "primary:Android/media/${app.pkg}"
        },
    )

    suspend fun onTreePicked(app: WhatsAppApp, uri: Uri) = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        settings.setStatusTree(app, uri.toString())
    }

    suspend fun removeTree(app: WhatsAppApp) = withContext(Dispatchers.IO) {
        validTree(app)?.let {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        settings.setStatusTree(app, null)
    }

    /** Returns the persisted grant only if the system still honors it; clears it otherwise. */
    suspend fun validTree(app: WhatsAppApp): Uri? = withContext(Dispatchers.IO) {
        val stored = settings.current().let {
            if (app == WhatsAppApp.PERSONAL) it.statusTreeWa else it.statusTreeWab
        } ?: return@withContext null
        val uri = Uri.parse(stored)
        val ok = context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }
        if (!ok) settings.setStatusTree(app, null)
        if (ok) uri else null
    }

    suspend fun configuredApps(): List<WhatsAppApp> =
        WhatsAppApp.entries.filter { validTree(it) != null }

    /** All watched photo/video statuses from every granted folder, newest first. */
    suspend fun list(): List<StatusItem> = withContext(Dispatchers.IO) {
        WhatsAppApp.entries.flatMap { app ->
            validTree(app)?.let { scan(it, app) }.orEmpty()
        }.sortedByDescending { it.modified }
    }

    private class Doc(val id: String, val name: String, val mime: String, val modified: Long)

    private fun scan(tree: Uri, app: WhatsAppApp): List<StatusItem> {
        val resolver = context.contentResolver
        val dirs = statusesDirs(resolver, tree)
        return dirs.flatMap { filesUnder(resolver, tree, it) }.mapNotNull { doc ->
            val mime = mediaMime(doc.mime, doc.name) ?: return@mapNotNull null
            StatusItem(
                uri = DocumentsContract.buildDocumentUriUsingTree(tree, doc.id),
                name = doc.name,
                mime = mime,
                modified = doc.modified,
                app = app,
            )
        }
    }

    /** Walks only plausible paths so huge chat-media folders are never traversed. */
    private fun statusesDirs(resolver: ContentResolver, tree: Uri): List<String> {
        val root = DocumentsContract.getTreeDocumentId(tree)
        if (root.endsWith("/.Statuses")) return listOf(root)
        val allowed = setOf("Android", "media", "com.whatsapp", "com.whatsapp.w4b", "WhatsApp", "WhatsApp Business", "accounts", "Media")
        val found = mutableListOf<String>()
        var level = listOf(root)
        repeat(6) {
            if (level.isEmpty()) return found
            val dirs = level.flatMap { children(resolver, tree, it) }.filter { it.mime == Document.MIME_TYPE_DIR }
            found += dirs.filter { it.name == ".Statuses" }.map { it.id }
            level = dirs.filter { it.name in allowed || it.name.all { c -> c.isDigit() } }.map { it.id }
        }
        return found
    }

    private fun filesUnder(resolver: ContentResolver, tree: Uri, dir: String, depth: Int = 0): List<Doc> =
        children(resolver, tree, dir).flatMap { doc ->
            when {
                doc.mime != Document.MIME_TYPE_DIR -> listOf(doc)
                depth < 2 -> filesUnder(resolver, tree, doc.id, depth + 1)
                else -> emptyList()
            }
        }

    private fun children(resolver: ContentResolver, tree: Uri, parentId: String): List<Doc> = runCatching {
        resolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId),
            arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_LAST_MODIFIED),
            null, null, null,
        )?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(Doc(c.getString(0), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getLong(3)))
                }
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    /** Photos and videos only; voice statuses are out of scope. */
    private fun mediaMime(systemMime: String, name: String): String? {
        if (systemMime.startsWith("image/") || systemMime.startsWith("video/")) return systemMime
        if (name == ".nomedia") return null
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4", "m4v" -> "video/mp4"
            "3gp" -> "video/3gpp"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            else -> null
        }
    }
}
