package com.pro.keyboard

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

// الحافظة محفوظة على الجهاز، والمثبت يبقى في الأعلى
object ClipboardStore {
    private const val MAX_ITEMS = 35
    private val items = mutableListOf<String>()
    private val pinned = mutableListOf<String>()
    private var prefs: SharedPreferences? = null

    fun load(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences("kb_clips", Context.MODE_PRIVATE)
        fun read(key: String): List<String> {
            val array = JSONArray(store.getString(key, "[]"))
            return (0 until array.length()).map { array.getString(it) }
        }
        items.addAll(read("items"))
        pinned.addAll(read("pinned"))
        prefs = store
    }

    private fun save() {
        prefs?.edit()?.putString("items", JSONArray(items).toString())
            ?.putString("pinned", JSONArray(pinned).toString())?.apply()
    }

    fun add(text: String?): Boolean {
        val clean = text?.trim()
        if (clean.isNullOrEmpty() || clean in pinned || items.firstOrNull() == clean) return false
        items.remove(clean)
        items.add(0, clean)
        while (items.size > MAX_ITEMS) items.removeAt(items.lastIndex)
        save()
        return true
    }

    fun getAll(): List<String> = pinned + items
    fun isPinned(text: String): Boolean = text in pinned
    fun count(): Int = pinned.size + items.size

    fun togglePin(text: String) {
        if (pinned.remove(text)) items.add(0, text) else {
            items.remove(text)
            pinned.add(0, text)
        }
        save()
    }

    fun remove(text: String) {
        items.remove(text)
        pinned.remove(text)
        save()
    }

    fun clear() {
        items.clear()
        pinned.clear()
        save()
    }
}
