package com.echo.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object Repository {
    fun dir(c: Context) = File(c.filesDir, "attachments").also { it.mkdirs() }
    fun file(c: Context, m: Memory) = File(dir(c), m.filePath)
    fun dao(c: Context) = EchoDb.get(c).dao()

    /** מעתיק קובץ שנבחר לאחסון המקומי בזרימה (בלי לטעון לזיכרון). מחזיר שם קובץ וסוג. */
    fun copyAttachment(c: Context, uri: Uri): Pair<String, String> {
        val cr = c.contentResolver
        val mime = cr.getType(uri) ?: ""
        var name = "file"
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0) ?: name
        }
        name = name.replace(Regex("[^\\p{L}\\p{Nd}._-]"), "_")
        val out = "${System.currentTimeMillis()}_$name"
        cr.openInputStream(uri)!!.use { i -> File(dir(c), out).outputStream().use { i.copyTo(it, 16 * 1024) } }
        val type = when {
            mime.startsWith("image/") -> "image"
            mime.startsWith("audio/") -> "audio"
            mime == "application/pdf" || name.endsWith(".pdf", true) -> "pdf"
            else -> "file"
        }
        return out to type
    }

    fun deleteFile(c: Context, name: String) { if (name.isNotEmpty()) File(dir(c), name).delete() }
}
