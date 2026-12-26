package com.pro.keyboard

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// متغيرات داخل الجمل المحفوظة: {التاريخ} {الوقت} {اليوم} {الهجري}
object Templates {
    fun expand(text: String): String {
        if (!text.contains('{')) return text
        val now = Date()
        val arabic = Locale("ar")
        return text
            .replace("{التاريخ}", SimpleDateFormat("d MMMM yyyy", arabic).format(now))
            .replace("{الوقت}", SimpleDateFormat("hh:mm a", arabic).format(now))
            .replace("{اليوم}", SimpleDateFormat("EEEE", arabic).format(now))
            .replace("{الهجري}", Suggestions.hijriDate())
            .replace("{date}", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now))
            .replace("{time}", SimpleDateFormat("HH:mm", Locale.US).format(now))
    }
}
