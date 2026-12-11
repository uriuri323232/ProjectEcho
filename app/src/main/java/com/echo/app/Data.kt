package com.echo.app

import android.content.Context
import androidx.room.*
import java.util.concurrent.Executors

@Entity(tableName = "memory", indices = [Index("createdAt"), Index("category")])
data class Memory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String,
    val tags: String,          // מופרדות בפסיק
    val fileType: String,      // text / image / audio / pdf / file
    val filePath: String,      // שם קובץ בתיקיית attachments, או ריק
    val createdAt: Long,
    val updatedAt: Long,
    val favorite: Boolean = false,
    val unlockAt: Long = 0,    // 0 = רגיל; אחרת קפסולת זמן
    val lastOpened: Long = 0
)

@Dao
interface MemoryDao {
    @Insert fun insert(m: Memory): Long
    @Update fun update(m: Memory)
    @Delete fun delete(m: Memory)
    @Query("SELECT * FROM memory WHERE id = :id") fun byId(id: Long): Memory?
    @Query("SELECT COUNT(*) FROM memory") fun count(): Int

    @Query("""SELECT * FROM memory WHERE
        (:q = '' OR title LIKE '%' || :q || '%' OR body LIKE '%' || :q || '%' OR tags LIKE '%' || :q || '%' OR filePath LIKE '%' || :q || '%')
        AND (:cat = '' OR category = :cat) AND (:tp = '' OR fileType = :tp)
        AND createdAt BETWEEN :fromTs AND :toTs AND (:favOnly = 0 OR favorite = 1)
        AND (unlockAt = 0 OR unlockAt <= :now)
        ORDER BY createdAt DESC LIMIT :lim OFFSET :off""")
    fun search(q: String, cat: String, tp: String, fromTs: Long, toTs: Long, favOnly: Int, now: Long, lim: Int, off: Int): List<Memory>

    @Query("SELECT * FROM memory WHERE unlockAt > 0 ORDER BY unlockAt") fun capsules(): List<Memory>
    @Query("SELECT * FROM memory WHERE unlockAt = 0 OR unlockAt <= :now ORDER BY RANDOM() LIMIT :n") fun sample(now: Long, n: Int): List<Memory>
    @Query("SELECT * FROM memory WHERE unlockAt = 0 OR unlockAt <= :now ORDER BY createdAt ASC LIMIT 1") fun oldest(now: Long): Memory?
    @Query("SELECT * FROM memory WHERE unlockAt = 0 OR unlockAt <= :now ORDER BY updatedAt DESC LIMIT 1") fun lastEdited(now: Long): Memory?
    @Query("SELECT * FROM memory WHERE category = :cat AND (unlockAt = 0 OR unlockAt <= :now) ORDER BY createdAt ASC LIMIT 1") fun oldestInCat(cat: String, now: Long): Memory?
    @Query("SELECT * FROM memory WHERE category = :cat AND (unlockAt = 0 OR unlockAt <= :now) ORDER BY RANDOM() LIMIT :n") fun inCat(cat: String, now: Long, n: Int): List<Memory>
    @Query("SELECT category FROM memory GROUP BY category HAVING COUNT(*) >= :min") fun categoriesWith(min: Int): List<String>
    @Query("SELECT DISTINCT category FROM memory") fun categories(): List<String>
    @Query("SELECT tags FROM memory WHERE tags != '' LIMIT 500") fun allTags(): List<String>
    @Query("SELECT title FROM memory ORDER BY createdAt DESC LIMIT 200") fun titles(): List<String>
    @Query("UPDATE memory SET lastOpened = :t WHERE id = :id") fun touch(id: Long, t: Long)
    @Query("SELECT COUNT(*) FROM memory WHERE unlockAt > 0 AND unlockAt <= :now AND lastOpened = 0") fun unopenedUnlocked(now: Long): Int
}

@Database(entities = [Memory::class], version = 1, exportSchema = false)
abstract class EchoDb : RoomDatabase() {
    abstract fun dao(): MemoryDao
    companion object {
        @Volatile private var inst: EchoDb? = null
        fun get(c: Context): EchoDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, EchoDb::class.java, "echo.db").build().also { inst = it }
        }
        @Synchronized fun close() { inst?.close(); inst = null }
    }
}

private val io = Executors.newFixedThreadPool(2)
fun bg(f: () -> Unit) = io.execute {
    try { f() } catch (e: Exception) { android.util.Log.e("ECHO", "bg failed", e) }
}
