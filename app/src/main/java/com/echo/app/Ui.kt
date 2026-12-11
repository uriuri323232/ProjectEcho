package com.echo.app

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.text.SimpleDateFormat
import java.util.*

const val BG = 0xFF050B1A.toInt()
const val CARD = 0xFF0D1B3A.toInt()
const val CYAN = 0xFF4FE3FF.toInt()
const val DIM = 0xFF8FA6C8.toInt()
val HE = Locale("he")

val TYPES = listOf("" to "הכל", "text" to "טקסט", "image" to "תמונה", "audio" to "הקלטה", "pdf" to "PDF", "file" to "קובץ")
fun typeIcon(t: String) = when (t) { "image" -> "🖼"; "audio" -> "🎙"; "pdf" -> "📄"; "file" -> "📎"; else -> "📝" }

fun Context.dp(n: Int) = (n * resources.displayMetrics.density).toInt()
fun fmt(t: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", HE).format(Date(t))
fun fmtDay(t: Long): String = SimpleDateFormat("dd/MM/yyyy", HE).format(Date(t))
fun Context.toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

fun Context.tv(text: String, size: Float = 14f, color: Int = Color.WHITE, bold: Boolean = false) =
    TextView(this).apply {
        this.text = text; textSize = size; setTextColor(color)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

fun Context.box(color: Int = CARD, stroke: Int = 0x554FE3FF) = GradientDrawable().apply {
    setColor(color); cornerRadius = dp(14).toFloat(); setStroke(dp(1), stroke)
}

fun Context.btn(text: String, onClick: () -> Unit) = Button(this).apply {
    this.text = text; setTextColor(CYAN); textSize = 14f; isAllCaps = false
    background = box(0xFF0A2447.toInt(), CYAN)
    setOnClickListener { onClick() }
    layoutParams = LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(8) }
}

fun Context.row(vararg views: View) = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    views.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }) }
}

fun Context.card(vararg views: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL; background = box(); setPadding(dp(12), dp(10), dp(12), dp(10))
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    views.forEach { addView(it) }
}

fun Context.memoryCard(m: Memory, onClick: () -> Unit) = card(
    tv("${typeIcon(m.fileType)} ${m.category} • ${fmtDay(m.createdAt)}${if (m.favorite) " ⭐" else ""}", 12f, DIM),
    tv(m.title, 16f, CYAN, true),
    tv(m.body.take(80), 13f),
    tv(if (m.tags.isBlank()) "" else "# " + m.tags, 12f, DIM)
).apply { isClickable = true; setOnClickListener { onClick() } }

fun Context.input(hint: String, lines: Int = 1) = EditText(this).apply {
    this.hint = hint; setHintTextColor(DIM); setTextColor(Color.WHITE); textSize = 15f
    minLines = lines; gravity = Gravity.START or Gravity.TOP
    background = box(0xFF081530.toInt()); setPadding(dp(10), dp(8), dp(10), dp(8))
    layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
}

fun Context.spinner(items: List<String>) = Spinner(this).apply {
    adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, items)
}

fun Spinner.onSel(f: () -> Unit) {
    onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(p: AdapterView<*>?, v: View?, i: Int, l: Long) = f()
        override fun onNothingSelected(p: AdapterView<*>?) {}
    }
}

fun Activity.screen(title: String, build: LinearLayout.() -> Unit): LinearLayout {
    val col = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(14), dp(12), dp(20))
        addView(tv(title, 21f, CYAN, true).apply { gravity = Gravity.CENTER })
    }
    col.build()
    setContentView(ScrollView(this).apply { setBackgroundColor(BG); addView(col, ViewGroup.LayoutParams(-1, -2)) })
    return col
}

fun Activity.pickDate(cb: (Long) -> Unit) {
    val c = Calendar.getInstance()
    DatePickerDialog(this, { _, y, m, d ->
        val r = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
        cb(r.timeInMillis)
    }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
}

fun Context.open(id: Long) = startActivity(android.content.Intent(this, DetailActivity::class.java).putExtra("id", id))
