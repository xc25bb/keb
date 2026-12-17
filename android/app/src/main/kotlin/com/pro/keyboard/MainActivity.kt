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
    internal val TITLE = 22f
    internal val BODY = 16f
    internal val SMALL = 13f

    internal var tab = 0
    private var slide = 0
    internal var inner = 0
    internal val self: MainActivity get() = this
    internal val sky = Color.parseColor("#B8860B")
    internal val ink = Color.parseColor("#0F1B2D")
    internal val gray = Color.parseColor("#7B8794")
    internal val soft = Color.parseColor("#FBF1D6")
    internal val pale = Color.parseColor("#FAF7F0")

    internal val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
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

    internal var cropView: CropView? = null

    internal val importPack = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let {
            val count = EmojiPacks.importZip(this, it)
            toast(if (count > 0) "تم استيراد $count صورة" else "لم أجد صور PNG في الملف")
            if (count > 0) KeyboardPrefs.setInt(this, "emojiPack", 2)
            render()
        }
    }

    internal val saveBackup = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { toast(if (Backup.export(this, it)) "تم حفظ النسخة الاحتياطية" else "تعذر الحفظ") }
    }

    internal val loadBackup = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let {
            toast(if (Backup.import(this, it)) "تمت استعادة النسخة" else "الملف غير صالح")
            render()
        }
    }

    internal fun loadImage(uri: Uri): Bitmap? {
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
                when {
                    cropView != null -> { cropView = null; render() }
                    inner != 0 -> { inner = 0; render() }
                    tab != 0 -> go(0)
                    else -> confirmExit()
                }
            }
        })
        render()
        askMic(intent)
    }

    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle("الخروج من التطبيق")
            .setMessage("هل تريد الخروج من كيبورد الذهبي؟")
            .setPositiveButton("خروج") { _, _ -> finish() }
            .setNegativeButton("البقاء", null)
            .show()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        askMic(intent)
    }

    internal fun askMic(source: Intent?) {
        if (source?.getBooleanExtra("mic", false) == true) requestMic()
    }

    internal fun requestMic() = ActivityCompat.requestPermissions(this,
        arrayOf(Manifest.permission.RECORD_AUDIO), 102)

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && cropView == null) render()
    }

    internal fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    internal fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    internal fun box(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    internal fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    internal fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    internal fun weighted(weight: Float = 1f) = LinearLayout.LayoutParams(0, -2, weight)

    internal fun font(bold: Boolean) =
        Typeface.create(if (bold) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)

    internal fun label(value: String, size: Float = BODY, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = font(bold)
    }

    internal fun icon(res: Int, tint: Int, size: Int = 26) = ImageView(this).apply {
        setImageResource(res)
        setColorFilter(tint)
        layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    }

    internal fun pill(value: String, fill: Int, color: Int, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = BODY
        typeface = font(true)
        isAllCaps = false
        letterSpacing = 0f
        setTextColor(color)
        background = box(fill, 24)
        stateListAnimator = null
        Motion.touchScale(this)
        gravity = Gravity.CENTER
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        includeFontPadding = false
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(18), 0, dp(18), 0)
        setOnClickListener { action() }
    }

    internal var scroll: ScrollView? = null

    // انتقال لقسم محدد (مع صفحة داخلية اختيارية)
    internal fun go(target: Int, page: Int = 0) {
        slide = if (target == tab) 0 else if (target > tab) 1 else -1
        tab = target
        inner = page
        scroll = null
        render()
    }

    internal fun ripple(base: Int = Color.WHITE) = android.graphics.drawable.RippleDrawable(
        android.content.res.ColorStateList.valueOf(Color.argb(40, 184, 134, 11)),
        android.graphics.drawable.ColorDrawable(base), android.graphics.drawable.ColorDrawable(Color.WHITE))

    internal fun render() {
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
            setBackgroundColor(pale)
            fitsSystemWindows = true
        }
        val titles = listOf("الرئيسية", "الثيمات", "الإيموجي", "الإعدادات")
        val pages = listOf("اللغات ولوحة المفاتيح", "مساعد الكتابة", "الشريط العلوي", "الأصوات والاهتزاز")
        val heading = if (tab == 3 && inner > 0) pages[inner - 1] else titles[tab]
        val header = row().apply {
            setPadding(dp(20), dp(6), dp(16), dp(6))
            setBackgroundColor(Color.WHITE)
            elevation = dp(2).toFloat()
        }
        header.addView(label(heading, TITLE, ink, true), weighted())
        header.addView(label("تجربة", SMALL, sky, true).apply {
            gravity = Gravity.CENTER
            background = box(soft, 18)
            setPadding(dp(16), dp(7), dp(16), dp(7))
            setOnClickListener { tryKeyboard() }
        })
        root.addView(header, LinearLayout.LayoutParams(-1, dp(52)))

        val body = column().apply { setPadding(dp(14), dp(12), dp(14), dp(24)) }
        when (tab) {
            0 -> homePage(body)
            1 -> themesPage(body)
            2 -> Unit
            else -> when (inner) {
                1 -> languagesPage(body)
                4 -> soundPage(body)
                2 -> typingPage(body)
                3 -> toolbarPage(body)
                else -> settingsPage(body)
            }
        }
        // سحب يمين أو يسار للتنقل بين الأقسام الرئيسية
        val swipe = SwipeScrollView(this) { direction ->
            val target = tab + direction
            if (target in 0..3) go(target)
        }.apply {
            addView(body)
            isVerticalScrollBarEnabled = false
        }
        // شاشة الإيموجي قائمة طويلة بحد ذاتها
        val view: View = if (tab == 2) emojiList() else swipe
        scroll = if (tab == 2) null else swipe
        root.addView(view, LinearLayout.LayoutParams(-1, 0, 1f))

        val nav = row().apply {
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = floatArrayOf(dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), 0f, 0f, 0f, 0f)
            }
            elevation = dp(10).toFloat()
        }
        val icons = listOf(R.drawable.ic_keyboard, R.drawable.ic_palette, R.drawable.ic_emoji, R.drawable.ic_settings)
        titles.forEachIndexed { i, title ->
            val active = i == tab
            val color = if (active) sky else gray
            val item = column().apply {
                background = ripple()
                Motion.touchScale(this)
                setPadding(0, dp(2), 0, dp(2))
                val chip = LinearLayout(this@MainActivity).apply {
                    gravity = Gravity.CENTER
                    background = if (active) box(soft, 16) else null
                    addView(icon(icons[i], color, 22))
                }
                if (active) Motion.pop(chip)
                addView(chip, LinearLayout.LayoutParams(dp(60), dp(32)).apply { gravity = Gravity.CENTER_HORIZONTAL })
                addView(label(title, SMALL - 1, color, active).apply { gravity = Gravity.CENTER },
                    LinearLayout.LayoutParams(-1, -2))
                setOnClickListener { go(i) }
            }
            nav.addView(item, weighted())
        }
        root.addView(nav)
        setContentView(root)
        WindowInsetsControllerCompat(window, root).isAppearanceLightStatusBars = true
        view.post { scroll?.scrollTo(0, position) }
        if (slide != 0) {
            // انزلاق ناعم عند تغيير القسم
            view.alpha = 0f
            view.translationX = -slide * dp(40).toFloat()
            view.animate().alpha(1f).translationX(0f).setDuration(200).start()
            slide = 0
        }
    }

    internal fun group(body: LinearLayout): LinearLayout {
        val card = column().apply {
            background = box(Color.WHITE, 18)
            elevation = dp(1).toFloat()
        }
        body.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        return card
    }

    internal fun LinearLayout.item(res: Int, title: String, value: String = "‹", action: () -> Unit) {
        val line = row().apply {
            setPadding(dp(16), dp(15), dp(16), dp(15))
            background = ripple()
            setOnClickListener { action() }
        }
        line.addView(icon(res, sky, 24))
        line.addView(label(title).apply { setPadding(dp(14), 0, dp(14), 0) }, weighted())
        line.addView(label(value, SMALL, gray))
        addView(line)
    }

    internal fun LinearLayout.choice(res: Int, title: String, names: List<String>, values: List<Int>,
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

    internal fun LinearLayout.switchRow(res: Int, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val line = row().apply { setPadding(dp(16), dp(12), dp(16), dp(12)) }
        line.addView(icon(res, sky, 24))
        line.addView(label(title).apply { setPadding(dp(14), 0, dp(14), 0) }, weighted())
        line.addView(ToggleSwitch(this@MainActivity, checked, onChange))
        addView(line)
    }

    internal fun LinearLayout.toggle(res: Int, title: String, key: String, default: Boolean = true) {
        switchRow(res, title, KeyboardPrefs.flag(this@MainActivity, key, default)) {
            KeyboardPrefs.setInt(this@MainActivity, key, if (it) 1 else 0)
        }
    }
}
