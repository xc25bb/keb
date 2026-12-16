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
    val names = listOf("إيموجي أندرويد (خط الجهاز)", "رسومات Twemoji المفتوحة", "حزمتي الخاصة (ملف ZIP)")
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

    fun customCount(context: Context): Int =
        File(context.filesDir, "custom_emoji").listFiles()?.size ?: 0

    // يستورد صور PNG من ملف ZIP؛ اسم كل صورة رمز الإيموجي مثل 1f600.png أو emoji_u1f600.png
    fun importZip(context: Context, uri: android.net.Uri): Int {
        var count = 0
        try {
            val dir = File(context.filesDir, "custom_emoji").apply { mkdirs() }
            context.contentResolver.openInputStream(uri)?.use { raw ->
                java.util.zip.ZipInputStream(raw).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val base = entry.name.substringAfterLast('/').lowercase()
                        if (!entry.isDirectory && base.endsWith(".png")) {
                            val name = base.removeSuffix(".png").removePrefix("emoji_u").replace('_', '-')
                            File(dir, "$name.png").outputStream().use { zip.copyTo(it) }
                            count++
                        }
                        entry = zip.nextEntry
                    }
                }
            }
            memory.evictAll()
        } catch (e: Exception) {
            return count
        }
        return count
    }

    fun load(context: Context, emoji: String, done: (Bitmap) -> Unit) {
        val name = fileName(emoji)
        val custom = active(context) == 2
        val key = (if (custom) "c-" else "t-") + name
        if (custom) {
            // الحزمة الخاصة تُقرأ من الجهاز فقط ولا تُنزَّل
            memory.get(key)?.let { done(it); return }
            val local = File(context.filesDir, "custom_emoji/$name.png")
            if (local.exists()) BitmapFactory.decodeFile(local.path)?.let { memory.put(key, it); done(it) }
            return
        }
        memory.get(key)?.let { done(it); return }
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
                memory.put(key, bitmap)
                main.post { done(bitmap) }
            }
        }
    }
}
