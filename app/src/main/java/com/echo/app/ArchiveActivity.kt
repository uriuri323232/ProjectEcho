package com.echo.app

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class ArchiveActivity : AppCompatActivity() {
    private val PAGE = 20
    private lateinit var search: AutoCompleteTextView
    private lateinit var catSp: Spinner
    private lateinit var typeSp: Spinner
    private lateinit var fav: CheckBox
    private lateinit var list: LinearLayout
    private lateinit var dateLbl: TextView
    private var cats = listOf("הכל")
    private var from = 0L
    private var to = Long.MAX_VALUE
    private var offset = 0
    private var gen = 0

    private fun hist(): List<String> =
        getSharedPreferences("echo", Context.MODE_PRIVATE).getString("hist", "")!!.split("\n").filter { it.isNotBlank() }

    private fun saveHist(q: String) {
        if (q.isBlank()) return
        val h = (listOf(q) + hist().filter { it != q }).take(10)
        getSharedPreferences("echo", Context.MODE_PRIVATE).edit().putString("hist", h.joinToString("\n")).apply()
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("🗂 ארכיון וחיפוש") {
            search = AutoCompleteTextView(context).apply {
                hint = "חיפוש: כותרת, תוכן, תגיות, שם קובץ"; setHintTextColor(DIM); setTextColor(android.graphics.Color.WHITE)
                background = box(0xFF081530.toInt()); setPadding(dp(10), dp(8), dp(10), dp(8)); threshold = 0
                imeOptions = EditorInfo.IME_ACTION_SEARCH; setSingleLine()
                addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(e: Editable?) { reload() }
                    override fun beforeTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                    override fun onTextChanged(a: CharSequence?, b: Int, c: Int, d: Int) {}
                })
                setOnEditorActionListener { _, _, _ -> saveHist(text.toString().trim()); true }
                setOnItemClickListener { _, _, _, _ -> saveHist(text.toString().trim()) }
            }
            catSp = spinner(cats); typeSp = spinner(TYPES.map { it.second })
            catSp.onSel { reload() }; typeSp.onSel { reload() }
            fav = CheckBox(context).apply { text = "⭐ מועדפים בלבד"; setTextColor(android.graphics.Color.WHITE); setOnCheckedChangeListener { _, _ -> reload() } }
            dateLbl = tv("תאריכים: הכל", 12f, DIM)
            list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            addView(search); addView(row(catSp, typeSp)); addView(fav); addView(dateLbl)
            addView(row(btn("מתאריך") { pickDate { from = it; upd() } }, btn("עד תאריך") { pickDate { to = it + 86_399_999L; upd() } },
                btn("נקה") { from = 0; to = Long.MAX_VALUE; upd() }))
            addView(list)
        }
    }

    private fun upd() {
        dateLbl.text = if (from == 0L && to == Long.MAX_VALUE) "תאריכים: הכל"
            else "תאריכים: ${if (from > 0) fmtDay(from) else "…"} – ${if (to != Long.MAX_VALUE) fmtDay(to) else "…"}"
        reload()
    }

    override fun onResume() {
        super.onResume()
        bg {
            val d = Repository.dao(this)
            val c = listOf("הכל") + d.categories().sorted()
            val sugg = (hist() + d.titles() + d.allTags().flatMap { it.split(",") }.map { it.trim() }.filter { it.isNotEmpty() }).distinct()
            runOnUiThread {
                val sel = catSp.selectedItem?.toString()
                cats = c
                catSp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, c)
                sel?.let { s -> c.indexOf(s).takeIf { it >= 0 }?.let { catSp.setSelection(it) } }
                search.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, sugg))
                reload()
            }
        }
    }

    private fun reload() { offset = 0; list.removeAllViews(); gen++; more() }

    private fun more() {
        val my = gen; val off = offset
        val q = search.text.toString().trim()
        val cat = if (catSp.selectedItemPosition <= 0) "" else cats.getOrElse(catSp.selectedItemPosition) { "" }
        val tp = TYPES[typeSp.selectedItemPosition].first
        val f = if (fav.isChecked) 1 else 0
        bg {
            val items = Repository.dao(this).search(q, cat, tp, from, to, f, System.currentTimeMillis(), PAGE, off)
            runOnUiThread {
                if (my != gen) return@runOnUiThread
                if (off == 0 && items.isEmpty()) list.addView(tv("לא נמצאו פריטים", 14f, DIM).apply { setPadding(0, dp(12), 0, 0) })
                if (list.childCount > 0 && list.getChildAt(list.childCount - 1).tag == "more") list.removeViewAt(list.childCount - 1)
                items.forEach { m -> list.addView(memoryCard(m) { saveHist(q); open(m.id) }) }
                offset = off + items.size
                if (items.size == PAGE) list.addView(btn("טען עוד") { more() }.apply { tag = "more" })
            }
        }
    }
}
