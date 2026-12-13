package com.pro.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

enum class KeyboardMode { LETTERS, SYMBOLS, SYMBOLS_MORE, NUMPAD, EMOJI, CLIPBOARD }

interface KeyboardActions {
    fun onCommitText(text: String)
    fun onDelete()
    fun onEnter()
    fun onMoveCursor(delta: Int)
    fun onSetArabic(arabic: Boolean)
    fun onToggleShift()
    fun onSwitchMode(mode: KeyboardMode)
    fun onOpenAppSettings()
    fun onPickKeyboard()
    fun onClearClipboard()
    fun onVibrate()
    fun onShowPreview(anchor: View, label: String)
    fun onHidePreview()
    fun onBindDeleteView(deleteView: View)
    fun isSearchField(): Boolean
}

class KeyboardRenderer(private val context: Context, private val actions: KeyboardActions) {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var p: KeyboardThemePalette
    private var h = 0
    private var arabic = true

    private fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()

    fun build(isArabic: Boolean, isShift: Boolean, mode: KeyboardMode): View {
        p = KeyboardPrefs.getPalette(context)
        h = KeyboardPrefs.getKeyHeightPx(context)
        arabic = isArabic
        val root = column().apply {
            // اتجاه ثابت حتى لا ينعكس الترتيب على الأجهزة العربية
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(p.backgroundColor)
            setPadding(dp(3), dp(2), dp(3), dp(6))
        }
        root.addView(topBar(mode))
        when (mode) {
            KeyboardMode.LETTERS -> letters(root, isShift)
            KeyboardMode.SYMBOLS -> symbols(root, KeyboardLayouts.symbolRows, "=\\<", KeyboardMode.SYMBOLS_MORE)
            KeyboardMode.SYMBOLS_MORE -> symbols(root, KeyboardLayouts.moreRows, "#!?", KeyboardMode.SYMBOLS)
            KeyboardMode.NUMPAD -> numpad(root)
            KeyboardMode.EMOJI -> emojis(root)
            KeyboardMode.CLIPBOARD -> clipboard(root)
        }
        root.addView(bottomRow(mode))
        return root
    }

    private fun column() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun row() = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun LinearLayout.space(weight: Float) {
        addView(View(context), LinearLayout.LayoutParams(0, 1, weight))
    }

    private fun digit(n: Int): String = if (arabic) "٠١٢٣٤٥٦٧٨٩"[n].toString() else n.toString()

    private fun topBar(mode: KeyboardMode): LinearLayout = row().apply {
        val height = KeyboardPrefs.getTopBarHeightPx(context)
        fun item(icon: Int, label: String?, active: Boolean, tap: () -> Unit) {
            addView(key(label, icon, bg = if (active) p.specialKeyColor else p.backgroundColor,
                fg = if (active) p.accentColor else p.textColor, height = height, tap = tap))
        }
        fun toggle(target: KeyboardMode) =
            actions.onSwitchMode(if (mode == target) KeyboardMode.LETTERS else target)
        item(R.drawable.ic_settings, null, false) { actions.onOpenAppSettings() }
        item(R.drawable.ic_emoji, null, mode == KeyboardMode.EMOJI) { toggle(KeyboardMode.EMOJI) }
        item(R.drawable.ic_clipboard, null, mode == KeyboardMode.CLIPBOARD) { toggle(KeyboardMode.CLIPBOARD) }
        item(R.drawable.ic_keyboard, null, false) { actions.onPickKeyboard() }
        item(0, "En", !arabic) { actions.onSetArabic(false) }
        item(0, "ع", arabic) { actions.onSetArabic(true) }
    }

    private fun letters(root: LinearLayout, shift: Boolean) {
        val rows = if (arabic) KeyboardLayouts.arabicRows else KeyboardLayouts.englishRows
        rows.forEachIndexed { index, specs ->
            val line = row()
            val last = index == rows.lastIndex
            if (!arabic && index == 1) line.space(0.5f)
            if (!arabic && last) {
                line.addView(key(null, if (shift) R.drawable.ic_caps else R.drawable.ic_shift, weight = 1.5f,
                    bg = if (shift) p.accentColor else p.specialKeyColor,
                    fg = if (shift) Color.WHITE else p.textColor) { actions.onToggleShift() })
            }
            specs.forEach { spec ->
                val label = if (!arabic && shift) spec.main.uppercase() else spec.main
                line.addView(key(label, hint = spec.secondary, preview = true, alt = spec.secondary) {
                    actions.onCommitText(label)
                })
            }
            if (!arabic && index == 1) line.space(0.5f)
            if (last) line.addView(deleteKey(1.5f))
            root.addView(line)
        }
    }

    private fun symbols(root: LinearLayout, rows: List<List<String>>, switchLabel: String, other: KeyboardMode) {
        val numbers = row()
        (1..10).forEach { numbers.addView(charKey(digit(it % 10))) }
        root.addView(numbers)
        rows.forEachIndexed { index, symbols ->
            val line = row()
            val last = index == rows.lastIndex
            if (last) line.addView(key(switchLabel, weight = 1.5f, bg = p.specialKeyColor) { actions.onSwitchMode(other) })
            symbols.forEach { s ->
                val shown = if (!arabic) s else when (s) { "?" -> "؟"; ";" -> "؛"; else -> s }
                line.addView(charKey(shown))
            }
            if (last) line.addView(deleteKey(1.5f))
            root.addView(line)
        }
    }

    private fun numpad(root: LinearLayout) {
        listOf(listOf("1", "2", "3", "+"), listOf("4", "5", "6", "-"),
            listOf("7", "8", "9", "*"), listOf("/", "0", "=")).forEachIndexed { index, keys ->
            val line = row()
            keys.forEach { k -> line.addView(charKey(k.toIntOrNull()?.let { digit(it) } ?: k)) }
            if (index == 3) line.addView(deleteKey(1f))
            root.addView(line)
        }
    }

    private fun emojis(root: LinearLayout) {
        val box = column()
        KeyboardLayouts.emojis.chunked(8).forEach { chunk ->
            val line = row()
            chunk.forEach { e -> line.addView(key(e, bg = p.backgroundColor) { actions.onCommitText(e) }) }
            repeat(8 - chunk.size) { line.space(1f) }
            box.addView(line)
        }
        root.addView(ScrollView(context).apply { addView(box) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (h + dp(6)) * 3))
    }

    private fun clipboard(root: LinearLayout) {
        val list = column().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val items = ClipboardStore.getAll()
        if (items.isNotEmpty()) {
            list.addView(card("مسح الكل", p.accentColor, Color.WHITE) { actions.onClearClipboard() })
        }
        items.forEach { text -> list.addView(card(text, p.keyColor, p.textColor) { actions.onCommitText(text) }) }
        if (items.isEmpty()) {
            list.addView(card("لا توجد نصوص محفوظة. انسخ أي نص وسيظهر هنا.", p.backgroundColor, p.subTextColor) {})
        }
        root.addView(ScrollView(context).apply { addView(list) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (h + dp(6)) * 3))
    }

    private fun card(label: String, bg: Int, fg: Int, tap: () -> Unit) = TextView(context).apply {
        text = label
        textSize = 14f
        maxLines = 2
        setTextColor(fg)
        setPadding(dp(14), dp(10), dp(14), dp(10))
        background = keyBackground(bg)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(4), dp(3), dp(4), dp(3)) }
        setOnClickListener { actions.onVibrate(); tap() }
    }

    private fun bottomRow(mode: KeyboardMode): LinearLayout = row().apply {
        val special = p.specialKeyColor
        val comma = if (arabic) "،" else ","
        if (mode == KeyboardMode.LETTERS) {
            addView(key(if (arabic) "@؟!" else "@?!", bg = special) { actions.onSwitchMode(KeyboardMode.SYMBOLS) })
        } else {
            addView(key(if (arabic) "ابج" else "ABC", bg = special) { actions.onSwitchMode(KeyboardMode.LETTERS) })
        }
        addView(key("123", bg = special, hint = "☺", onHold = { actions.onSwitchMode(KeyboardMode.EMOJI) }) {
            actions.onSwitchMode(KeyboardMode.NUMPAD)
        })
        val question = if (arabic) "؟" else "?"
        addView(key(comma, hint = question, preview = true, alt = question) { actions.onCommitText(comma) })
        addView(spaceKey())
        if (mode == KeyboardMode.EMOJI || mode == KeyboardMode.CLIPBOARD) {
            addView(deleteKey(1f))
        } else {
            addView(key(".", hint = "!", preview = true, alt = "!") { actions.onCommitText(".") })
        }
        val enterIcon = if (actions.isSearchField()) R.drawable.ic_search else R.drawable.ic_enter
        addView(key(null, enterIcon, weight = 1.6f, bg = p.accentColor, fg = Color.WHITE) { actions.onEnter() })
    }

    private fun charKey(c: String) = key(c, preview = true) { actions.onCommitText(c) }

    private fun deleteKey(weight: Float): View =
        key(null, R.drawable.ic_delete, weight = weight, bg = p.specialKeyColor) {}
            .also { actions.onBindDeleteView(it) }

    // المسافة: ضغطة تكتب فراغ، والسحب يمين أو يسار يحرك المؤشر
    private fun spaceKey(): View {
        val view = key("‹     ${if (arabic) "العربية" else "English"}     ›", weight = 4.2f,
            fg = p.subTextColor) {}
        var lastX = 0f
        var moved = false
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { lastX = e.x; moved = false; v.isPressed = true; actions.onVibrate() }
                MotionEvent.ACTION_MOVE -> {
                    val step = dp(14)
                    while (e.x - lastX >= step) { actions.onMoveCursor(1); lastX += step; moved = true }
                    while (lastX - e.x >= step) { actions.onMoveCursor(-1); lastX -= step; moved = true }
                }
                MotionEvent.ACTION_UP -> { v.isPressed = false; if (!moved) actions.onCommitText(" ") }
                MotionEvent.ACTION_CANCEL -> v.isPressed = false
            }
            true
        }
        return view
    }

    private fun keyBackground(color: Int) = RippleDrawable(
        ColorStateList.valueOf(Color.argb(70, 128, 128, 160)),
        GradientDrawable().apply { setColor(color); cornerRadius = dp(8).toFloat() },
        null
    )

    private fun key(
        label: String?,
        icon: Int = 0,
        weight: Float = 1f,
        bg: Int = p.keyColor,
        fg: Int = p.textColor,
        height: Int = h,
        hint: String? = null,
        preview: Boolean = false,
        alt: String? = null,
        onHold: (() -> Unit)? = null,
        tap: () -> Unit
    ): FrameLayout {
        val frame = FrameLayout(context)
        frame.background = keyBackground(bg)
        frame.layoutParams = LinearLayout.LayoutParams(0, height, weight).apply { setMargins(dp(2), 0, dp(2), 0) }
        if (label != null) {
            val letterSize = KeyboardPrefs.getKeyTextSizeSp(context) + 3f
            frame.addView(TextView(context).apply {
                text = label
                textSize = if (label.length > 2) 14f else letterSize
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(fg)
            }, FrameLayout.LayoutParams(-1, -1))
        } else {
            frame.addView(ImageView(context).apply {
                setImageResource(icon)
                setColorFilter(fg)
            }, FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
        }
        if (hint != null) {
            frame.addView(TextView(context).apply {
                text = hint
                textSize = KeyboardPrefs.getSubTextSizeSp(context)
                includeFontPadding = false
                setTextColor(p.subTextColor)
            }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.RIGHT).apply { setMargins(0, dp(3), dp(4), 0) })
        }

        var held = false
        val holdTask = Runnable {
            held = true
            actions.onVibrate()
            if (alt != null) actions.onShowPreview(frame, alt)
            onHold?.invoke()
        }
        // المعاينة المكبرة تبقى ظاهرة طالما الإصبع على الزر
        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    held = false
                    v.isPressed = true
                    actions.onVibrate()
                    if (preview && label != null) actions.onShowPreview(v, label)
                    if (alt != null || onHold != null) handler.postDelayed(holdTask, 350L)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdTask)
                    v.isPressed = false
                    actions.onHidePreview()
                    if (e.actionMasked == MotionEvent.ACTION_UP) {
                        if (!held) tap() else if (alt != null) actions.onCommitText(alt)
                    }
                }
            }
            true
        }
        return frame
    }
}
