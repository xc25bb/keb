package com.pro.keyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private var tab = 0
    private val sky = Color.parseColor("#0A8FF0")
    private val ink = Color.parseColor("#17212B")
    private val gray = Color.parseColor("#7A8793")
    private val pale = Color.parseColor("#EEF5FA")

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@registerForActivityResult
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        options.inSampleSize = maxOf(1, options.outWidth / 1080)
        options.inJustDecodeBounds = false
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        if (bitmap != null) {
            KeyboardPrefs.backgroundFile(this).outputStream().use {
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it)
            }
            toast("تم تعيين صورة الخلفية")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) render()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun box(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    private fun weighted(weight: Float = 1f) = LinearLayout.LayoutParams(0, -2, weight)

    private fun label(value: String, size: Float = 16f, color: Int = ink) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
    }

    private fun icon(res: Int, tint: Int, size: Int = 26) = ImageView(this).apply {
        setImageResource(res)
        setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    private fun pill(value: String, fill: Int, color: Int, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 15f
        setTextColor(color)
        background = box(fill, 30)
        stateListAnimator = null
        setOnClickListener { action() }
    }

    private var scroll: ScrollView? = null

    private fun render() {
        val position = scroll?.scrollY ?: 0
        val root = column().apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.WHITE)
            fitsSystemWindows = true
        }
        val header = row().apply { setPadding(dp(20), dp(12), dp(20), dp(12)) }
        val titles = listOf("الأشكال", "الإيموجي", "الإعدادات")
        header.addView(label(titles[tab], 22f), weighted())
        header.addView(pill("تجربة الكيبورد", sky, Color.WHITE) { tryKeyboard() })
        root.addView(header)

        val body = column().apply { setPadding(dp(14), dp(6), dp(14), dp(20)) }
        when (tab) {
            0 -> themesPage(body)
            1 -> emojiPage(body)
            else -> settingsPage(body)
        }
        val view = ScrollView(this).apply { addView(body); setBackgroundColor(pale) }
        scroll = view
        root.addView(view, LinearLayout.LayoutParams(-1, 0, 1f))

        val nav = row().apply { setPadding(0, dp(6), 0, dp(6)) }
        val icons = listOf(R.drawable.ic_palette, R.drawable.ic_emoji, R.drawable.ic_settings)
        titles.forEachIndexed { i, title ->
            val color = if (i == tab) sky else gray
            val item = column().apply {
                gravity = Gravity.CENTER
                addView(icon(icons[i], color))
                addView(label(title, 12f, color))
                setOnClickListener { tab = i; scroll = null; render() }
            }
            nav.addView(item, weighted())
        }
        root.addView(nav)
        setContentView(root)
        WindowInsetsControllerCompat(window, root).isAppearanceLightStatusBars = true
        view.post { view.scrollTo(0, position) }
    }

    private fun setupCard(body: LinearLayout) {
        val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = manager.enabledInputMethodList.any { it.packageName == packageName }
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        if (current?.startsWith("$packageName/") == true) return
        body.addView(pill(if (enabled) "١. تم التفعيل ✓" else "١. تفعيل الكيبورد",
            if (enabled) Color.WHITE else sky, if (enabled) gray else Color.WHITE) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        body.addView(pill("٢. اختيار الكيبورد", if (enabled) sky else Color.WHITE,
            if (enabled) Color.WHITE else gray) { manager.showInputMethodPicker() })
    }

    private fun themesPage(body: LinearLayout) {
        setupCard(body)
        val tools = row()
        fun tool(res: Int, title: String, action: () -> Unit) {
            tools.addView(column().apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, dp(12))
                addView(icon(res, sky, 36))
                addView(label(title, 13f, gray))
                setOnClickListener { action() }
            }, weighted())
        }
        tool(R.drawable.ic_size, "اختيار صورة") { pickImage.launch("image/*") }
        tool(R.drawable.ic_palette, "لون مخصص") { hueDialog() }
        tool(R.drawable.ic_trash, "إزالة الصورة") {
            KeyboardPrefs.backgroundFile(this).delete()
            toast("تمت إزالة الصورة")
        }
        body.addView(tools)
        KeyboardPrefs.themes.chunked(2).forEach { pair ->
            val line = row()
            pair.forEach { line.addView(themeCard(it), weighted().apply { setMargins(dp(5), dp(5), dp(5), dp(5)) }) }
            body.addView(line)
        }
    }

    private fun themeCard(theme: KeyboardThemePalette): View {
        val selected = KeyboardPrefs.getThemeId(this) == theme.id
        val preview = column().apply {
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(dp(6), dp(10), dp(6), dp(8))
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(theme.backgroundColor, theme.backgroundEnd)).apply { cornerRadius = dp(14).toFloat() }
        }
        listOf("ضصقفغعهخ", "شسيبلات", "ظطذدزرو").forEach { letters ->
            val line = row().apply { gravity = Gravity.CENTER }
            letters.forEach { ch ->
                line.addView(label(ch.toString(), 11f, theme.textColor).apply {
                    gravity = Gravity.CENTER
                    background = box(theme.keyColor, 4)
                }, LinearLayout.LayoutParams(0, dp(24), 1f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
            }
            preview.addView(line)
        }
        return column().apply {
            setPadding(dp(4), dp(4), dp(4), dp(8))
            background = box(Color.WHITE, 16).apply { if (selected) setStroke(dp(3), sky) }
            addView(preview)
            addView(label(if (selected) "✓ ${theme.name}" else theme.name, 14f, if (selected) sky else ink)
                .apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
            setOnClickListener {
                KeyboardPrefs.setThemeId(this@MainActivity, theme.id)
                KeyboardPrefs.backgroundFile(this@MainActivity).delete()
                render()
            }
        }
    }

    private fun hueDialog() {
        val bar = SeekBar(this).apply {
            max = 359
            progress = KeyboardPrefs.getInt(this@MainActivity, "hue", 200)
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        fun paint(hue: Int) {
            bar.thumb?.setTint(Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.8f, 0.9f)))
        }
        paint(bar.progress)
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) = paint(value)
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        AlertDialog.Builder(this).setTitle("اختر اللون").setView(bar)
            .setPositiveButton("حفظ") { _, _ ->
                KeyboardPrefs.setInt(this, "hue", bar.progress)
                KeyboardPrefs.setThemeId(this, 100)
                KeyboardPrefs.backgroundFile(this).delete()
                render()
            }.setNegativeButton("إلغاء", null).show()
    }

    private fun emojiPage(body: LinearLayout) {
        body.addView(label("اضغط على أي إيموجي لنسخه", 14f, gray))
        KeyboardExtras.emojiCategories.forEach { (name, all) ->
            val card = column().apply { background = box(Color.WHITE, 16); setPadding(dp(8), dp(8), dp(8), dp(8)) }
            all.split(" ").take(18).chunked(6).forEach { chunk ->
                val line = row()
                chunk.forEach { emoji ->
                    line.addView(label(emoji, 26f).apply {
                        gravity = Gravity.CENTER
                        setPadding(0, dp(6), 0, dp(6))
                        setOnClickListener {
                            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("emoji", emoji))
                            toast("تم النسخ $emoji")
                        }
                    }, weighted())
                }
                card.addView(line)
            }
            body.addView(label(name, 20f).apply { setPadding(dp(4), dp(12), 0, dp(6)) })
            body.addView(card)
        }
    }

    private fun group(body: LinearLayout): LinearLayout {
        val card = column().apply { background = box(Color.WHITE, 16) }
        body.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        return card
    }

    private fun LinearLayout.item(res: Int, title: String, value: String = "‹", action: () -> Unit) {
        val line = row().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
            setOnClickListener { action() }
        }
        line.addView(icon(res, sky, 24))
        line.addView(label(title).apply { setPadding(dp(14), 0, dp(14), 0) }, weighted())
        line.addView(label(value, 14f, gray))
        addView(line)
    }

    private fun LinearLayout.choice(res: Int, title: String, names: List<String>, values: List<Int>,
                                    current: Int, save: (Int) -> Unit) {
        val index = values.indexOf(current).coerceAtLeast(0)
        item(res, title, names[index]) {
            AlertDialog.Builder(this@MainActivity).setTitle(title)
                .setSingleChoiceItems(names.toTypedArray(), index) { dialog, which ->
                    save(values[which])
                    dialog.dismiss()
                    render()
                }.show()
        }
    }

    private fun settingsPage(body: LinearLayout) {
        fun pref(key: String, default: Int) = KeyboardPrefs.getInt(this, key, default)
        fun put(key: String): (Int) -> Unit = { KeyboardPrefs.setInt(this, key, it) }
        val sizes = listOf("صغير", "متوسط", "كبير")

        group(body).apply {
            choice(R.drawable.ic_bell, "صوت الكتابة", listOf("إيقاف", "هادئ", "متوسط", "عالي"),
                listOf(0, 40, 70, 100), pref("sound", 40), put("sound"))
            val vibrate = KeyboardPrefs.isVibrateEnabled(this@MainActivity)
            item(R.drawable.ic_keyboard, "الاهتزاز", if (vibrate) "مفعل" else "متوقف") {
                KeyboardPrefs.setVibrateEnabled(this@MainActivity, !vibrate)
                render()
            }
        }
        group(body).apply {
            choice(R.drawable.ic_size, "حجم الكيبورد", sizes, listOf(0, 1, 2),
                KeyboardPrefs.getKeyboardSize(this@MainActivity)) { KeyboardPrefs.setKeyboardSize(this@MainActivity, it) }
            choice(R.drawable.ic_settings, "حجم الخط", sizes, listOf(0, 1, 2),
                KeyboardPrefs.getFontSize(this@MainActivity)) { KeyboardPrefs.setFontSize(this@MainActivity, it) }
            choice(R.drawable.ic_palette, "نعومة الأزرار", listOf("خفيفة", "ناعمة", "دائرية"),
                listOf(6, 12, 22), pref("radius", 12), put("radius"))
        }
        group(body).apply {
            item(R.drawable.ic_clipboard, "الجمل المستخدمة") {
                listDialog("الجمل المستخدمة", KeyboardPrefs.getPhrases(this@MainActivity)) {
                    KeyboardPrefs.setPhrases(this@MainActivity, it)
                }
            }
            item(R.drawable.ic_check, "قاموسي") {
                val words = getSharedPreferences("kb_words", Context.MODE_PRIVATE)
                listDialog("قاموسي", words.all.keys.sorted()) { list ->
                    val editor = words.edit().clear()
                    list.forEach { editor.putInt(it, 5) }
                    editor.apply()
                }
            }
            item(R.drawable.ic_trash, "مسح الحافظة المؤقتة") {
                ClipboardStore.clear()
                toast("تم المسح")
            }
        }
        group(body).apply {
            if (Build.VERSION.SDK_INT >= 33) {
                item(R.drawable.ic_bell, "تفعيل الإشعارات") {
                    ActivityCompat.requestPermissions(this@MainActivity,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
                }
            }
            item(R.drawable.ic_enter, "مشاركة التطبيق") {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, "جرّب تطبيق الكيبورد العربي")
                startActivity(Intent.createChooser(send, "مشاركة"))
            }
        }
        body.addView(label("الإصدار " + packageManager.getPackageInfo(packageName, 0).versionName, 13f, gray)
            .apply { gravity = Gravity.CENTER })
    }

    // إضافة عنصر جديد، والضغط على عنصر موجود يحذفه
    private fun listDialog(title: String, items: List<String>, save: (List<String>) -> Unit) {
        val input = EditText(this).apply { hint = "اكتب هنا للإضافة" }
        val content = column().apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
        val dialog = AlertDialog.Builder(this).setTitle(title)
            .setView(ScrollView(this).apply { addView(content) })
            .setPositiveButton("إضافة") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isNotEmpty()) save(items + value)
            }.setNegativeButton("إغلاق", null).create()
        items.forEach { entry ->
            content.addView(pill("$entry   ✕", pale, ContextCompat.getColor(this, android.R.color.black)) {
                save(items - entry)
                dialog.dismiss()
            })
        }
        dialog.show()
    }

    private fun tryKeyboard() {
        val input = EditText(this).apply { hint = "اكتب هنا..."; minLines = 3 }
        AlertDialog.Builder(this).setTitle("تجربة الكيبورد").setView(input)
            .setPositiveButton("تم", null).show()
        input.requestFocus()
    }
}
