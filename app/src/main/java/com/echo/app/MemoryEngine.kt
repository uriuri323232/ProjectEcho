package com.echo.app

import android.content.Context

/**
 * מנוע מקומי: התאמת מילים ותגיות (דמיון Jaccard). זו אינה הבנה סמנטית.
 */
object MemoryEngine {
    private val stop = setOf("את", "של", "על", "עם", "זה", "זאת", "הוא", "היא", "אני", "לא", "כל", "גם", "או", "אבל", "אם", "מה",
        "כי", "הם", "היה", "היו", "יש", "אין", "the", "and", "for", "that", "this", "with", "was", "are", "you")

    fun tagSet(m: Memory): Set<String> =
        m.tags.split(",", "،").map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()

    fun tokens(m: Memory): Set<String> =
        (m.title + " " + m.body).lowercase().split(Regex("[^\\p{L}\\p{Nd}]+"))
            .filter { it.length >= 3 && it !in stop }.toSet() + tagSet(m)

    fun similarity(a: Memory, b: Memory): Double {
        val ta = tokens(a); val tb = tokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        val j = ta.intersect(tb).size.toDouble() / ta.union(tb).size
        val tagBonus = if (tagSet(a).intersect(tagSet(b)).isNotEmpty()) 0.2 else 0.0
        return j + tagBonus
    }

    fun related(c: Context, m: Memory, limit: Int = 5): List<Pair<Memory, Double>> =
        Repository.dao(c).sample(System.currentTimeMillis(), 300).filter { it.id != m.id }
            .map { it to similarity(m, it) }.filter { it.second >= 0.08 }
            .sortedByDescending { it.second }.take(limit)

    fun topTopics(items: List<Memory>, n: Int = 5): List<Pair<String, Int>> {
        val df = HashMap<String, Int>()
        items.forEach { m -> tokens(m).forEach { df[it] = (df[it] ?: 0) + 1 } }
        return df.filter { it.value >= 2 }.toList().sortedByDescending { it.second }.take(n)
    }

    fun bestPair(items: List<Memory>, min: Double = 0.1): Triple<Memory, Memory, Double>? {
        var best: Triple<Memory, Memory, Double>? = null
        for (i in items.indices) for (j in i + 1 until items.size) {
            val s = similarity(items[i], items[j])
            if (s >= min && (best == null || s > best.third)) best = Triple(items[i], items[j], s)
        }
        return best
    }
}
