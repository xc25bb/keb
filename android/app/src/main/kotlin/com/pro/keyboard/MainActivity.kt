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
    internal var inner = 0
    internal val self: MainActivity get() = this
    internal val sky = Color.parseColor("#0A8FF0")
    internal val ink = Color.parseColor("#17212B")
    internal val gray = Color.parseColor("#7A8793")
    internal val pale = Color.parseColor("#EEF5FA")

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
        background = box(fill, 30)
        stateListAnimator = null
        gravity = Gravity.CENTER
        textAlignment = View.TEXT_ALIGNMENT_CENTER
        includeFontPadding = false
        minWidth = 0
        minimumWidth = 0
        setPadding(dp(18), 0, dp(18), 0)
        setOnClickListener { action() }
    }

    internal var scroll: ScrollView? = null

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
            setBackgroundColor(Color.WHITE)
            fitsSystemWindows = true
        }
        val header = row().apply { setPadding(dp(20), dp(12), dp(20), dp(12)) }
        val titles = listOf("الأشكال", "الإيموجي", "الإعدادات")
        val pages = listOf("اللغات ولوحة المفاتيح", "مساعد الكتابة", "الشريط العلوي", "الأصوات والاهتزاز")
        val heading = if (tab == 2 && inner > 0) pages[inner - 1] else titles[tab]
        header.addView(label(heading, TITLE, ink, true), weighted())
        header.addView(pill("تجربة الكيبورد", sky, Color.WHITE) { tryKeyboard() })
        root.addView(header)

        val body = column().apply { setPadding(dp(18), dp(14), dp(18), dp(28)) }
        when (tab) {
            0 -> themesPage(body)
            1 -> emojiPage(body)
            else -> when (inner) {
                1 -> languagesPage(body)
                4 -> soundPage(body)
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
                addView(icon(icons[i], color).apply {
                    (layoutParams as LinearLayout.LayoutParams).gravity = Gravity.CENTER_HORIZONTAL
                })
                addView(label(title, SMALL, color).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2))
                setOnClickListener { tab = i; inner = 0; scroll = null; render() }
            }
            nav.addView(item, weighted())
        }
        root.addView(nav)
        setContentView(root)
        WindowInsetsControllerCompat(window, root).isAppearanceLightStatusBars = true
        view.post { view.scrollTo(0, position) }
    }

    internal fun group(body: LinearLayout): LinearLayout {
        val card = column().apply { background = box(Color.WHITE, 16) }
        body.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        return card
    }

    internal fun LinearLayout.item(res: Int, title: String, value: String = "‹", action: () -> Unit) {
        val line = row().apply {
            setPadding(dp(16), dp(16), dp(16), dp(16))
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

    internal fun LinearLayout.toggle(res: Int, title: String, key: String, default: Boolean = true) {
        val value = KeyboardPrefs.flag(this@MainActivity, key, default)
        item(res, title, if (value) "مفعل ●" else "متوقف ○") {
            KeyboardPrefs.setInt(this@MainActivity, key, if (value) 0 else 1)
            render()
        }
    }
}
