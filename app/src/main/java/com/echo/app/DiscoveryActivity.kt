package com.echo.app

import android.content.Context
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class DiscoveryActivity : AppCompatActivity() {
    private lateinit var box: LinearLayout

    private fun shown(): MutableList<Long> =
        getSharedPreferences("echo", Context.MODE_PRIVATE).getString("shown", "")!!.split(",").mapNotNull { it.toLongOrNull() }.toMutableList()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        screen("🔭 חדר התגליות") {
            box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            addView(box); addView(btn("🔄 גלה עוד") { discover() })
        }
    }

    override fun onResume() { super.onResume(); discover() }

    private fun discover() = bg {
        val now = System.currentTimeMillis(); val day = 86_400_000L
        val sample = Repository.dao(this).sample(now, 150)
        val seen = shown()
        fun fresh(l: List<Memory>) = l.filter { it.id !in seen }.ifEmpty { l }
        val cards = mutableListOf<Pair<String, List<Memory>>>()

        fresh(sample.filter { now - it.createdAt >= 20 * day }).randomOrNull()?.let { cards += "לפני זמן מה: ${(now - it.createdAt) / day} ימים" to listOf(it) }
        fresh(sample.sortedBy { it.lastOpened }).firstOrNull()?.let { cards += "לא נפתח זמן רב" to listOf(it) }
        val byTag = HashMap<String, MutableList<Memory>>()
        sample.forEach { m -> MemoryEngine.tagSet(m).forEach { byTag.getOrPut(it) { mutableListOf() }.add(m) } }
        byTag.filter { it.value.size >= 2 }.toList().randomOrNull()?.let { (t, l) -> cards += "תגית משותפת: #$t" to l.shuffled().take(3) }
        MemoryEngine.bestPair(fresh(sample).shuffled().take(60))?.let { cards += "פריטים דומים (התאמת מילים ${(it.third * 100).toInt()}%)" to listOf(it.first, it.second) }
        sample.filter { it.fileType == "audio" }.minByOrNull { it.createdAt }?.let { cards += "הקלטה ישנה" to listOf(it) }
        val topics = MemoryEngine.topTopics(sample, 5)

        cards.flatMap { it.second }.forEach { seen.add(it.id) }
        getSharedPreferences("echo", Context.MODE_PRIVATE).edit().putString("shown", seen.takeLast(12).joinToString(",")).apply()

        runOnUiThread {
            box.removeAllViews()
            if (cards.isEmpty()) box.addView(tv("אין עדיין מספיק פריטים. הוסף זיכרונות ותגיות.", 14f, DIM))
            cards.forEach { (t, l) ->
                box.addView(tv(t, 14f, DIM).apply { setPadding(0, dp(10), 0, 0) })
                l.forEach { m -> box.addView(memoryCard(m) { open(m.id) }) }
            }
            if (topics.isNotEmpty()) box.addView(card(tv("נושאים נפוצים (ספירת מילים)", 13f, DIM),
                tv(topics.joinToString("  ") { "${it.first} (${it.second})" }, 14f, CYAN)))
        }
    }
}
