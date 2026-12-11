package com.echo.app

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextClock
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var dyn: LinearLayout

    private fun go(c: Class<*>) = startActivity(Intent(this, c))

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("◈ PROJECT ECHO ◈") {
            val clock = TextClock(context).apply {
                format24Hour = "HH:mm"; format12Hour = "HH:mm"; textSize = 42f; setTextColor(CYAN); gravity = Gravity.CENTER
            }
            val date = TextClock(context).apply {
                format24Hour = "EEEE, d MMMM yyyy"; format12Hour = "EEEE, d MMMM yyyy"; textSize = 14f; setTextColor(DIM); gravity = Gravity.CENTER
            }
            addView(clock); addView(date)
            ObjectAnimator.ofFloat(clock, "alpha", 1f, 0.6f).apply {
                duration = 2000; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE; start()
            }
            dyn = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            addView(dyn)
            addView(btn("＋ זיכרון חדש") { go(AddActivity::class.java) })
            addView(row(btn("🕰 ציר זמן") { go(TimelineActivity::class.java) }, btn("🗂 ארכיון וחיפוש") { go(ArchiveActivity::class.java) }))
            addView(row(btn("🔭 חדר התגליות") { go(DiscoveryActivity::class.java) }, btn("⏳ קפסולת זמן") { go(CapsuleActivity::class.java) }))
            addView(row(btn("🏆 אתגרים") { go(ChallengesActivity::class.java) }, btn("💾 גיבוי") { go(BackupActivity::class.java) }))
        }
    }

    override fun onResume() {
        super.onResume()
        bg {
            val d = Repository.dao(this); val now = System.currentTimeMillis()
            val n = d.count(); val r = d.sample(now, 1).firstOrNull()
            val recent = d.search("", "", "", 0, Long.MAX_VALUE, 0, now, 3, 0)
            val unlocked = TimeCapsuleManager.newlyUnlocked(this)
            runOnUiThread {
                dyn.removeAllViews()
                if (unlocked > 0) dyn.addView(card(tv("🔓 $unlocked קפסולות זמן נפתחו ומחכות לך!", 15f, CYAN, true))
                    .apply { setOnClickListener { go(CapsuleActivity::class.java) } })
                dyn.addView(card(tv("ציר הזמן שלך • $n פריטים שמורים", 14f, DIM),
                    *recent.map { tv("● ${fmtDay(it.createdAt)}  ${it.title}", 14f) }.toTypedArray()))
                dyn.addView(card(tv("הד מהעבר", 13f, DIM),
                    tv(r?.title ?: "עדיין אין זיכרונות", 16f, CYAN, true),
                    tv(r?.let { "${fmt(it.createdAt)}\n${it.body.take(120)}" } ?: "הוסף את הזיכרון הראשון שלך.", 14f))
                    .apply { r?.let { m -> setOnClickListener { open(m.id) } } })
            }
        }
    }
}
