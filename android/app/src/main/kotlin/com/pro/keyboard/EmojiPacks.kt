package com.pro.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.LruCache
import java.io.File
import java.util.concurrent.Executors

// حزم إيموجي يضيفها المستخدم من ملف ZIP فيه صور PNG سميت برمز الإيموجي (1f600.png).
// تظهر داخل الكيبورد فقط، والنص المرسَل يبقى إيموجي عادي
object EmojiPacks {
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val memory = LruCache<String, Bitmap>(300)
    private const val MAX_FILES = 5000
    private const val MAX_BYTES = 400_000

    private fun prefs(context: Context) = context.getSharedPreferences(KeyboardPrefs.PREFS_NAME, Context.MODE_PRIVATE)
    private fun root(context: Context) = File(context.filesDir, "emoji_packs")

    fun list(context: Context): List<String> =
        root(context).listFiles()?.filter { it.isDirectory }?.map { it.name }?.sorted() ?: emptyList()

    fun activeName(context: Context): String? =
        prefs(context).getString("emojiPackName", null)?.takeIf { File(root(context), it).isDirectory }

    fun setActive(context: Context, name: String?) {
        val editor = prefs(context).edit()
        if (name == null) editor.remove("emojiPackName") else editor.putString("emojiPackName", name)
        editor.apply()
        memory.evictAll()
    }

    fun count(context: Context, name: String): Int = File(root(context), name).listFiles()?.size ?: 0

    fun delete(context: Context, name: String) {
        if (activeName(context) == name) setActive(context, null)
        File(root(context), name).deleteRecursively()
        memory.evictAll()
    }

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

    private fun normalize(raw: String): String {
        val name = raw.lowercase().removeSuffix(".png").removePrefix("emoji_u").replace('_', '-')
        val parts = name.split("-")
        return if (parts.contains("200d")) name else parts.filter { it != "fe0f" }.joinToString("-")
    }

    private fun displayName(context: Context, uri: Uri): String {
        var name: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use {
            if (it.moveToFirst()) {
                val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = it.getString(index)
            }
        }
        val clean = (name ?: "pack").removeSuffix(".zip").replace(Regex("[^\\p{L}\\p{N}_-]"), "_").take(30)
        return if (clean.isEmpty()) "pack" else clean
    }

    // يستورد الحزمة ويرجع اسمها وعدد الصور
    fun importZip(context: Context, uri: Uri): Pair<String, Int> {
        val name = displayName(context, uri)
        var count = 0
        try {
            val dir = File(root(context), name).apply { deleteRecursively(); mkdirs() }
            context.contentResolver.openInputStream(uri)?.use { raw ->
                java.util.zip.ZipInputStream(raw).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null && count < MAX_FILES) {
                        val base = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory && base.lowercase().endsWith(".png")) {
                            val target = File(dir, normalize(base) + ".png")
                            var size = 0
                            target.outputStream().use { out ->
                                val buffer = ByteArray(8192)
                                while (true) {
                                    val read = zip.read(buffer)
                                    if (read < 0) break
                                    size += read
                                    if (size <= MAX_BYTES) out.write(buffer, 0, read)
                                }
                            }
                            if (size > MAX_BYTES) target.delete() else count++
                        }
                        entry = zip.nextEntry
                    }
                }
            }
        } catch (e: Exception) {
            // نكتفي بما تم استيراده
        }
        if (count == 0) File(root(context), name).deleteRecursively() else setActive(context, name)
        return name to count
    }

    fun load(context: Context, emoji: String, done: (Bitmap) -> Unit) {
        val pack = activeName(context) ?: return
        val name = fileName(emoji)
        val key = "$pack/$name"
        memory.get(key)?.let { done(it); return }
        worker.execute {
            val file = File(File(root(context), pack), "$name.png")
            if (file.exists()) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, bounds)
                val options = BitmapFactory.Options().apply { inSampleSize = maxOf(1, bounds.outWidth / 96) }
                BitmapFactory.decodeFile(file.path, options)?.let { bitmap ->
                    memory.put(key, bitmap)
                    main.post { done(bitmap) }
                }
            }
        }
    }
}
