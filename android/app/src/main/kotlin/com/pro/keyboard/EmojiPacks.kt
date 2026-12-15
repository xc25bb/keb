package com.pro.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

// رسومات إيموجي مفتوحة المصدر (Twemoji، ترخيص CC-BY 4.0). تُنزَّل عند أول استعمال وتُحفظ على الجهاز
object EmojiPacks {
    val names = listOf("كلاسيكي (خط جهازك)", "Twemoji (رسومات مفتوحة)")
    private const val BASE = "https://cdn.jsdelivr.net/gh/jdecked/twemoji@latest/assets/72x72/"
    private val main = Handler(Looper.getMainLooper())
    private val memory = LruCache<String, Bitmap>(400)
    private val failed = HashSet<String>()

    fun active(context: Context): Int = KeyboardPrefs.getInt(context, "emojiPack", 0)

    // اسم الملف: الرموز بالست عشري مفصولة بشرطة، ونحذف FE0F إن لم يكن هناك ZWJ
    private fun fileName(emoji: String): String {
        val points = mutableListOf<Int>()
        var i = 0
        while (i < emoji.length) {
            val point = emoji.codePointAt(i)
            points.add(point)
            i += Character.charCount(point)
        }
        val joined = points.contains(0x200D)
        return points.filter { joined || it != 0xFE0F }.joinToString("-") { it.toString(16) }
    }

    fun load(context: Context, emoji: String, done: (Bitmap) -> Unit) {
        val name = fileName(emoji)
        memory.get(name)?.let { done(it); return }
        if (name in failed) return
        thread {
            val dir = File(context.cacheDir, "twemoji").apply { mkdirs() }
            val file = File(dir, "$name.png")
            var bitmap: Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
            if (bitmap == null) {
                try {
                    val connection = URL("$BASE$name.png").openConnection() as HttpURLConnection
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    if (connection.responseCode == 200) {
                        file.outputStream().use { out -> connection.inputStream.use { it.copyTo(out) } }
                        bitmap = BitmapFactory.decodeFile(file.path)
                    }
                    connection.disconnect()
                } catch (e: Exception) {
                    bitmap = null
                }
            }
            if (bitmap == null) {
                synchronized(failed) { failed.add(name) }
            } else {
                memory.put(name, bitmap)
                main.post { done(bitmap) }
            }
        }
    }
}
