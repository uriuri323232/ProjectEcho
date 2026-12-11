package com.echo.app

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class CapsuleActivity : AppCompatActivity() {
    private lateinit var box: LinearLayout

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("⏳ קפסולות זמן") {
            addView(btn("＋ קפסולה חדשה") { startActivity(Intent(this@CapsuleActivity, AddActivity::class.java).putExtra("capsule", true)) })
            box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            addView(box)
        }
    }

    override fun onResume() {
        super.onResume()
        bg {
            val caps = Repository.dao(this).capsules(); val now = System.currentTimeMillis()
            runOnUiThread {
                box.removeAllViews()
                if (caps.isEmpty()) box.addView(tv("אין קפסולות. לחץ על ״קפסולה חדשה״.", 14f, DIM).apply { setPadding(0, dp(12), 0, 0) })
                caps.forEach { m ->
                    val locked = TimeCapsuleManager.isLocked(m, now)
                    val c = card(
                        tv(if (locked) "🔒 נפתחת ב-${fmtDay(m.unlockAt)} (עוד ${TimeCapsuleManager.daysLeft(m, now)} ימים)" else "🔓 נפתחה ב-${fmtDay(m.unlockAt)}", 12f, DIM),
                        tv(if (locked) "קפסולה חתומה" else m.title, 16f, CYAN, true))
                    if (!locked) c.setOnClickListener { open(m.id) }
                    box.addView(c)
                }
            }
        }
    }
}
