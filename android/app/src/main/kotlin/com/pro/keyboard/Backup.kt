package com.pro.keyboard

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

// نسخ احتياطي للإعدادات والجمل والاختصارات والقاموس (بدون الحافظة)
object Backup {
    private val files = listOf(KeyboardPrefs.PREFS_NAME, "kb_words", "kb_pairs", "kb_shortcuts", "kb_freq")

    fun export(context: Context, uri: Uri): Boolean = try {
        val root = JSONObject()
        files.forEach { name ->
            val part = JSONObject()
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                when (value) {
                    is Int -> part.put(key, JSONObject().put("i", value))
                    is Boolean -> part.put(key, JSONObject().put("b", value))
                    is String -> part.put(key, JSONObject().put("s", value))
                    is Set<*> -> part.put(key, JSONObject().put("a", JSONArray(value.map { it.toString() })))
                }
            }
            root.put(name, part)
        }
        context.contentResolver.openOutputStream(uri)?.use { it.write(root.toString().toByteArray()) }
        true
    } catch (e: Exception) {
        false
    }

    fun import(context: Context, uri: Uri): Boolean = try {
        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        val root = JSONObject(text ?: return false)
        files.forEach { name ->
            val part = root.optJSONObject(name) ?: return@forEach
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            part.keys().forEach { key ->
                val item = part.getJSONObject(key)
                when {
                    item.has("i") -> editor.putInt(key, item.getInt("i"))
                    item.has("b") -> editor.putBoolean(key, item.getBoolean("b"))
                    item.has("s") -> editor.putString(key, item.getString("s"))
                    item.has("a") -> {
                        val array = item.getJSONArray("a")
                        editor.putStringSet(key, (0 until array.length()).map { array.getString(it) }.toSet())
                    }
                }
            }
            editor.apply()
        }
        true
    } catch (e: Exception) {
        false
    }
}
