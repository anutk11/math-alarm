package com.sysadmindoc.alarmclock.service

import android.content.Context
import android.net.Uri
import com.sysadmindoc.alarmclock.R

/**
 * הזמן הבא מאפליקציית "לוח עיתים לבינה" (אותו זמן שבהתראה הקבועה שלה), להקראה אחרי השעה.
 * הכול במכשיר, בלי אינטרנט. אם הלוח לא מותקן או שאין בו לוח שמור, מחזיר null ושום דבר לא נאמר.
 */
object LuachZmanim {
    private val NEXT_URI: Uri = Uri.parse("content://il.luach.mobile.zmanim/next")

    fun spokenNext(context: Context): String? = runCatching {
        context.contentResolver.query(NEXT_URI, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val label = c.getString(c.getColumnIndexOrThrow("label")).orEmpty().trim()
            if (label.isEmpty()) return@use null
            val atMillis = c.getLong(c.getColumnIndexOrThrow("at_millis"))
            val minutesLeft = ((atMillis - System.currentTimeMillis() + 30_000L) / 60_000L).toInt().coerceAtLeast(0)
            context.getString(R.string.luach_next_zman, speakable(label), inHowLong(minutesLeft))
        }
    }.getOrNull()

    /** "בעוד 25 דקות", "בעוד שעתיים ו־10 דקות" וכו׳, בצורה שנשמעת טבעי בהקראה. */
    internal fun inHowLong(totalMinutes: Int): String {
        if (totalMinutes < 1) return "בעוד פחות מדקה"
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        val minutes = when (m) {
            1 -> "דקה"
            2 -> "שתי דקות"
            else -> "$m דקות"
        }
        if (h == 0) return "בעוד $minutes"
        val hours = when (h) {
            1 -> "שעה"
            2 -> "שעתיים"
            else -> "$h שעות"
        }
        return if (m == 0) "בעוד $hours" else "בעוד $hours ו־$minutes"
    }

    /** קיצורים כמו ק"ש ומג"א נקראים רע בהקראה; פורסים אותם למילים. */
    internal fun speakable(label: String): String {
        var s = label.replace('״', '"').replace('׳', '\'')
        val words = listOf(
            "ק\"ש" to "קריאת שמע",
            "מג\"א" to "המגן אברהם",
            "גר\"א" to "הגר״א",
            "ר\"ת" to "רבנו תם"
        )
        for ((from, to) in words) s = s.replace(from, to)
        // "(המגן אברהם)" -> "לפי המגן אברהם"
        s = s.replace(Regex("\\(([^)]*)\\)")) { m -> "לפי " + m.groupValues[1].trim() }
        return s.replace(Regex("\\s+"), " ").trim()
    }
}
