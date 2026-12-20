package com.pro.keyboard

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

// خط إيموجي يضيفه المستخدم (ملف TTF). يُستعمل لعرض الإيموجي داخل الكيبورد فقط،
// أما النص المرسَل فيبقى إيموجي عادي ويعرضه جهاز المستلم بخطه
object EmojiFont {
    private const val MAX_BYTES = 90L * 1024 * 1024
    private var cached: Typeface? = null
    private var stamp = -1L

    private fun file(context: Context) = File(context.filesDir, "emoji_font.ttf")
    private fun prefs(context: Context) = context.getSharedPreferences(KeyboardPrefs.PREFS_NAME, Context.MODE_PRIVATE)

    fun installedName(context: Context): String? =
        if (file(context).exists()) prefs(context).getString("emojiFontName", "خط مخصص") else null

    fun enabled(context: Context) = installedName(context) != null && KeyboardPrefs.flag(context, "emojiFontOn")

    fun setEnabled(context: Context, on: Boolean) = KeyboardPrefs.setInt(context, "emojiFontOn", if (on) 1 else 0)

    fun typeface(context: Context): Typeface? {
        if (!enabled(context)) return null
        val font = file(context)
        if (font.lastModified() != stamp) {
            cached = try { Typeface.createFromFile(font) } catch (e: Exception) { null }
            stamp = font.lastModified()
        }
        return cached
    }

    fun remove(context: Context) {
        file(context).delete()
        cached = null
        stamp = -1L
    }

    private fun displayName(context: Context, uri: Uri): String {
        var name: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = it.getString(index)
            }
        }
        return name ?: "خط مخصص"
    }

    // يرجع رسالة النتيجة، والنجاح يعني أن الخط صار مفعلاً
    fun import(context: Context, uri: Uri): Pair<Boolean, String> {
        return try {
            val temp = File(context.filesDir, "emoji_font.tmp")
            var total = 0L
            var header = ByteArray(4)
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (total == 0L) header = buffer.copyOf(4)
                        total += read
                        if (total > MAX_BYTES) break
                        out.write(buffer, 0, read)
                    }
                }
            }
            val signature = header.joinToString("") { "%02x".format(it) }
            val valid = signature == "00010000" || signature == "74727565" || signature == "4f54544f"
            when {
                total > MAX_BYTES -> { temp.delete(); false to "الملف كبير جداً" }
                signature == "74746366" -> { temp.delete(); false to "ملفات TTC غير مدعومة، استعمل ملف TTF" }
                !valid -> { temp.delete(); false to "الملف ليس خط TTF صالحاً" }
                else -> {
                    file(context).delete()
                    temp.renameTo(file(context))
                    prefs(context).edit().putString("emojiFontName", displayName(context, uri)).apply()
                    setEnabled(context, true)
                    cached = null
                    stamp = -1L
                    true to "تم تفعيل الخط"
                }
            }
        } catch (e: Exception) {
            false to "تعذر قراءة الملف"
        }
    }
}
