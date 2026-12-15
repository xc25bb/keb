package com.pro.keyboard

import android.content.Context

// اختصارات نصية: اكتب الاختصار ثم مسافة فيتحول إلى النص الكامل
object Shortcuts {
    private fun store(context: Context) = context.getSharedPreferences("kb_shortcuts", Context.MODE_PRIVATE)

    fun expand(context: Context, token: String): String? =
        if (token.isEmpty()) null else store(context).getString(token, null)

    fun all(context: Context): List<String> =
        store(context).all.entries.sortedBy { it.key }.map { "${it.key}=${it.value}" }

    fun save(context: Context, items: List<String>) {
        val editor = store(context).edit().clear()
        items.forEach {
            val key = it.substringBefore("=").trim()
            val value = it.substringAfter("=", "").trim()
            if (key.isNotEmpty() && value.isNotEmpty()) editor.putString(key, value)
        }
        editor.apply()
    }
}
