package com.retaino.app.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Copies images, audio and documents into the app's private storage so they stay available
 * after restarts (no fragile URI permissions needed). Original quality is preserved.
 */
class MediaStorage(private val context: Context) {

    private val dir: File
        get() = File(context.filesDir, "media").also { it.mkdirs() }

    fun fileOf(name: String): File = File(dir, name)

    fun delete(name: String) {
        fileOf(name).delete()
    }

    fun newRecordingFile(): File = File(dir, "rec_${UUID.randomUUID()}.m4a")

    fun shareUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    suspend fun import(uri: Uri, kind: AttachmentKind): Attachment? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri).orEmpty()
        val display = queryName(uri) ?: "file"
        val ext = display.substringAfterLast('.', "").lowercase().ifEmpty {
            MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
        }
        val name = "${UUID.randomUUID()}.$ext"
        try {
            val input = resolver.openInputStream(uri) ?: return@withContext null
            input.use { src -> fileOf(name).outputStream().use { dst -> src.copyTo(dst) } }
            Attachment(kind, name, display, mime)
        } catch (e: Exception) {
            fileOf(name).delete()
            null
        }
    }

    private fun queryName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) {
        null
    }
}
