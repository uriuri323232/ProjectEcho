package com.echo.app

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.BufferedOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

object BackupManager {
    private const val MAGIC = "PROJECT_ECHO_BACKUP_V1"

    fun export(c: Context, out: Uri): Int {
        val db = EchoDb.get(c)
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
        val count = db.dao().count()
        c.contentResolver.openOutputStream(out)!!.use { os ->
            ZipOutputStream(BufferedOutputStream(os)).use { z ->
                z.putNextEntry(ZipEntry("manifest.txt"))
                z.write("$MAGIC\ncount=$count\ntime=${System.currentTimeMillis()}\n".toByteArray()); z.closeEntry()
                z.putNextEntry(ZipEntry("db/echo.db"))
                c.getDatabasePath("echo.db").inputStream().use { it.copyTo(z) }; z.closeEntry()
                Repository.dir(c).listFiles()?.forEach { f ->
                    z.putNextEntry(ZipEntry("files/" + f.name)); f.inputStream().use { it.copyTo(z) }; z.closeEntry()
                }
            }
        }
        return count
    }

    /** בודק תקינות לפני כל שינוי; זורק IllegalStateException עם הודעה למשתמש. */
    fun restore(c: Context, src: Uri) {
        val tmp = File(c.cacheDir, "restore.zip")
        c.contentResolver.openInputStream(src)!!.use { i -> tmp.outputStream().use { i.copyTo(it) } }
        val tmpDb = File(c.cacheDir, "check.db")
        val zf = try { ZipFile(tmp) } catch (e: Exception) { tmp.delete(); error("הקובץ אינו ZIP תקין") }
        try {
            val man = zf.getEntry("manifest.txt") ?: error("חסר manifest")
            if (zf.getInputStream(man).bufferedReader().readLine()?.startsWith(MAGIC) != true) error("זה אינו גיבוי של PROJECT ECHO")
            val dbE = zf.getEntry("db/echo.db") ?: error("חסר מסד נתונים בגיבוי")
            zf.entries().asSequence().forEach {
                val n = it.name
                if (n.contains("..") || n.startsWith("/") || !(n == "manifest.txt" || n == "db/echo.db" || n.startsWith("files/")))
                    error("רשומה חשודה בגיבוי: $n")
            }
            zf.getInputStream(dbE).use { i -> tmpDb.outputStream().use { i.copyTo(it) } }
            val head = ByteArray(16); tmpDb.inputStream().use { it.read(head) }
            if (String(head, Charsets.ISO_8859_1) != "SQLite format 3\u0000") error("מסד הנתונים בגיבוי פגום")
            val sq = SQLiteDatabase.openDatabase(tmpDb.path, null, SQLiteDatabase.OPEN_READONLY)
            try {
                if (sq.version != 1) error("גרסת גיבוי לא נתמכת")
                sq.rawQuery("SELECT COUNT(*) FROM memory", null).use { it.moveToFirst() }
            } finally { sq.close() }

            EchoDb.close()
            val dbf = c.getDatabasePath("echo.db")
            listOf(dbf, File(dbf.path + "-wal"), File(dbf.path + "-shm")).forEach { it.delete() }
            tmpDb.copyTo(dbf, overwrite = true)
            val dir = Repository.dir(c); dir.deleteRecursively(); dir.mkdirs()
            zf.entries().asSequence().filter { it.name.startsWith("files/") && !it.isDirectory }.forEach { e ->
                zf.getInputStream(e).use { i -> File(dir, File(e.name).name).outputStream().use { i.copyTo(it) } }
            }
        } finally { zf.close(); tmp.delete(); tmpDb.delete() }
    }
}
