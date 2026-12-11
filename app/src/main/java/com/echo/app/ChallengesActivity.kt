package com.echo.app

import android.content.Context
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class ChallengesActivity : AppCompatActivity() {
    private lateinit var box: LinearLayout
    private val defs = listOf(
        "first" to "מצא את הזיכרון הראשון ששמרת",
        "tag3" to "מצא שלושה פריטים בעלי תגית משותפת",
        "edited" to "מצא את הפריט האחרון שערכת",
        "oldcat" to "מצא את הפריט הישן ביותר בקטגוריה",
        "ideas" to "מצא שני רעיונות דומים (קטגוריה ״רעיון״)")
    private val prefs get() = getSharedPreferences("echo", Context.MODE_PRIVATE)
    private fun done(): Set<String> = prefs.getStringSet("done", emptySet())!!

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("🏆 אתגרי זמן") { box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }; addView(box) }
        render()
    }

    private fun render() {
        box.removeAllViews()
        box.addView(card(tv("ניקוד: ${prefs.getInt("score", 0)} • הישגים: ${done().size}/${defs.size}", 16f, CYAN, true)))
        defs.forEach { (id, t) ->
            box.addView(card(tv((if (id in done()) "✅ " else "⬜ ") + t, 15f), btn("התחל") { start(id) }))
        }
    }

    private fun need(msg: String) = runOnUiThread { toast(msg) }

    private fun win(id: String) {
        if (id !in done()) prefs.edit().putStringSet("done", done() + id).putInt("score", prefs.getInt("score", 0) + 10).apply()
        toast("🎉 הצלחת! +10"); render()
    }

    private fun single(title: String, list: List<Memory>, ok: (Memory) -> Boolean, id: String) = runOnUiThread {
        AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(list.map { "${it.title} (${fmtDay(it.createdAt)})" }.toTypedArray(), -1) { d, i ->
                d.dismiss(); if (ok(list[i])) win(id) else toast("לא נכון, נסה שוב") }
            .setNegativeButton("בטל", null).show()
    }

    private fun multi(title: String, list: List<Memory>, n: Int, ok: (List<Memory>) -> Boolean, id: String) = runOnUiThread {
        val sel = BooleanArray(list.size)
        AlertDialog.Builder(this).setTitle(title)
            .setMultiChoiceItems(list.map { "${it.title} [${it.tags}]" }.toTypedArray(), sel) { _, i, c -> sel[i] = c }
            .setPositiveButton("בדוק") { _, _ ->
                val chosen = list.filterIndexed { i, _ -> sel[i] }
                if (chosen.size == n && ok(chosen)) win(id) else toast("לא נכון, נסה שוב") }
            .setNegativeButton("בטל", null).show()
    }

    private fun start(id: String) = bg {
        val d = Repository.dao(this); val now = System.currentTimeMillis()
        val sample = d.sample(now, 300)
        if (sample.size < 2) { need("הוסף עוד פריטים כדי לשחק"); return@bg }
        val oldest = d.oldest(now)!!; val edited = d.lastEdited(now)!!
        val pool = (sample.take(10) + oldest + edited).distinctBy { it.id }.shuffled()
        when (id) {
            "first" -> single("מי הזיכרון הראשון?", pool, { it.id == oldest.id }, id)
            "edited" -> single("איזה פריט נערך אחרון?", pool, { it.id == edited.id }, id)
            "tag3" -> {
                val by = HashMap<String, MutableList<Memory>>()
                sample.forEach { m -> MemoryEngine.tagSet(m).forEach { by.getOrPut(it) { mutableListOf() }.add(m) } }
                val g = by.filter { it.value.size >= 3 }.values.firstOrNull() ?: run { need("צריך 3 פריטים עם אותה תגית"); return@bg }
                val list = (g.take(4) + sample.take(5)).distinctBy { it.id }.shuffled()
                multi("בחר 3 פריטים עם תגית משותפת", list, 3, { c -> c.map { MemoryEngine.tagSet(it) }.reduce { a, b -> a intersect b }.isNotEmpty() }, id)
            }
            "oldcat" -> {
                val cat = d.categoriesWith(2).randomOrNull() ?: run { need("צריך קטגוריה עם 2 פריטים"); return@bg }
                val o = d.oldestInCat(cat, now)!!
                val list = (d.inCat(cat, now, 10) + o).distinctBy { it.id }.shuffled()
                single("הפריט הישן ביותר בקטגוריה ״$cat״", list, { it.id == o.id }, id)
            }
            "ideas" -> {
                val ideas = sample.filter { it.category == "רעיון" }.take(40)
                val p = MemoryEngine.bestPair(ideas) ?: run { need("צריך שני רעיונות עם מילים או תגיות משותפות"); return@bg }
                val list = (listOf(p.first, p.second) + ideas.take(8)).distinctBy { it.id }.shuffled()
                multi("בחר שני רעיונות דומים", list, 2, { c -> MemoryEngine.similarity(c[0], c[1]) >= 0.1 }, id)
            }
        }
    }
}
