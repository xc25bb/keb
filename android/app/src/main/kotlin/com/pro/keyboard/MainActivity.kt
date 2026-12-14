package com.pro.keyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    // ثلاثة أحجام خط فقط في كل التطبيق
    private val TITLE = 22f
    private val BODY = 16f
    private val SMALL = 13f

    private var tab = 0
    private var inner = 0
    private val sky = Color.parseColor("#0A8FF0")
    private val ink = Color.parseColor("#17212B")
    private val gray = Color.parseColor("#7A8793")
    private val pale = Color.parseColor("#EEF5FA")

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult
        try {
            val bitmap = loadImage(uri)
            if (bitmap == null) {
                toast("تعذر فتح الصورة")
            } else {
                cropView = CropView(this, bitmap)
                render()
            }
        } catch (e: Exception) {
            toast("تعذر فتح الصورة")
        }
    }

    private var cropView: CropView? = null

    private fun loadImage(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= 28) {
            // ImageDecoder يراعي اتجاه صور الكاميرا
            val source = ImageDecoder.createSource(contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(maxOf(1, info.size.width / 1440))
            }
        }
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        options.inSampleSize = maxOf(1, options.outWidth / 1440)
        options.inJustDecodeBounds = false
        return contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (cropView == null && inner == 0) finish() else {
                    cropView = null
                    inner = 0
                    render()
                }
            }
        })
        render()
        askMic(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        askMic(intent)
    }

    private fun askMic(source: Intent?) {
        if (source?.getBooleanExtra("mic", false) == true) requestMic()
    }

    private fun requestMic() = ActivityCompat.requestPermissions(this,
        arrayOf(Manifest.permission.RECORD_AUDIO), 102)

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && cropView == null) render()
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

    private fun font(bold: Boolean) =
        Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)

    private fun label(value: String, size: Float = BODY, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = font(bold)
    }

    private fun icon(res: Int, tint: Int, size: Int = 26) = ImageView(this).apply {
        setImageResource(res)
        setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    private fun pill(value: String, fill: Int, color: Int, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = BODY
        typeface = font(true)
        isAllCaps = false
        letterSpacing = 0f
        setTextColor(color)
        background = box(fill, 30)
        stateListAnimator = null
        setOnClickListener { action() }
    }

    private var scroll: ScrollView? = null

    private fun screen(content: LinearLayout) {
        val view = ScrollView(this).apply {
            isFillViewport = true
            fitsSystemWindows = true
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(pale)
            addView(content)
        }
        setContentView(view)
        WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = true
    }

    private fun page(title: String, subtitle: String) = column().apply {
        gravity = Gravity.CENTER
        setPadding(dp(24), dp(24), dp(24), dp(24))
        addView(icon(R.drawable.ic_keyboard, sky, 88))
        addView(label(title, TITLE, ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(8)) })
        addView(label(subtitle, BODY, gray).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(24)) })
    }

    private fun wide() = LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(12) }

    private fun setupScreen(enabled: Boolean) {
        val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val content = page("أهلاً بك", "خطوتين بسيطتين لتشغيل الكيبورد")
        content.addView(pill(if (enabled) "١. تم التفعيل ✓" else "١. تفعيل الكيبورد",
            if (enabled) Color.WHITE else sky, if (enabled) gray else Color.WHITE) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }, wide())
        content.addView(pill("٢. اختيار الكيبورد", if (enabled) sky else Color.WHITE,
            if (enabled) Color.WHITE else gray) {
            if (enabled) manager.showInputMethodPicker() else toast("فعّل الكيبورد أولاً")
        }, wide())
        screen(content)
    }

    private fun permissionsScreen() {
        val content = page("الأذونات والإعدادات", "اختر ما يناسبك، ويمكنك تغييره لاحقاً")
        val card = group(content)
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            card.item(R.drawable.ic_bell, "الإشعارات", if (granted) "مسموح ✓" else "سماح") {
                if (!granted) ActivityCompat.requestPermissions(this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
        val sound = KeyboardPrefs.getInt(this, "sound", 40) > 0
        card.item(R.drawable.ic_bell, "صوت الكتابة", if (sound) "مفعل ✓" else "متوقف") {
            KeyboardPrefs.setInt(this, "sound", if (sound) 0 else 40)
            render()
        }
        val vibrate = KeyboardPrefs.isVibrateEnabled(this)
        card.item(R.drawable.ic_keyboard, "الاهتزاز", if (vibrate) "مفعل ✓" else "متوقف") {
            KeyboardPrefs.setVibrateEnabled(this, !vibrate)
            render()
        }
        card.item(R.drawable.ic_mic, "المايكروفون",
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED) "مسموح ✓" else "سماح") { requestMic() }
        content.addView(pill("متابعة", sky, Color.WHITE) {
            KeyboardPrefs.setInt(this, "onboarded", 1)
            render()
        }, wide())
        screen(content)
    }

    private fun cropScreen(crop: CropView) {
        (crop.parent as? ViewGroup)?.removeView(crop)
        val content = column().apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(24), 0, dp(24))
        }
        content.addView(label("ضبط صورة الخلفية", TITLE, ink, true).apply { gravity = Gravity.CENTER })
        content.addView(label("حرّك الصورة بإصبعك، وكبّرها بإصبعين", BODY, gray).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(8), dp(16), dp(24))
        })
        // نفس قياس الكيبورد: الشريط العلوي + أربعة صفوف
        val height = KeyboardPrefs.getTopBarHeightPx(this) + KeyboardPrefs.getKeyHeightPx(this) * 4 + dp(38)
        content.addView(crop, LinearLayout.LayoutParams(-1, height))
        val buttons = column().apply { setPadding(dp(24), dp(24), dp(24), 0) }
        buttons.addView(pill("تطبيق", sky, Color.WHITE) {
            KeyboardPrefs.backgroundFile(this).outputStream().use {
                crop.result().compress(Bitmap.CompressFormat.JPEG, 90, it)
            }
            cropView = null
            toast("تم تطبيق الخلفية")
            render()
        }, wide())
        buttons.addView(pill("إلغاء", Color.WHITE, gray) {
            cropView = null
            render()
        }, wide())
        content.addView(buttons)
        screen(content)
    }

    private fun render() {
        val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = manager.enabledInputMethodList.any { it.packageName == packageName }
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        if (!enabled || current?.startsWith("$packageName/") != true) {
            setupScreen(enabled)
            return
        }
        if (KeyboardPrefs.getInt(this, "onboarded", 0) == 0) {
            permissionsScreen()
            return
        }
        cropView?.let {
            cropScreen(it)
            return
        }
        val position = scroll?.scrollY ?: 0
        val root = column().apply {
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.WHITE)
            fitsSystemWindows = true
        }
        val header = row().apply { setPadding(dp(20), dp(12), dp(20), dp(12)) }
        val titles = listOf("الأشكال", "الإيموجي", "الإعدادات")
        header.addView(label(titles[tab], TITLE, ink, true), weighted())
        header.addView(pill("تجربة الكيبورد", sky, Color.WHITE) { tryKeyboard() })
        root.addView(header)

        val body = column().apply { setPadding(dp(14), dp(6), dp(14), dp(20)) }
        when (tab) {
            0 -> themesPage(body)
            1 -> emojiPage(body)
            else -> when (inner) {
                1 -> keysPage(body)
                2 -> typingPage(body)
                3 -> toolbarPage(body)
                else -> settingsPage(body)
            }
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
                addView(label(title, SMALL, color))
                setOnClickListener { tab = i; inner = 0; scroll = null; render() }
            }
            nav.addView(item, weighted())
        }
        root.addView(nav)
        setContentView(root)
        WindowInsetsControllerCompat(window, root).isAppearanceLightStatusBars = true
        view.post { view.scrollTo(0, position) }
    }

    private fun themesPage(body: LinearLayout) {
        val tools = row()
        fun tool(res: Int, title: String, action: () -> Unit) {
            tools.addView(column().apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(12), 0, dp(12))
                addView(icon(res, sky, 36))
                addView(label(title, SMALL, gray))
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
            addView(label(if (selected) "✓ ${theme.name}" else theme.name, SMALL, if (selected) sky else ink)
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
        body.addView(label("اضغط على أي إيموجي لنسخه", SMALL, gray))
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
            body.addView(label(name, BODY, ink, true).apply { setPadding(dp(4), dp(12), 0, dp(6)) })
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
        line.addView(label(value, SMALL, gray))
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

    private fun open(page: Int) {
        inner = page
        scroll = null
        render()
    }

    private fun LinearLayout.toggle(res: Int, title: String, key: String, default: Boolean = true) {
        val value = KeyboardPrefs.flag(this@MainActivity, key, default)
        item(res, title, if (value) "مفعل ●" else "متوقف ○") {
            KeyboardPrefs.setInt(this@MainActivity, key, if (value) 0 else 1)
            render()
        }
    }

    private fun back(body: LinearLayout, title: String) {
        group(body).item(R.drawable.ic_right, title, "رجوع") { open(0) }
    }

    private fun keysPage(body: LinearLayout) {
        back(body, "اللغة والمفاتيح")
        group(body).apply {
            toggle(R.drawable.ic_size, "صف أرقام فوق الحروف", "numRow", false)
            toggle(R.drawable.ic_translate, "أرقام عربية ١٢٣", "arDigits")
            toggle(R.drawable.ic_left, "أسهم تحريك المؤشر", "arrows", false)
            toggle(R.drawable.ic_mic, "الكتابة بالصوت (ضغط مطول على المسافة)", "voice")
        }
    }

    private fun typingPage(body: LinearLayout) {
        back(body, "مساعد الكتابة")
        group(body).apply {
            toggle(R.drawable.ic_check, "اقتراح الكلمات", "suggest")
            toggle(R.drawable.ic_emoji, "اقتراح الإيموجي", "emojiSuggest")
            toggle(R.drawable.ic_shift, "حرف كبير أول الجملة", "autoCaps", false)
            toggle(R.drawable.ic_space, "مسافتان تضعان نقطة", "doubleSpace")
            toggle(R.drawable.ic_enter, "ضبط المسافة مع الترقيم", "autoSpace", false)
            toggle(R.drawable.ic_size, "ناتج العمليات الحسابية", "calc")
        }
    }

    private fun toolbarPage(body: LinearLayout) {
        back(body, "أزرار الشريط العلوي")
        group(body).apply {
            toggle(R.drawable.ic_translate, "الترجمة", "tb_translate")
            toggle(R.drawable.ic_clipboard, "الحافظة", "tb_clipboard")
            toggle(R.drawable.ic_emoji, "الإيموجي", "tb_emoji")
            toggle(R.drawable.ic_decor, "الزخرفة", "tb_decor")
        }
    }

    private fun settingsPage(body: LinearLayout) {
        fun pref(key: String, default: Int) = KeyboardPrefs.getInt(this, key, default)
        fun put(key: String): (Int) -> Unit = { KeyboardPrefs.setInt(this, key, it) }
        val sizes = listOf("صغير", "متوسط", "كبير")

        group(body).apply {
            item(R.drawable.ic_translate, "اللغة والمفاتيح") { open(1) }
            item(R.drawable.ic_check, "مساعد الكتابة") { open(2) }
            item(R.drawable.ic_keyboard, "أزرار الشريط العلوي") { open(3) }
        }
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
                    if (list.size < words.all.size) {
                        getSharedPreferences("kb_pairs", Context.MODE_PRIVATE).edit().clear().apply()
                    }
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
        body.addView(label("الإصدار " + packageManager.getPackageInfo(packageName, 0).versionName, SMALL, gray)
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
