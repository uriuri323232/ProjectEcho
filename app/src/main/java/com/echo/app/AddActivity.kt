package com.echo.app

import android.Manifest
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class AddActivity : AppCompatActivity() {
    private var editId = 0L
    private var existing: Memory? = null
    private var filePath = ""
    private var fileType = "text"
    private var unlockAt = 0L
    private var rec: MediaRecorder? = null
    private var recName = ""
    private lateinit var title: EditText
    private lateinit var body: EditText
    private lateinit var cat: AutoCompleteTextView
    private lateinit var tags: EditText
    private lateinit var fav: CheckBox
    private lateinit var fileLabel: TextView
    private lateinit var capLabel: TextView
    private lateinit var recBtn: Button

    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) bg {
            try {
                val (name, type) = Repository.copyAttachment(this, uri)
                runOnUiThread { setFile(name, type) }
            } catch (e: Exception) { runOnUiThread { toast("שגיאה בהעתקת הקובץ") } }
        }
    }
    private val perm = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else toast("אין הרשאת הקלטה")
    }

    private fun setFile(name: String, type: String) {
        if (filePath.isNotEmpty() && filePath != existing?.filePath) Repository.deleteFile(this, filePath)
        filePath = name; fileType = type
        fileLabel.text = if (name.isEmpty()) "ללא קובץ" else "${typeIcon(type)} ${name.substringAfter('_')}"
    }

    private fun startRec() {
        try {
            recName = "${System.currentTimeMillis()}_recording.m4a"
            rec = MediaRecorder(this).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(File(Repository.dir(this@AddActivity), recName).path)
                prepare(); start()
            }
            recBtn.text = "⏹ עצור הקלטה"
        } catch (e: Exception) { rec = null; toast("לא ניתן להקליט") }
    }

    private fun stopRec() {
        try { rec?.stop() } catch (_: Exception) {}
        rec?.release(); rec = null
        recBtn.text = "🎙 הקלט"
        setFile(recName, "audio")
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        editId = intent.getLongExtra("id", 0)
        screen(if (editId == 0L) "זיכרון חדש" else "עריכה") {
            title = input("כותרת"); body = input("תוכן / תיאור", 5)
            cat = AutoCompleteTextView(context).apply {
                hint = "קטגוריה"; setHintTextColor(DIM); setTextColor(android.graphics.Color.WHITE); setText("זיכרון")
                background = box(0xFF081530.toInt()); setPadding(dp(10), dp(8), dp(10), dp(8))
                setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, listOf("זיכרון", "רעיון", "פתק", "עבודה", "אישי")))
                threshold = 0; setOnClickListener { showDropDown() }
            }
            tags = input("תגיות (מופרדות בפסיק)")
            fav = CheckBox(context).apply { text = "⭐ מועדף"; setTextColor(android.graphics.Color.WHITE) }
            fileLabel = tv("ללא קובץ", 13f, DIM)
            capLabel = tv("קפסולת זמן: ללא", 13f, DIM)
            addView(title); addView(body); addView(cat); addView(tags); addView(fav)
            addView(fileLabel)
            addView(row(btn("📎 צרף קובץ") { pick.launch(arrayOf("*/*")) },
                btn("🎙 הקלט") {}.also { recBtn = it; it.setOnClickListener {
                    if (rec != null) stopRec()
                    else if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) startRec()
                    else perm.launch(Manifest.permission.RECORD_AUDIO) } }))
            addView(capLabel)
            addView(row(btn("⏳ תאריך פתיחה") { pickCap() }, btn("נקה") { unlockAt = 0; capLabel.text = "קפסולת זמן: ללא" }))
            addView(btn("שמור") { save() })
        }
        if (editId != 0L) bg {
            val m = Repository.dao(this).byId(editId)
            runOnUiThread { m?.let { existing = it
                title.setText(it.title); body.setText(it.body); cat.setText(it.category); tags.setText(it.tags); fav.isChecked = it.favorite
                unlockAt = it.unlockAt; if (unlockAt > 0) capLabel.text = "קפסולת זמן: נפתחת ב-${fmtDay(unlockAt)}"
                filePath = it.filePath; fileType = it.fileType
                fileLabel.text = if (filePath.isEmpty()) "ללא קובץ" else "${typeIcon(fileType)} ${filePath.substringAfter('_')}" } }
        }
        if (intent.getBooleanExtra("capsule", false)) pickCap()
    }

    private fun pickCap() = pickDate { t ->
        if (t <= System.currentTimeMillis()) toast("בחר תאריך עתידי")
        else { unlockAt = t; capLabel.text = "קפסולת זמן: נפתחת ב-${fmtDay(t)}" }
    }

    private fun save() {
        if (title.text.isBlank()) { title.error = "נדרשת כותרת"; return }
        if (rec != null) stopRec()
        val now = System.currentTimeMillis()
        val old = existing
        val m = Memory(
            id = old?.id ?: 0, title = title.text.toString().trim(), body = body.text.toString().trim(),
            category = cat.text.toString().trim().ifEmpty { "זיכרון" }, tags = tags.text.toString().trim(),
            fileType = if (filePath.isEmpty()) "text" else fileType, filePath = filePath,
            createdAt = old?.createdAt ?: now, updatedAt = now, favorite = fav.isChecked,
            unlockAt = unlockAt, lastOpened = old?.lastOpened ?: 0)
        bg {
            val d = Repository.dao(this)
            if (old == null) d.insert(m) else { d.update(m); if (old.filePath != filePath) Repository.deleteFile(this, old.filePath) }
            runOnUiThread { finish() }
        }
    }

    override fun onDestroy() { rec?.release(); rec = null; super.onDestroy() }
}
