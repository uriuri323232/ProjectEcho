package com.echo.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class TimelineActivity : AppCompatActivity() {
    private val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
    private lateinit var label: TextView
    private lateinit var list: LinearLayout
    private var q = ""
    private var type = ""
    private var gen = 0

    private fun shift(n: Int) { cal.add(Calendar.MONTH, n); render() }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("🕰 ציר הזמן") {
            val search = input("חיפוש בציר הזמן")
            search.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(e: Editable?) { q = e.toString().trim(); render() }
                override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
            })
            val sp = spinner(TYPES.map { it.second }); sp.onSel { type = TYPES[sp.selectedItemPosition].first; render() }
            label = tv("", 18f, CYAN, true).apply { gravity = android.view.Gravity.CENTER }
            list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            addView(search); addView(sp)
            addView(row(btn("‹ קודם") { shift(-1) }, btn("הבא ›") { shift(1) }))
            addView(btn("📅 קפוץ לתאריך") { pickDate { t -> cal.timeInMillis = t; cal.set(Calendar.DAY_OF_MONTH, 1); render() } })
            addView(label); addView(list)
        }
    }

    override fun onResume() { super.onResume(); render() }

    private fun render() {
        val my = ++gen
        label.text = SimpleDateFormat("MMMM yyyy", HE).format(cal.time)
        val from = cal.timeInMillis
        val to = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis - 1
        bg {
            val items = Repository.dao(this).search(q, "", type, from, to, 0, System.currentTimeMillis(), 200, 0)
            runOnUiThread {
                if (my != gen) return@runOnUiThread
                list.removeAllViews()
                if (items.isEmpty()) list.addView(tv("אין פריטים בחודש זה", 14f, DIM).apply { setPadding(0, dp(12), 0, 0) })
                var last = ""
                items.forEach { m ->
                    val d = SimpleDateFormat("EEEE d/M", HE).format(Date(m.createdAt))
                    if (d != last) { list.addView(tv("● $d", 14f, CYAN, true).apply { setPadding(0, dp(12), 0, 0) }); last = d }
                    list.addView(memoryCard(m) { open(m.id) }.apply { (layoutParams as LinearLayout.LayoutParams).marginStart = dp(16) })
                }
            }
        }
    }
}
