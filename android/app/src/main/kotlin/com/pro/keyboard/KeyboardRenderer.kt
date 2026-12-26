package com.pro.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ListView
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

enum class KeyboardMode { LETTERS, SYMBOLS, SYMBOLS_MORE, NUMPAD, EMOJI, CLIPBOARD, DECOR, CALC, EDIT }

interface KeyboardActions {
    fun onCommitText(text: String)
    fun onDelete()
    fun onEnter()
    fun onMoveCursor(delta: Int)
    fun onMoveLine(delta: Int)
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
    fun onShowVariants(anchor: View, items: List<String>)
    fun onMoveVariant(x: Float, y: Float)
    fun onPickVariant(): String?
    fun onPickSuggestion(word: String)
    fun onPickEmoji(emoji: String)
    fun onToggleTranslate()
    fun onVoice()
    fun onEdit(action: String)
    fun onTextTool(op: String)
    fun onShareApp()
    fun onPasteClip()
    fun onDismissSuggestions()
    fun onRefresh()
    fun onAddPhrase()
    fun onSwipeSpace(delta: Int)
    fun onApplyTranslation()
    fun onApplyDecor(styled: String)
}

class KeyboardRenderer(private val context: Context, private val actions: KeyboardActions) {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var p: KeyboardThemePalette
    private var h = 0
    private var arabic = true
    private var cachedAt = -1L
    private var cachedImage: Bitmap? = null
    private var emojiTab = 1
    private val backTint = Color.parseColor("#1976D2")
    private var expression = ""
    private var lastSent = ""
    private var confirmClear = false
    private var pinBuffer = ""
    private var pinFirst: String? = null
    private var pinMessage = ""
    private var confirmReset = false
    private var editTab = 0
    private var lastSuggestionKey = "||null"
    private var clipTab = 0
    private var menuFor: String? = null
    private var faces = false
    private var face: Typeface = Typeface.DEFAULT
    private val flips = BooleanArray(4)
    private var translating = false
    private var translation: TextView? = null
    private lateinit var top: FrameLayout
    private var currentMode = KeyboardMode.LETTERS
    private var decorList: LinearLayout? = null

    private fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()

    fun build(isArabic: Boolean, isShift: Boolean, mode: KeyboardMode, translate: Boolean): View {
        translating = translate
        face = Typeface.create(KeyboardPrefs.fontFaces.getOrElse(KeyboardPrefs.getInt(context, "font", 0)) { "sans-serif" },
            Typeface.NORMAL)
        translation = null
        p = KeyboardPrefs.getPalette(context)
        h = KeyboardPrefs.getKeyHeightPx(context)
        arabic = isArabic
        val root = column().apply {
            // اتجاه ثابت حتى لا ينعكس الترتيب على الأجهزة العربية
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            background = keyboardBackground()
            setPadding(dp(3), dp(2), dp(3), dp(6))
        }
        currentMode = mode
        decorList = null
        if (mode == KeyboardMode.DECOR) decorPanel(root)
        if (translate) {
            translation = card("اكتب ليتم الترجمة", p.keyColor, p.textColor) { actions.onApplyTranslation() }
            root.addView(translation)
        }
        lastSuggestionKey = "||null"
        top = FrameLayout(context).apply { minimumHeight = KeyboardPrefs.getTopBarHeightPx(context) + dp(6) }
        top.addView(topBar(mode))
        if (mode != KeyboardMode.CALC && mode != KeyboardMode.CLIPBOARD && mode != KeyboardMode.EMOJI) root.addView(top)
        when (mode) {
            KeyboardMode.LETTERS, KeyboardMode.DECOR -> letters(root, isShift)
            KeyboardMode.SYMBOLS -> symbols(root, KeyboardLayouts.symbolRows, "=\\<", KeyboardMode.SYMBOLS_MORE)
            KeyboardMode.SYMBOLS_MORE -> symbols(root, KeyboardLayouts.moreRows, "#!?", KeyboardMode.SYMBOLS)
            KeyboardMode.NUMPAD -> numpad(root)
            KeyboardMode.EMOJI -> emojis(root)
            KeyboardMode.CLIPBOARD -> clipboard(root)
            KeyboardMode.CALC -> calculator(root)
            KeyboardMode.EDIT -> editPanel(root)
        }
        if (mode == KeyboardMode.CLIPBOARD) {
            root.addView(clipboardBar())
        } else {
            confirmClear = false
            if (mode != KeyboardMode.NUMPAD && mode != KeyboardMode.CALC && mode != KeyboardMode.EMOJI) {
                root.addView(bottomRow(mode))
            }
        }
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

    private fun digit(n: Int): String =
        if (KeyboardPrefs.flag(context, "arDigits", false)) "٠١٢٣٤٥٦٧٨٩"[n].toString() else n.toString()

    private fun on(key: String, default: Boolean = true) = KeyboardPrefs.flag(context, key, default)

    private fun topBar(mode: KeyboardMode): LinearLayout = row().apply {
        val height = KeyboardPrefs.getTopBarHeightPx(context)
        fun item(icon: Int, label: String?, active: Boolean, tap: () -> Unit) {
            addView(key(label, icon, bg = if (active) p.specialKeyColor else p.backgroundColor,
                fg = if (active) p.accentColor else p.textColor, height = height, tap = tap))
        }
        fun toggle(target: KeyboardMode) =
            actions.onSwitchMode(if (mode == target) KeyboardMode.LETTERS else target)
        if (on("tb_calc")) item(R.drawable.ic_calc, null, mode == KeyboardMode.CALC) { toggle(KeyboardMode.CALC) }
        if (on("tb_share")) item(R.drawable.ic_share, null, false) { actions.onShareApp() }
        if (on("tb_edit")) item(R.drawable.ic_edit, null, mode == KeyboardMode.EDIT) { toggle(KeyboardMode.EDIT) }
        item(R.drawable.ic_settings, null, false) { actions.onOpenAppSettings() }
        if (on("tb_emoji")) item(R.drawable.ic_emoji, null, mode == KeyboardMode.EMOJI) { toggle(KeyboardMode.EMOJI) }
        if (on("tb_clipboard")) item(R.drawable.ic_clipboard, null, mode == KeyboardMode.CLIPBOARD) { toggle(KeyboardMode.CLIPBOARD) }
        if (on("tb_translate")) item(R.drawable.ic_translate, null, translating) { actions.onToggleTranslate() }
    }

    private fun letters(root: LinearLayout, shift: Boolean) {
        val rows = if (arabic) {
            if (on("arabic11", false)) KeyboardLayouts.arabic11 else KeyboardLayouts.arabicRows
        } else {
            if (on("azerty", false)) KeyboardLayouts.azerty else KeyboardLayouts.englishRows
        }
        if (on("numRow", false)) {
            val numbers = row()
            (1..10).forEach { numbers.addView(charKey(digit(it % 10))) }
            root.addView(numbers)
        }
        if (on("tashkeel", false)) {
            val marks = row()
            "\u064E \u064F \u0650 \u0651 \u0652 \u064B \u064C \u064D".split(" ").forEach { mark ->
                marks.addView(key("\u25CC$mark", bg = p.specialKeyColor, height = dp(38)) { actions.onCommitText(mark) })
            }
            root.addView(marks)
        }
        if (on("arrows", false)) {
            val arrows = row()
            arrows.addView(key(null, R.drawable.ic_left, bg = p.specialKeyColor) { actions.onMoveCursor(-1) })
            arrows.addView(key(null, R.drawable.ic_right, bg = p.specialKeyColor) { actions.onMoveCursor(1) })
            arrows.addView(key("︿", bg = p.specialKeyColor) { actions.onMoveLine(-1) })
            arrows.addView(key("﹀", bg = p.specialKeyColor) { actions.onMoveLine(1) })
            root.addView(arrows)
        }
        rows.forEachIndexed { index, specs ->
            val line = row()
            val last = index == rows.lastIndex
            if (!arabic && index == 1 && specs.size == 9) line.space(0.5f)
            if (!arabic && last) {
                line.addView(key(null, if (shift) R.drawable.ic_caps else R.drawable.ic_shift, weight = 1.5f,
                    bg = if (shift) p.accentColor else p.specialKeyColor,
                    fg = if (shift) Color.WHITE else p.textColor) { actions.onToggleShift() }
                    .also { if (shift) Motion.pulse(it.getChildAt(0), 1.18f) })
            }
            specs.forEach { spec ->
                val label = if (!arabic && shift) spec.main.uppercase() else spec.main
                line.addView(key(label, hint = if (on("hints")) spec.secondary else null, preview = true, vars = KeyboardExtras.variants(spec.main)) {
                    actions.onCommitText(label)
                })
            }
            if (!arabic && index == 1 && specs.size == 9) line.space(0.5f)
            if (last) line.addView(deleteKey(1.5f))
            root.addView(line)
        }
    }

    private fun symbols(root: LinearLayout, rows: List<List<String>>, switchLabel: String, other: KeyboardMode) {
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
        val full = (h + dp(6)) * 4
        val board = LinearLayout(context)
        fun part(weight: Float) = column().also {
            board.addView(it, LinearLayout.LayoutParams(0, full, weight))
        }
        fun line(parent: LinearLayout, vararg keys: View) {
            val r = row()
            keys.forEach { r.addView(it) }
            parent.addView(r)
        }
        val side = column()
        listOf(".", ",", "+", "-", "×", "/", "=", "%", "#", "(", ")", "*").forEach {
            line(side, charKey(it))
        }
        board.addView(ScrollView(context).apply { addView(side) }, LinearLayout.LayoutParams(0, full, 0.8f))
        val middle = part(3f)
        listOf(1, 4, 7).forEach { start ->
            line(middle, charKey(digit(start)), charKey(digit(start + 1)), charKey(digit(start + 2)))
        }
        val special = p.specialKeyColor
        line(middle,
            key(null, R.drawable.ic_back, fg = backTint, bg = special) { actions.onSwitchMode(KeyboardMode.LETTERS) },
            charKey(digit(0)),
            key("@?!", bg = special) { actions.onSwitchMode(KeyboardMode.SYMBOLS) })
        val end = part(1f)
        line(end, deleteKey(1f))
        line(end, key(if (on("arDigits", false)) "1234" else "١٢٣٤", bg = special) {
            KeyboardPrefs.setInt(context, "arDigits", if (on("arDigits", false)) 0 else 1)
            actions.onSwitchMode(KeyboardMode.NUMPAD)
        })
        line(end, key("␣", bg = special) { actions.onCommitText(" ") })
        line(end, key(null, R.drawable.ic_enter, bg = p.accentColor, fg = Color.WHITE) { actions.onEnter() })
        root.addView(board)
    }

    private fun calculator(root: LinearLayout) {
        val screen = card("", p.keyColor, p.textColor) {}
        screen.textSize = 22f
        screen.gravity = Gravity.RIGHT
        fun result() = Calculator.calculate(expression)
        fun show() {
            screen.text = if (expression.isEmpty()) "0" else
                expression + (result()?.let { "  =  $it" } ?: "")
        }
        show()
        root.addView(screen)
        fun send(value: String) {
            actions.onCommitText(value)
            lastSent = value
            expression = ""
            show()
        }
        val small = dp(44)
        listOf("7 8 9 ÷", "4 5 6 ×", "1 2 3 -", "0 . % +").forEach { keys ->
            val line = row()
            keys.split(" ").forEach { k ->
                val number = k.all { it.isDigit() || it == '.' }
                line.addView(key(k, bg = if (number) p.keyColor else p.specialKeyColor, height = small) {
                    expression = (expression + k).takeLast(40)
                    show()
                })
            }
            root.addView(line)
        }
        // تحويل الوحدات، والضغط ثانية يعكس الاتجاه، وزر لكتابة الرقم بالكلمات
        val converters = listOf(
            Triple("كم⇄ميل", { x: Double -> x * 0.621371 }, { x: Double -> x / 0.621371 }),
            Triple("كغ⇄رطل", { x: Double -> x * 2.20462 }, { x: Double -> x / 2.20462 }),
            Triple("°م⇄°ف", { x: Double -> x * 9 / 5 + 32 }, { x: Double -> (x - 32) * 5 / 9 }),
            Triple("سم⇄إنش", { x: Double -> x / 2.54 }, { x: Double -> x * 2.54 })
        )
        val tools = row()
        converters.forEachIndexed { i, (title, forward, backward) ->
            tools.addView(key(title, bg = p.specialKeyColor, height = dp(36)) {
                val value = (result() ?: expression).toDoubleOrNull()
                if (value != null) {
                    val converted = (if (flips[i]) backward else forward)(value)
                    flips[i] = !flips[i]
                    expression = if (converted == Math.floor(converted) && Math.abs(converted) < 1e12)
                        converted.toLong().toString() else String.format(java.util.Locale.US, "%.4f", converted).trimEnd('0').trimEnd('.')
                    show()
                }
            })
        }
        tools.addView(key("كلمات", bg = p.specialKeyColor, height = dp(36)) {
            (result() ?: expression).toDoubleOrNull()?.let { actions.onCommitText(Calculator.words(it.toLong())) }
        })
        root.addView(tools)
        val bottom = row()
        bottom.addView(key(null, R.drawable.ic_back, fg = backTint, bg = p.specialKeyColor) { actions.onSwitchMode(KeyboardMode.LETTERS) })
        bottom.addView(key("C", bg = p.specialKeyColor) { expression = ""; show() })
        // الحذف: ضغطة تمسح رقماً، والضغط المطول يمسح الكل، وبعد الإرسال يمسح ما أُرسل
        val delete = key("⌫", bg = p.specialKeyColor, onHold = {
            if (expression.isEmpty()) {
                repeat(lastSent.length) { actions.onDelete() }
                lastSent = ""
            }
            expression = ""
            show()
        }) {
            if (expression.isEmpty()) actions.onDelete() else expression = expression.dropLast(1)
            show()
        }
        bottom.addView(delete)
        bottom.addView(key("=", bg = p.accentColor, fg = Color.WHITE) { result()?.let { expression = it }; show() })
        bottom.addView(key("إرسال العملية", weight = 1.8f, bg = p.accentColor, fg = Color.WHITE) {
            result()?.let { send("$expression=$it") }
        })
        bottom.addView(key("إرسال الناتج", weight = 1.8f, bg = p.accentColor, fg = Color.WHITE) {
            val value = result() ?: expression
            if (value.isNotEmpty()) send(value)
        })
        root.addView(bottom)
    }

    // زر إيموجي: يستعمل خط الإيموجي المضاف إن وُجد
    private fun emojiKey(e: String, vars: List<String>?, tap: () -> Unit): FrameLayout {
        val button = key(e, bg = p.backgroundColor, height = maxOf(h + dp(6), dp(54)), vars = vars, soft = true, tap = tap)
        // كل الإيموجي بحجم واحد كبير، حتى المركبة منها
        (button.getChildAt(0) as? TextView)?.textSize = 34f
        if (vars != null) {
            // مثلث صغير يدل على أن الإيموجي يقبل ألوان البشرة بالضغط المطول
            button.addView(TextView(context).apply {
                text = "◢"
                textSize = 8f
                setTextColor(p.subTextColor)
            }, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.RIGHT).apply { setMargins(0, 0, dp(5), dp(3)) })
        }
        emojiFont(button)
        return button
    }

    private fun emojiFont(button: View) {
        val font = EmojiFont.typeface(context) ?: return
        ((button as? FrameLayout)?.getChildAt(0) as? TextView)?.typeface = font
    }

    private fun emojis(root: LinearLayout) {
        val counts = context.getSharedPreferences("kb_freq", Context.MODE_PRIVATE)
        val frequent = counts.all.entries.sortedByDescending { it.value as? Int ?: 0 }.map { it.key }.take(40)
        val categories = EmojiData.categories

        val lines = mutableListOf<List<String>>()
        val jumps = mutableListOf<Pair<String, Int>>()
        fun section(icon: String, title: String, items: List<String>) {
            if (items.isEmpty()) return
            jumps.add(icon to lines.size)
            lines.add(listOf("\u0001$title (${items.size})"))
            lines.addAll(items.chunked(if (faces) 2 else 7))
        }
        if (faces) {
            section("☺", "وجوه نصية", KeyboardExtras.kaomoji)
        } else {
            section("🕘", "الأكثر استخداماً", frequent)
            categories.forEach { (icon, title, items) -> section(icon, title, items) }
        }
        val columns = if (faces) 2 else 7

        val tabs = row()
        listOf(false to "😀", true to "(✪‿✪)").forEach { (value, title) ->
            tabs.addView(key(title, bg = if (faces == value) p.specialKeyColor else p.backgroundColor, height = dp(38)) {
                faces = value
                actions.onRefresh()
            })
        }
        root.addView(tabs)

        val list = ListView(context).apply {
            divider = null
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setFriction(android.view.ViewConfiguration.getScrollFriction() * 0.6f)
            adapter = object : BaseAdapter() {
                override fun getCount() = lines.size
                override fun getItem(position: Int) = lines[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, old: View?, parent: ViewGroup): View {
                    val line = row()
                    val first = lines[position][0]
                    if (first.startsWith("\u0001")) {
                        line.addView(TextView(context).apply {
                            text = first.drop(1)
                            textSize = 14f
                            gravity = Gravity.RIGHT
                            setTextColor(p.accentColor)
                            setTypeface(typeface, Typeface.BOLD)
                            setPadding(dp(10), dp(10), dp(10), dp(4))
                        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        return line
                    }
                    lines[position].forEach { e ->
                        line.addView(emojiKey(e, if (faces) null else KeyboardExtras.tones(e)) {
                            if (!faces) counts.edit().putInt(e, counts.getInt(e, 0) + 1).apply()
                            actions.onCommitText(e)
                        })
                    }
                    repeat(columns - lines[position].size) { line.space(1f) }
                    return line
                }
            }
        }
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
            (h + dp(6)) * 3 + KeyboardPrefs.getTopBarHeightPx(context) - dp(44)))

        // الشريط السفلي: رجوع من اليسار، الأقسام بالمنتصف، وزر حذف أصغر من اليمين
        val bar = row()
        bar.addView(key(null, R.drawable.ic_back, fg = backTint, bg = p.specialKeyColor, height = dp(38)) {
            actions.onSwitchMode(KeyboardMode.LETTERS)
        }, LinearLayout.LayoutParams(dp(44), dp(38)))
        val strip = LinearLayout(context)
        jumps.forEach { (icon, index) ->
            strip.addView(key(icon, bg = p.backgroundColor, height = dp(38)) {
                list.smoothScrollToPositionFromTop(index, 0, 250)
            }.also { emojiFont(it) }, LinearLayout.LayoutParams(dp(40), dp(38)))
        }
        bar.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(strip)
        }, LinearLayout.LayoutParams(0, dp(38), 1f))
        bar.addView(deleteKey(1f), LinearLayout.LayoutParams(dp(40), dp(34)).apply { setMargins(dp(4), 0, dp(4), 0) })
        root.addView(bar)
    }

    private fun decorPanel(root: LinearLayout) {
        val list = column()
        decorList = list
        root.addView(ScrollView(context).apply { addView(list) },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)))
    }

    fun setDecor(text: String) {
        val list = decorList ?: return
        list.removeAllViews()
        val styles = KeyboardExtras.decorate(text)
        if (styles.isEmpty()) {
            list.addView(card("اكتب نصاً لتظهر الزخارف", p.backgroundColor, p.subTextColor) {})
        }
        styles.forEach { styled ->
            list.addView(card(styled, p.keyColor, p.textColor) { actions.onApplyDecor(styled) }.apply {
                gravity = Gravity.CENTER
            })
        }
    }

    fun setTranslation(text: String) {
        translation?.text = text
    }

    fun setSuggestions(words: List<String>, emojis: List<String>, clip: String?) {
        if (!::top.isInitialized) return
        val signature = words.joinToString(",") + "|" + emojis.joinToString(",") + "|" + clip
        if (signature == lastSuggestionKey) return
        lastSuggestionKey = signature
        top.removeAllViews()
        if (words.isEmpty() && emojis.isEmpty() && clip == null) {
            top.addView(topBar(currentMode))
            return
        }
        val height = KeyboardPrefs.getTopBarHeightPx(context)
        val line = row()
        line.addView(key(null, R.drawable.ic_emoji, bg = p.backgroundColor, height = height) {
            actions.onSwitchMode(KeyboardMode.EMOJI)
        }, LinearLayout.LayoutParams(dp(44), height))
        val strip = LinearLayout(context).apply {
            gravity = if (arabic) Gravity.RIGHT else Gravity.LEFT
        }
        fun chip(value: String, bold: Boolean, tap: () -> Unit) = TextView(context).apply {
            text = value
            textSize = 19f
            gravity = Gravity.CENTER
            minWidth = dp(72)
            setPadding(dp(16), 0, dp(16), 0)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setTextColor(p.textColor)
            background = keyBackground(p.backgroundColor)
            setOnClickListener { actions.onVibrate(); tap() }
        }
        val chips = words.mapIndexed { i, w -> chip(w, i == 0) { actions.onPickSuggestion(w) } }.toMutableList()
        chips.addAll(minOf(1, chips.size), emojis.map { e ->
            chip(e, false) { actions.onPickEmoji(e) }.also { c ->
                c.textSize = 24f
                EmojiFont.typeface(context)?.let { c.typeface = it }
            }
        })
        if (clip != null) {
            chips.add(0, chip("📋 " + clip.replace('\n', ' ').take(24), true) { actions.onPasteClip() })
        }
        if (arabic) chips.reverse()
        chips.forEach { strip.addView(it, LinearLayout.LayoutParams(-2, height)) }
        // سحب يمين ويسار لرؤية باقي الاقتراحات
        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = true
            addView(strip)
        }
        line.addView(scroll, LinearLayout.LayoutParams(0, height, 1f))
        // زر الإغلاق في الطرف الثاني يرجع الشريط العلوي
        line.addView(key("✕", bg = p.backgroundColor, fg = p.subTextColor, height = height) {
            actions.onDismissSuggestions()
        }, LinearLayout.LayoutParams(dp(44), height))
        if (arabic) scroll.post { scroll.fullScroll(View.FOCUS_RIGHT) }
        top.addView(line)
    }

    private fun editPanel(root: LinearLayout) {
        val tabs = row()
        listOf("تحرير", "أدوات النص").forEachIndexed { i, title ->
            tabs.addView(key(title, bg = if (editTab == i) p.specialKeyColor else p.backgroundColor, height = dp(36)) {
                editTab = i
                actions.onRefresh()
            })
        }
        root.addView(tabs)
        val grid = if (editTab == 0) listOf(
            listOf("تحديد الكل" to "selectAll", "نسخ" to "copy", "قص" to "cut"),
            listOf("لصق" to "paste", "تراجع" to "undo", "إعادة" to "redo"),
            listOf("حذف كلمة" to "delWord", "بداية السطر" to "home", "نهاية السطر" to "end")
        ) else listOf(
            listOf("حذف التشكيل" to "tashkeel", "حذف التطويل" to "tatweel", "عكس النص" to "reverse"),
            listOf("عدّاد الأحرف" to "count", "مسافات زائدة" to "spaces", "تبديل الأرقام" to "digits"),
            listOf("ABC كبيرة" to "upper", "abc صغيرة" to "lower", "Aa عنوان" to "title")
        )
        val rowHeight = (h * 0.85f).toInt()
        grid.forEach { cells ->
            val line = row()
            cells.forEach { (title, op) ->
                line.addView(key(title, bg = p.keyColor, height = rowHeight) {
                    if (editTab == 0) actions.onEdit(op) else actions.onTextTool(op)
                })
            }
            root.addView(line)
        }
    }

    // لوحة إدخال الرمز
    private fun pinPad(root: LinearLayout, title: String, submit: (String) -> Unit) {
        val message = card(pinMessage.ifEmpty { title }, p.backgroundColor, p.subTextColor) {}
        message.gravity = Gravity.CENTER
        root.addView(message)
        fun dots() = if (pinBuffer.isEmpty()) "—" else "●".repeat(pinBuffer.length)
        val display = card(dots(), p.keyColor, p.textColor) {}
        display.textSize = 22f
        display.gravity = Gravity.CENTER
        root.addView(display)
        listOf("1 2 3", "4 5 6", "7 8 9", "⌫ 0 ✓").forEach { keys ->
            val line = row()
            keys.split(" ").forEach { k ->
                val digit = k.all { it.isDigit() }
                line.addView(key(k, bg = if (digit) p.keyColor else if (k == "✓") p.accentColor else p.specialKeyColor,
                    fg = if (k == "✓") Color.WHITE else p.textColor, height = dp(40)) {
                    when {
                        k == "⌫" -> pinBuffer = pinBuffer.dropLast(1)
                        k == "✓" -> submit(pinBuffer)
                        pinBuffer.length < 8 -> pinBuffer += k
                    }
                    display.text = dots()
                })
            }
            root.addView(line)
        }
    }

    private fun vaultPanel(root: LinearLayout) {
        if (!Vault.exists(context)) {
            pinPad(root, if (pinFirst == null) "اختر رمزاً من 4 إلى 8 أرقام لخزنة الحافظة" else "أعد إدخال الرمز للتأكيد") { entered ->
                val first = pinFirst
                pinBuffer = ""
                when {
                    entered.length < 4 -> pinMessage = "الرمز أقل من 4 أرقام"
                    first == null -> { pinFirst = entered; pinMessage = "" }
                    first == entered -> { Vault.create(context, entered); pinFirst = null; pinMessage = "" }
                    else -> { pinFirst = null; pinMessage = "الرمزان غير متطابقين، ابدأ من جديد" }
                }
                actions.onRefresh()
            }
            return
        }
        if (!Vault.isUnlocked()) {
            if (confirmReset) {
                root.addView(card("سيتم حذف كل محتوى الخزنة نهائياً لأن الرمز لا يمكن استرجاعه", p.backgroundColor, p.textColor) {})
                val line = row()
                line.addView(key("إلغاء", bg = p.specialKeyColor) { confirmReset = false; actions.onRefresh() })
                line.addView(key("حذف الخزنة", weight = 2f, bg = Color.parseColor("#D93025"), fg = Color.WHITE) {
                    Vault.reset(context)
                    confirmReset = false
                    pinMessage = ""
                    actions.onRefresh()
                })
                root.addView(line)
                return
            }
            pinPad(root, "أدخل الرمز لفتح الخزنة") { entered ->
                pinBuffer = ""
                pinMessage = if (Vault.unlock(context, entered)) "" else Vault.message()
                actions.onRefresh()
            }
            root.addView(key("نسيت الرمز؟", bg = p.backgroundColor, fg = p.subTextColor, height = dp(32)) {
                confirmReset = true
                actions.onRefresh()
            }, LinearLayout.LayoutParams(-1, dp(32)))
            return
        }
        val controls = row()
        controls.addView(key("قفل الآن", bg = p.specialKeyColor, height = dp(38)) {
            Vault.lock()
            actions.onRefresh()
        })
        controls.addView(key("إضافة آخر منسوخ", weight = 2f, bg = p.accentColor, fg = Color.WHITE, height = dp(38)) {
            ClipboardStore.getAll().firstOrNull()?.let { Vault.add(context, it) }
            actions.onRefresh()
        })
        root.addView(controls)
        val list = column().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val saved = Vault.items()
        saved.forEach { text ->
            val line = row()
            line.addView(TextView(context).apply {
                this.text = text
                textSize = 15f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.MIDDLE
                gravity = Gravity.CENTER
                setTextColor(p.textColor)
                setOnClickListener { actions.onVibrate(); actions.onCommitText(text) }
            }, LinearLayout.LayoutParams(0, dp(42), 1f))
            line.addView(key(null, R.drawable.ic_trash, bg = p.backgroundColor, fg = p.textColor, height = dp(40)) {
                Vault.remove(context, text)
                actions.onRefresh()
            }, LinearLayout.LayoutParams(dp(40), dp(40)))
            list.addView(line)
        }
        if (saved.isEmpty()) list.addView(card("الخزنة فارغة. انسخ نصاً واضغط إضافة آخر منسوخ", p.backgroundColor, p.subTextColor) {})
        root.addView(ScrollView(context).apply { addView(list) }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, (h + dp(6)) * 3 - dp(8)))
    }

    private fun clipboard(root: LinearLayout) {
        ClipboardStore.load(context)
        val tabs = row()
        val titles = listOf("الحافظة", "الجمل المستخدمة", "مزخرفة 🔥", "حب", "🔒")
        titles.indices.reversed().forEach { i ->
            val tab = column()
            tab.addView(key(titles[i], bg = p.backgroundColor, height = dp(38)) {
                clipTab = i
                menuFor = null
                pinBuffer = ""
                pinMessage = ""
                actions.onRefresh()
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)))
            tab.addView(View(context).apply {
                setBackgroundColor(if (clipTab == i) p.accentColor else Color.TRANSPARENT)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(3)))
            tabs.addView(tab, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,
                if (i == 1) 1.5f else 1f))
        }
        root.addView(tabs)
        if (clipTab == 4) {
            vaultPanel(root)
            return
        }

        val items = when (clipTab) {
            0 -> ClipboardStore.getAll()
            1 -> KeyboardPrefs.getPhrases(context)
            2 -> KeyboardExtras.decorated
            else -> KeyboardExtras.love
        }
        val list = column()
        fun small(line: LinearLayout, label: String?, icon: Int, tint: Int, tap: () -> Unit) {
            line.addView(key(label, icon, bg = p.backgroundColor, fg = tint, height = dp(40), tap = tap),
                LinearLayout.LayoutParams(dp(38), dp(40)))
        }
        items.forEach { text ->
            val line = row()
            if (clipTab < 2) {
                small(line, null, R.drawable.ic_more, p.textColor) {
                    menuFor = if (menuFor == text) null else text
                    actions.onRefresh()
                }
            }
            if (clipTab == 0) {
                small(line, null, R.drawable.ic_pin,
                    if (ClipboardStore.isPinned(text)) p.accentColor else p.subTextColor) {
                    ClipboardStore.togglePin(text)
                    actions.onRefresh()
                }
            }
            line.addView(TextView(context).apply {
                this.text = text
                textSize = 15f
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.MIDDLE
                gravity = Gravity.CENTER
                setTextColor(p.textColor)
                setOnClickListener {
                    actions.onVibrate()
                    actions.onCommitText(if (clipTab == 1) Templates.expand(text) else text)
                }
            }, LinearLayout.LayoutParams(0, dp(42), 1f))
            list.addView(line)
            if (menuFor == text && clipTab < 2) {
                val menu = row()
                menu.addView(key("حذف", bg = p.specialKeyColor, height = dp(36)) {
                    if (clipTab == 0) ClipboardStore.remove(text)
                    else KeyboardPrefs.setPhrases(context, KeyboardPrefs.getPhrases(context) - text)
                    actions.onRefresh()
                })
                if (clipTab == 0) {
                    menu.addView(key("نقل للخزنة", bg = p.specialKeyColor, height = dp(36)) {
                        if (Vault.isUnlocked()) {
                            Vault.add(context, text)
                            ClipboardStore.remove(text)
                        } else {
                            clipTab = 4
                        }
                        menuFor = null
                        actions.onRefresh()
                    })
                    menu.addView(key("حفظ كجملة", bg = p.specialKeyColor, height = dp(36)) {
                        KeyboardPrefs.setPhrases(context, KeyboardPrefs.getPhrases(context) + text)
                        menuFor = null
                        actions.onRefresh()
                    })
                }
                list.addView(menu)
            }
            list.addView(View(context).apply { setBackgroundColor(p.subTextColor); alpha = 0.3f },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1))
        }
        if (items.isEmpty()) {
            list.addView(card("لا يوجد شيء هنا بعد", p.backgroundColor, p.subTextColor) {})
        }
        root.addView(ScrollView(context).apply { addView(list) }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (h + dp(6)) * 3 + KeyboardPrefs.getTopBarHeightPx(context) - dp(41)))
    }

    // شريط الحافظة: حذف الكل، الضبط، القفل، إضافة، ثم الرجوع للكيبورد
    private fun clipboardBar(): LinearLayout = row().apply {
        fun icon(res: Int, tint: Int, tap: () -> Unit) {
            addView(key(null, res, bg = p.specialKeyColor, fg = tint, height = dp(40), tap = tap),
                LinearLayout.LayoutParams(dp(46), dp(40)).apply { setMargins(dp(3), 0, dp(3), 0) })
        }
        if (confirmClear) {
            addView(key("إلغاء", bg = p.specialKeyColor, height = dp(40)) {
                confirmClear = false
                actions.onRefresh()
            })
            addView(key("تأكيد حذف كل المنسوخ", weight = 2f, bg = Color.parseColor("#D93025"),
                fg = Color.WHITE, height = dp(40)) {
                confirmClear = false
                ClipboardStore.clear()
                actions.onRefresh()
            })
        } else {
            val locked = Vault.isUnlocked()
            icon(R.drawable.ic_trash, p.textColor) { confirmClear = true; actions.onRefresh() }
            icon(R.drawable.ic_settings, p.textColor) { actions.onOpenAppSettings() }
            icon(R.drawable.ic_lock, if (locked) p.accentColor else p.textColor) {
                clipTab = 4
                actions.onRefresh()
            }
            icon(R.drawable.ic_plus, p.textColor) { actions.onAddPhrase() }
            space(1f)
            icon(R.drawable.ic_keyboard, p.textColor) { actions.onSwitchMode(KeyboardMode.LETTERS) }
        }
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
        if (mode == KeyboardMode.LETTERS || mode == KeyboardMode.DECOR) {
            addView(key(if (arabic) "@؟!" else "@?!", bg = special) { actions.onSwitchMode(KeyboardMode.SYMBOLS) })
        } else {
            addView(key(null, R.drawable.ic_back, fg = backTint, bg = special) { actions.onSwitchMode(KeyboardMode.LETTERS) })
        }
        addView(key("123", bg = special, hint = "☺", onHold = { actions.onSwitchMode(KeyboardMode.EMOJI) }) {
            actions.onSwitchMode(KeyboardMode.NUMPAD)
        })
        val question = if (arabic) "؟" else "?"
        addView(key(comma, hint = question, preview = true, vars = KeyboardExtras.variants(comma)) { actions.onCommitText(comma) })
        addView(spaceKey())
        if (mode == KeyboardMode.CLIPBOARD) {
            addView(deleteKey(1f))
        } else {
            addView(key(".", hint = "!", preview = true, vars = KeyboardExtras.variants(".")) { actions.onCommitText(".") })
        }
        val enterIcon = if (actions.isSearchField()) R.drawable.ic_search else R.drawable.ic_enter
        addView(key(null, enterIcon, weight = 1.6f, bg = p.accentColor, fg = Color.WHITE) { actions.onEnter() }
            .also { Motion.shimmer(it, dp(KeyboardPrefs.getInt(context, "radius", 12)).toFloat()) })
    }

    private fun charKey(c: String) = key(c, preview = true, vars = KeyboardExtras.variants(c)) { actions.onCommitText(c) }

    private fun deleteKey(weight: Float): View =
        key(null, R.drawable.ic_delete, weight = weight, bg = p.specialKeyColor) {}
            .also { actions.onBindDeleteView(it) }

    // المسافة: ضغطة = فراغ، سحب = تبديل اللغة، ضغط مطول = المايك
    private fun spaceKey(): View {
        val style = KeyboardPrefs.getInt(context, "style", 0)
        val view = key(if (arabic && style > 0) "‹  زخرفة $style  ›" else null, R.drawable.ic_mic,
            weight = 4.2f, fg = p.accentColor, hint = if (arabic) "ع" else "En") {}
        if (!(arabic && style > 0)) Motion.breathe(view.getChildAt(0))
        var startX = 0f
        var held = false
        val hold = Runnable {
            held = true
            actions.onVibrate()
            actions.onVoice()
        }
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = e.x
                    held = false
                    press(v, true)
                    actions.onVibrate()
                    if (on("voice")) handler.postDelayed(hold, 450L)
                }
                MotionEvent.ACTION_MOVE -> if (Math.abs(e.x - startX) > dp(16)) handler.removeCallbacks(hold)
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(hold)
                    press(v, false)
                    if (!held) {
                        if (Math.abs(e.x - startX) > dp(36)) actions.onSwipeSpace(if (e.x > startX) 1 else -1)
                        else actions.onCommitText(" ")
                    }
                }
                MotionEvent.ACTION_CANCEL -> { handler.removeCallbacks(hold); press(v, false) }
            }
            true
        }
        return view
    }

    private fun keyboardBackground(): Drawable {
        val file = KeyboardPrefs.backgroundFile(context)
        // نقرأ الصورة مرة واحدة فقط حتى يبقى الكيبورد سريعاً
        if (file.lastModified() != cachedAt) {
            cachedAt = file.lastModified()
            cachedImage = if (file.exists()) BitmapFactory.decodeFile(file.path) else null
        }
        val bitmap = cachedImage
        if (bitmap != null) {
            // لا نسمح لحجم الصورة أن يكبّر الكيبورد
            // قص من المنتصف بدون تمطيط الصورة
            return object : Drawable() {
                private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
                override fun draw(canvas: Canvas) {
                    val scale = maxOf(bounds.width().toFloat() / bitmap.width,
                        bounds.height().toFloat() / bitmap.height)
                    val matrix = Matrix()
                    matrix.setScale(scale, scale)
                    matrix.postTranslate((bounds.width() - bitmap.width * scale) / 2,
                        (bounds.height() - bitmap.height * scale) / 2)
                    canvas.save()
                    canvas.clipRect(bounds)
                    canvas.drawBitmap(bitmap, matrix, paint)
                    canvas.drawColor(Color.argb(70, 0, 0, 0))
                    canvas.restore()
                }
                override fun setAlpha(alpha: Int) { paint.alpha = alpha }
                override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter }
                @Deprecated("Deprecated in Java")
                override fun getOpacity() = PixelFormat.OPAQUE
            }
        }
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(p.backgroundColor, p.backgroundEnd))
    }

    private fun keyBackground(color: Int): RippleDrawable {
        val radius = dp(KeyboardPrefs.getInt(context, "radius", 12)).toFloat()
        fun shape(fill: Int) = GradientDrawable().apply { setColor(fill); cornerRadius = radius }
        val flat = color == p.backgroundColor
        val layers = LayerDrawable(arrayOf(shape(if (flat) Color.TRANSPARENT else Color.argb(38, 0, 0, 0)),
            shape(if (flat) Color.TRANSPARENT else color)))
        layers.setLayerInset(1, 0, 0, 0, dp(1))
        return RippleDrawable(ColorStateList.valueOf(Color.argb(70, 128, 160, 200)), layers, shape(Color.WHITE))
    }

    private fun press(view: View, down: Boolean) {
        view.isPressed = down
        Motion.spring(view, down)
    }

    private fun key(
        label: String?,
        icon: Int = 0,
        weight: Float = 1f,
        bg: Int = p.keyColor,
        fg: Int = p.textColor,
        height: Int = h,
        hint: String? = null,
        preview: Boolean = false,
        vars: List<String>? = null,
        soft: Boolean = false,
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
                typeface = face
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
        var downX = 0f
        var downY = 0f
        var slid = false
        val holdTask = Runnable {
            held = true
            actions.onVibrate()
            if (vars != null) {
                actions.onHidePreview()
                actions.onShowVariants(frame, vars)
            }
            onHold?.invoke()
        }
        // المعاينة المكبرة تبقى ظاهرة طالما الإصبع على الزر
        frame.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    held = false
                    slid = false
                    downX = e.x
                    downY = e.y
                    press(v, true)
                    if (!soft) actions.onVibrate()
                    if (preview && label != null) actions.onShowPreview(v, label)
                    if (vars != null || onHold != null) handler.postDelayed(holdTask, 250L)
                }
                MotionEvent.ACTION_MOVE -> if (held && vars != null) {
                    if (Math.abs(e.x - downX) > dp(6) || Math.abs(e.y - downY) > dp(6)) slid = true
                    if (slid) actions.onMoveVariant(e.x, e.y)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdTask)
                    press(v, false)
                    val picked = if (held && vars != null) actions.onPickVariant() else null
                    actions.onHidePreview()
                    if (e.actionMasked == MotionEvent.ACTION_UP) {
                        if (!held) { if (soft) actions.onVibrate(); tap() } else if (picked != null) actions.onCommitText(picked)
                    }
                }
            }
            true
        }
        return frame
    }
}
