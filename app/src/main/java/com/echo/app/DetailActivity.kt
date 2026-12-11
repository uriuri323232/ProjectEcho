package com.echo.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Bundle
import android.webkit.MimeTypeMap
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider

class DetailActivity : AppCompatActivity() {
    private var id = 0L

    override fun onCreate(s: Bundle?) { super.onCreate(s); id = intent.getLongExtra("id", 0) }
    override fun onResume() { super.onResume(); load() }

    private fun load() = bg {
        val d = Repository.dao(this); val now = System.currentTimeMillis()
        val m = d.byId(id)
        if (m == null) { runOnUiThread { finish() }; return@bg }
        val locked = TimeCapsuleManager.isLocked(m, now)
        if (!locked) d.touch(id, now)
        val rel = if (locked) emptyList() else MemoryEngine.related(this, m, 5)
        runOnUiThread { render(m, locked, rel) }
    }

    private fun decode(path: String, max: Int): android.graphics.Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var s = 1; while (o.outWidth / s > max * 2) s *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
    }

    private fun render(m: Memory, locked: Boolean, rel: List<Pair<Memory, Double>>) {
        screen(if (locked) "🔒 קפסולה נעולה" else m.title) {
            if (locked) { addView(card(tv("נפתחת ב-${fmtDay(m.unlockAt)} (עוד ${TimeCapsuleManager.daysLeft(m)} ימים)", 16f, CYAN))); return@screen }
            addView(card(tv("${m.category} • נוצר ${fmt(m.createdAt)} • עודכן ${fmt(m.updatedAt)}", 12f, DIM),
                tv(if (m.tags.isBlank()) "" else "# " + m.tags, 13f, DIM)))
            if (m.body.isNotEmpty()) addView(card(tv(m.body, 15f)))
            if (m.filePath.isNotEmpty()) {
                val f = Repository.file(this@DetailActivity, m)
                if (m.fileType == "image" && f.exists()) addView(ImageView(context).apply {
                    setImageBitmap(decode(f.path, 600)); adjustViewBounds = true; setPadding(0, dp(8), 0, 0) })
                addView(card(tv("${typeIcon(m.fileType)} ${m.filePath.substringAfter('_')}", 14f)))
                addView(btn("פתח קובץ") { openFile(m) })
            }
            addView(row(btn(if (m.favorite) "★ הסר ממועדפים" else "☆ מועדף") {
                bg { Repository.dao(this@DetailActivity).update(m.copy(favorite = !m.favorite)); load() } },
                btn("✏ ערוך") { startActivity(Intent(this@DetailActivity, AddActivity::class.java).putExtra("id", m.id)) }))
            addView(btn("🗑 מחק") {
                AlertDialog.Builder(this@DetailActivity).setMessage("למחוק את הפריט?")
                    .setPositiveButton("מחק") { _, _ -> bg {
                        Repository.deleteFile(this@DetailActivity, m.filePath)
                        Repository.dao(this@DetailActivity).delete(m); runOnUiThread { finish() } } }
                    .setNegativeButton("בטל", null).show() })
            if (rel.isNotEmpty()) {
                addView(tv("קשורים (התאמת מילים ותגיות)", 14f, DIM).apply { setPadding(0, dp(14), 0, 0) })
                rel.forEach { (r, sc) -> addView(memoryCard(r) { open(r.id) }.also {
                    it.addView(tv("דמיון: ${(sc * 100).toInt()}%", 11f, DIM)) }) }
            }
        }
    }

    private fun openFile(m: Memory) {
        val f = Repository.file(this, m)
        if (!f.exists()) { toast("הקובץ לא נמצא"); return }
        val ext = f.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val uri = FileProvider.getUriForFile(this, "com.echo.app.files", f)
        try { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
        catch (e: ActivityNotFoundException) { toast("אין אפליקציה לפתיחת הקובץ") }
    }
}
