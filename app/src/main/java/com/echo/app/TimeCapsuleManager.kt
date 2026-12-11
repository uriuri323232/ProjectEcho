package com.echo.app

import android.content.Context

/** הבדיקה מתבצעת מול השעון בכל הפעלה/כניסה למסך; אין תלות בהתראות. */
object TimeCapsuleManager {
    fun isLocked(m: Memory, now: Long = System.currentTimeMillis()) = m.unlockAt > now
    fun newlyUnlocked(c: Context): Int = Repository.dao(c).unopenedUnlocked(System.currentTimeMillis())
    fun daysLeft(m: Memory, now: Long = System.currentTimeMillis()): Long = ((m.unlockAt - now) / 86_400_000L) + 1
}
