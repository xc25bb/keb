package com.pro.keyboard

object ClipboardStore {
    private val items = mutableListOf<String>()
    private const val MAX_ITEMS = 30

    fun add(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val clean = text.trim()
        if (items.firstOrNull() == clean) return false
        items.remove(clean)
        items.add(0, clean)
        if (items.size > MAX_ITEMS) {
            items.removeAt(items.lastIndex)
        }
        return true
    }

    fun getAll(): List<String> = items.toList()

    fun count(): Int = items.size

    fun clear() {
        items.clear()
    }
}
