package com.abdul3ziz.halaati.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.abdul3ziz.halaati.R
import com.abdul3ziz.halaati.data.ShareTarget
import com.abdul3ziz.halaati.data.WhatsAppApp
import java.io.File

/**
 * Ordered sharing through the official Android Sharesheet, optionally targeted straight at
 * WhatsApp / WhatsApp Business when installed. Order inside EXTRA_STREAM is preserved.
 */
class ShareHelper(private val context: Context) {

    companion object {
        const val PAGE_URL = "https://halaati.pages.dev/"
        const val SUPPORT_URL = "https://linktr.ee/abdul3ziz95"
    }

    fun availableTargets(): List<ShareTarget> = buildList {
        if (canReceive(WhatsAppApp.PERSONAL.pkg)) add(ShareTarget.WHATSAPP)
        if (canReceive(WhatsAppApp.BUSINESS.pkg)) add(ShareTarget.BUSINESS)
    }

    private fun canReceive(pkg: String): Boolean =
        Intent(Intent.ACTION_SEND).setType("video/mp4").setPackage(pkg)
            .resolveActivity(context.packageManager) != null

    fun shareFiles(files: List<File>, target: ShareTarget): Boolean {
        if (files.isEmpty()) return false
        val uris = files.map { FileProvider.getUriForFile(context, "${context.packageName}.files", it) }
        return shareUris(uris, "video/mp4", target)
    }

    fun shareUris(uris: List<Uri>, mime: String, target: ShareTarget): Boolean {
        if (uris.isEmpty()) return false
        val send = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
            type = mime
            if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris[0])
            else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // ClipData carries the read grant for EVERY uri; local non-null variable
        // because Intent.clipData getter is nullable (ClipData?).
        val data = ClipData.newRawUri("media", uris[0])
        uris.drop(1).forEach { data.addItem(ClipData.Item(it)) }
        send.clipData = data
        val intent = when (target) {
            ShareTarget.SHEET -> Intent.createChooser(send, null)
            ShareTarget.WHATSAPP -> direct(send, WhatsAppApp.PERSONAL.pkg)
            ShareTarget.BUSINESS -> direct(send, WhatsAppApp.BUSINESS.pkg)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launch(intent)
    }

    /** Shares the app download page as plain text. */
    fun shareAppPage(): Boolean {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_app_text))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launch(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openUrl(url: String): Boolean =
        launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    private fun direct(send: Intent, pkg: String): Intent {
        val targeted = Intent(send).setPackage(pkg)
        return if (targeted.resolveActivity(context.packageManager) != null) targeted
        else Intent.createChooser(send, null)
    }

    fun open(uri: Uri, mime: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launch(intent)
    }

    fun openFolder(intent: Intent): Boolean = launch(intent)

    fun launchApp(pkg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launch(intent)
    }

    private fun launch(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}
