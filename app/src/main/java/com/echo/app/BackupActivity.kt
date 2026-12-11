package com.echo.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class BackupActivity : AppCompatActivity() {
    private lateinit var status: TextView

    private val create = registerForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) bg {
            try { val n = BackupManager.export(this, uri); runOnUiThread { status.text = "✅ גובו $n פריטים" } }
            catch (e: Exception) { runOnUiThread { status.text = "❌ הגיבוי נכשל: ${e.message}" } }
        }
    }
    private val open = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) confirm(uri)
    }

    private fun confirm(uri: Uri) = AlertDialog.Builder(this)
        .setMessage("השחזור יחליף את כל הארכיון הנוכחי. להמשיך?")
        .setPositiveButton("שחזר") { _, _ -> bg {
            try {
                BackupManager.restore(this, uri)
                runOnUiThread { toast("השחזור הושלם"); startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)) }
            } catch (e: Exception) { runOnUiThread { status.text = "❌ השחזור נדחה: ${e.message}" } }
        } }
        .setNegativeButton("בטל", null).show()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("💾 גיבוי ושחזור") {
            status = tv("הגיבוי נשמר כקובץ ZIP במיקום שתבחר (מסד נתונים + קבצים מצורפים).", 13f, DIM)
            addView(card(status))
            addView(btn("📤 ייצא גיבוי") { create.launch("echo_backup_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())}.zip") })
            addView(btn("📥 שחזר מגיבוי") { open.launch(arrayOf("application/zip", "application/octet-stream")) })
        }
    }
}
