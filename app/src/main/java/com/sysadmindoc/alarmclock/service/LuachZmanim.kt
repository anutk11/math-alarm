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
            val minute = c.getInt(c.getColumnIndexOrThrow("minute"))
            val dayOffset = c.getInt(c.getColumnIndexOrThrow("day_offset"))
            val hour24 = (minute / 60) % 24
            val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
            val time = "%d:%02d".format(hour12, minute % 60)
            context.getString(
                if (dayOffset == 0) R.string.luach_next_zman_today else R.string.luach_next_zman_later,
                speakable(label),
                time
            )
        }
    }.getOrNull()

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
