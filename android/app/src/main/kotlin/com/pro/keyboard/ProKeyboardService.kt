herepackage com.pro.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ProKeyboardService : InputMethodService() {

    private var isArabic = true
    private var isShift = false
    private var activeTab = "KEYS" // KEYS, EMOJI, CLIPBOARD
    private val clipboardHistory = mutableListOf<String>()
    private lateinit var rootLayout: LinearLayout

    private val arabicRows = listOf(
        listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج", "د"),
        listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط"),
        listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ")
    )

    private val englishRows = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    private val numbersRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")

    private val emojis = listOf(
        "😀", "😂", "🥰", "😍", "😎", "😭", "😡", "👍", "🙏", "❤️",
        "🔥", "✨", "🎉", "💯", "🌹", "🤲", "🕌", "📱", "💻", "✅",
        "⚡", "⭐", "🌙", "☀️", "🎁", "💎", "🚀", "🤝", "👏", "👌"
    )

    override fun onCreate() {
        super.onCreate()
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.addPrimaryClipChangedListener {
            val prefs = getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
            val enabled = prefs.getBoolean("flutter.kb_clipboard", true)
            if (enabled) {
                val text = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (!text.isNullOrBlank() && !clipboardHistory.contains(text)) {
                    clipboardHistory.add(0, text)
                    if (clipboardHistory.size > 25) clipboardHistory.removeLast()
                    if (::rootLayout.isInitialized && activeTab == "CLIPBOARD") {
                        renderKeyboard()
                    }
                }
            }
        }
    }

    override fun onCreateInputView(): View {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(6, 8, 6, 12)
        }
        renderKeyboard()
        return rootLayout
    }

    override fun onStartInputView(info: android.view.inputmethod.EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::rootLayout.isInitialized) renderKeyboard()
    }

    private fun getThemeColors(): Triple<Int, Int, Int> {
        val prefs = getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
        return when (prefs.getLong("flutter.kb_theme", 0L).toInt()) {
            1 -> Triple(Color.parseColor("#12121A"), Color.parseColor("#252535"), Color.WHITE) // ليلي
            2 -> Triple(Color.parseColor("#2B2110"), Color.parseColor("#B8860B"), Color.WHITE) // ذهبي
            else -> Triple(Color.parseColor("#E3F2FD"), Color.WHITE, Color.parseColor("#0D47A1")) // سماوي
        }
    }

    private fun vibrateKey() {
        val prefs = getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("flutter.kb_vibrate", true)) return
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(22, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(22)
        }
    }

    private fun renderKeyboard() {
        rootLayout.removeAllViews()
        val (bgColor, keyColor, textColor) = getThemeColors()
        rootLayout.setBackgroundColor(bgColor)

        // الشريط العلوي (أحرف / إيموجي / حافظة)
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(4, 2, 4, 8)
        }

        topBar.addView(createTabButton("⌨️ أحرف", "KEYS", keyColor, textColor))
        topBar.addView(createTabButton("😀 إيموجي", "EMOJI", keyColor, textColor))
        topBar.addView(createTabButton("📋 الحافظة (${clipboardHistory.size})", "CLIPBOARD", keyColor, textColor))
        rootLayout.addView(topBar)

        when (activeTab) {
            "EMOJI" -> renderEmojiPanel(keyColor)
            "CLIPBOARD" -> renderClipboardPanel(keyColor, textColor)
            else -> renderKeysPanel(keyColor, textColor)
        }
    }

    private fun createTabButton(title: String, tab: String, keyColor: Int, textColor: Int): Button {
        return Button(this).apply {
            text = title
            textSize = 12f
            setTextColor(if (activeTab == tab) Color.WHITE else textColor)
            background = GradientDrawable().apply {
                setColor(if (activeTab == tab) Color.parseColor("#0288D1") else keyColor)
                cornerRadius = 16f
            }
            layoutParams = LinearLayout.LayoutParams(0, 88, 1f).apply {
                setMargins(4, 0, 4, 0)
            }
            setOnClickListener {
                vibrateKey()
                activeTab = tab
                renderKeyboard()
            }
        }
    }

    private fun renderKeysPanel(keyColor: Int, textColor: Int) {
        val prefs = getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
        val showNumbers = prefs.getBoolean("flutter.kb_numbers", true)

        if (showNumbers) {
            rootLayout.addView(createKeyRow(numbersRow, keyColor, textColor))
        }

        val rows = if (isArabic) arabicRows else englishRows
        rows.forEachIndexed { index, row ->
            val displayRow = if (!isArabic && isShift) row.map { it.uppercase() } else row
            val rowLayout = createKeyRow(displayRow, keyColor, textColor)

            if (index == rows.lastIndex) {
                if (!isArabic) {
                    val shiftBtn = createActionKey(if (isShift) "⬆" else "⇧", keyColor, textColor, 1.3f) {
                        isShift = !isShift
                        renderKeyboard()
                    }
                    rowLayout.addView(shiftBtn, 0)
                }
                val delBtn = createActionKey("⌫", Color.parseColor("#D32F2F"), Color.WHITE, 1.4f) {
                    currentInputConnection?.deleteSurroundingText(1, 0)
                }
                rowLayout.addView(delBtn)
            }
            rootLayout.addView(rowLayout)
        }

        // الصف السفلي (تبديل اللغة - مسافة - إدخال)
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 0)
        }

        bottomRow.addView(createActionKey(if (isArabic) "EN" else "عربي", Color.parseColor("#0288D1"), Color.WHITE, 1.5f) {
            isArabic = !isArabic
            renderKeyboard()
        })

        bottomRow.addView(createActionKey("مسافة", keyColor, textColor, 4.5f) {
            currentInputConnection?.commitText(" ", 1)
        })

        bottomRow.addView(createActionKey("⏎", Color.parseColor("#2E7D32"), Color.WHITE, 1.5f) {
            currentInputConnection?.commitText("\n", 1)
        })

        rootLayout.addView(bottomRow)
    }

    private fun createKeyRow(keys: List<String>, keyColor: Int, textColor: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 3, 0, 3)
            for (k in keys) {
                addView(createActionKey(k, keyColor, textColor, 1f) {
                    currentInputConnection?.commitText(k, 1)
                    if (!isArabic && isShift) {
                        isShift = false
                        renderKeyboard()
                    }
                })
            }
        }
    }

    private fun createActionKey(label: String, bgColor: Int, txtColor: Int, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 16f
            isAllCaps = false
            setTextColor(txtColor)
            setPadding(0, 0, 0, 0)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 14f
            }
            layoutParams = LinearLayout.LayoutParams(0, 112, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener {
                vibrateKey()
                onClick()
            }
        }
    }

    private fun renderEmojiPanel(keyColor: Int) {
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 460)
        }
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        emojis.chunked(6).forEach { group ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            group.forEach { emoji ->
                row.addView(createActionKey(emoji, keyColor, Color.BLACK, 1f) {
                    currentInputConnection?.commitText(emoji, 1)
                })
            }
            container.addView(row)
        }
        scroll.addView(container)
        rootLayout.addView(scroll)
    }

    private fun renderClipboardPanel(keyColor: Int, textColor: Int) {
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 460)
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
        }

        if (clipboardHistory.isEmpty()) {
            val emptyTxt = TextView(this).apply {
                text = "الحافظة فارغة حالياً. انسخ أي نص ليظهر هنا تلقائياً."
                setTextColor(textColor)
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(16, 60, 16, 60)
            }
            container.addView(emptyTxt)
        } else {
            clipboardHistory.forEach { item ->
                val clipBtn = Button(this).apply {
                    text = item
                    maxLines = 2
                    isAllCaps = false
                    setTextColor(textColor)
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setPadding(24, 16, 24, 16)
                    background = GradientDrawable().apply {
                        setColor(keyColor)
                        cornerRadius = 14f
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 6, 0, 6) }
                    setOnClickListener {
                        vibrateKey()
                        currentInputConnection?.commitText(item, 1)
                    }
                }
                container.addView(clipBtn)
            }
        }
        scroll.addView(container)
        rootLayout.addView(scroll)
    }
}
