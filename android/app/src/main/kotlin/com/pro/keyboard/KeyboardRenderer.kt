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

enum class KeyboardMode { LETTERS, SYMBOLS, SYMBOLS_MORE, NUMPAD, EMOJI, CLIPBOARD, DECOR, CALC }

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
    fun onPasteClip()
    fun onDismissSuggestions()
    fun onRefresh()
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
    private var expression = ""
    private var lastSent = ""
    private var confirmClear = false
    private var translating = false
    private var translation: TextView? = null
    private lateinit var top: FrameLayout
    private var currentMode = KeyboardMode.LETTERS
    private var decorList: LinearLayout? = null

    private fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()

    fun build(isArabic: Boolean, isShift: Boolean, mode: KeyboardMode, translate: Boolean): View {
        translating = translate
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
        top = FrameLayout(context)
        top.addView(topBar(mode))
        if (mode != KeyboardMode.CALC && mode != KeyboardMode.CLIPBOARD) root.addView(top)
        when (mode) {
            KeyboardMode.LETTERS, KeyboardMode.DECOR -> letters(root, isShift)
            KeyboardMode.SYMBOLS -> symbols(root, KeyboardLayouts.symbolRows, "=\\<", KeyboardMode.SYMBOLS_MORE)
            KeyboardMode.SYMBOLS_MORE -> symbols(root, KeyboardLayouts.moreRows, "#!?", KeyboardMode.SYMBOLS)
            KeyboardMode.NUMPAD -> numpad(root)
            KeyboardMode.EMOJI -> emojis(root)
            KeyboardMode.CLIPBOARD -> clipboard(root)
            KeyboardMode.CALC -> calculator(root)
        }
        if (mode == KeyboardMode.CLIPBOARD) {
            root.addView(clipboardBar())
        } else {
            confirmClear = false
            if (mode != KeyboardMode.NUMPAD && mode != KeyboardMode.CALC) root.addView(bottomRow(mode))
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
        if (KeyboardPrefs.flag(context, "arDigits")) "٠١٢٣٤٥٦٧٨٩"[n].toString() else n.toString()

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
                    fg = if (shift) Color.WHITE else p.textColor) { actions.onToggleShift() })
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
            val ordered = symbols.reversed().toMutableList()
            for (i in 0 until ordered.size - 1) {
                if (ordered[i] + ordered[i + 1] in listOf(")(", "][", "}{", "><", "»«")) {
                    ordered[i] = ordered[i + 1].also { ordered[i + 1] = ordered[i] }
                }
            }
            ordered.forEach { s ->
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
            key(null, R.drawable.ic_back, bg = special) { actions.onSwitchMode(KeyboardMode.LETTERS) },
            charKey(digit(0)),
            key("@?!", bg = special) { actions.onSwitchMode(KeyboardMode.SYMBOLS) })
        val end = part(1f)
        line(end, deleteKey(1f))
        line(end, key(if (on("arDigits")) "1234" else "١٢٣٤", bg = special) {
            KeyboardPrefs.setInt(context, "arDigits", if (on("arDigits")) 0 else 1)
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
        fun show() {
            val result = Calculator.calculate(expression)
            screen.text = if (expression.isEmpty()) "0" else
                expression + (if (result != null) "  =  $result" else "")
        }
        show()
        root.addView(screen)
        fun send(value: String) {
            actions.onCommitText(value)
            lastSent = value
            expression = ""
            show()
        }
        listOf("C % ⌫ ÷", "7 8 9 ×", "4 5 6 -", "1 2 3 +", "00 0 . =").forEach { keys ->
            val line = row()
            keys.split(" ").forEach { k ->
                val bg = when {
                    k == "=" -> p.accentColor
                    k.all { it.isDigit() || it == '.' } -> p.keyColor
                    else -> p.specialKeyColor
                }
                // الضغط المطول على الحذف يمسح كل شيء، وبعد الإرسال يمسح ما تم إرساله
                val hold: (() -> Unit)? = if (k != "⌫") null else ({
                    if (expression.isEmpty()) {
                        repeat(lastSent.length) { actions.onDelete() }
                        lastSent = ""
                    }
                    expression = ""
                    show()
                })
                line.addView(key(k, bg = bg, fg = if (k == "=") Color.WHITE else p.textColor, onHold = hold) {
                    when (k) {
                        "C" -> expression = ""
                        "⌫" -> if (expression.isEmpty()) actions.onDelete() else expression = expression.dropLast(1)
                        "=" -> Calculator.calculate(expression)?.let { expression = it }
                        else -> expression = (expression + k).takeLast(40)
                    }
                    show()
                })
            }
            root.addView(line)
        }
        val actionsRow = row()
        actionsRow.addView(key(null, R.drawable.ic_back, bg = p.specialKeyColor) {
            actions.onSwitchMode(KeyboardMode.LETTERS)
        })
        actionsRow.addView(key("إرسال العملية", weight = 2f, bg = p.accentColor, fg = Color.WHITE) {
            val result = Calculator.calculate(expression)
            if (result != null) send("$expression=$result")
        })
        actionsRow.addView(key("إرسال الناتج", weight = 2f, bg = p.accentColor, fg = Color.WHITE) {
            val value = Calculator.calculate(expression) ?: expression
            if (value.isNotEmpty()) send(value)
        })
        root.addView(actionsRow)
    }

    private fun emojis(root: LinearLayout) {
        val counts = context.getSharedPreferences("kb_freq", Context.MODE_PRIVATE)
        val all = (KeyboardExtras.emojiCategories + KeyboardExtras.moreEmojis)
            .flatMap { it.second.split(" ") }.distinct()
        val frequent = counts.all.entries.sortedByDescending { it.value as? Int ?: 0 }.map { it.key }.take(40)
        val pack = KeyboardExtras.packs.getOrElse(KeyboardPrefs.getInt(context, "pack", 0)) { KeyboardExtras.packs[0] }

        // كل صف إما عنوان (عنصر واحد يبدأ بـ #) أو ثمانية إيموجي
        val lines = mutableListOf<List<String>>()
        fun section(title: String, items: List<String>) {
            if (items.isEmpty()) return
            lines.add(listOf("#$title"))
            lines.addAll(items.chunked(8))
        }
        section("الأكثر استخداماً", frequent)
        section(pack.first, pack.second.split(" "))
        section("كل الإيموجي", all)

        // القائمة تنشئ الصفوف الظاهرة فقط حتى يبقى التمرير سريعاً
        val list = ListView(context).apply {
            divider = null
            isVerticalScrollBarEnabled = false
            adapter = object : BaseAdapter() {
                override fun getCount() = lines.size
                override fun getItem(position: Int) = lines[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, old: View?, parent: ViewGroup): View {
                    val items = lines[position]
                    val line = row()
                    if (items[0].startsWith("#")) {
                        line.addView(TextView(context).apply {
                            text = items[0].drop(1)
                            textSize = 13f
                            gravity = Gravity.RIGHT
                            setTextColor(p.subTextColor)
                            setPadding(dp(8), 0, dp(8), 0)
                        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    } else {
                        items.forEach { e ->
                            line.addView(key(e, bg = p.backgroundColor, vars = KeyboardExtras.tones(e)) {
                                counts.edit().putInt(e, counts.getInt(e, 0) + 1).apply()
                                actions.onCommitText(e)
                            })
                        }
                        repeat(8 - items.size) { line.space(1f) }
                    }
                    return line
                }
            }
        }
        val full = (h + dp(6)) * 3
        val board = LinearLayout(context)
        board.addView(list, LinearLayout.LayoutParams(0, full, 9f))
        // زر الحذف في نفس مكانه بالواجهة العربية: يمين الصف الثالث
        val side = column()
        repeat(2) { side.addView(View(context), LinearLayout.LayoutParams(1, h + dp(6))) }
        val last = row()
        last.addView(deleteKey(1f))
        side.addView(last)
        board.addView(side, LinearLayout.LayoutParams(0, full, 1.5f))
        root.addView(board)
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
        chips.addAll(minOf(1, chips.size), emojis.map { e -> chip(e, false) { actions.onPickEmoji(e) } })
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

    private fun clipboard(root: LinearLayout) {
        ClipboardStore.load(context)
        val list = column().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val clips = ClipboardStore.getAll()
        val phrases = KeyboardPrefs.getPhrases(context).filter { it !in clips }
        fun entry(text: String, pinned: Boolean?, delete: () -> Unit) {
            val line = row()
            line.addView(card(text, p.keyColor, p.textColor) { actions.onCommitText(text) },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            fun tool(icon: Int, tint: Int, tap: () -> Unit) {
                line.addView(key(null, icon, bg = p.specialKeyColor, fg = tint, height = dp(44)) { tap() },
                    LinearLayout.LayoutParams(dp(44), dp(44)).apply { setMargins(dp(3), 0, dp(3), 0) })
            }
            if (pinned != null) {
                tool(R.drawable.ic_pin, if (pinned) p.accentColor else p.subTextColor) {
                    ClipboardStore.togglePin(text)
                    actions.onRefresh()
                }
            }
            tool(R.drawable.ic_trash, p.textColor) {
                delete()
                actions.onRefresh()
            }
            list.addView(line)
        }
        clips.forEach { text -> entry(text, ClipboardStore.isPinned(text)) { ClipboardStore.remove(text) } }
        phrases.forEach { text ->
            entry(text, null) { KeyboardPrefs.setPhrases(context, KeyboardPrefs.getPhrases(context) - text) }
        }
        if (clips.isEmpty() && phrases.isEmpty()) {
            list.addView(card("الحافظة فارغة. انسخ أي نص وسيظهر هنا.", p.backgroundColor, p.subTextColor) {})
        }
        root.addView(ScrollView(context).apply { addView(list) }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            (h + dp(6)) * 3 + KeyboardPrefs.getTopBarHeightPx(context) + dp(6)))
    }

    // شريط الحافظة: رجوع، حذف الكل (مع تأكيد)، الضبط
    private fun clipboardBar(): LinearLayout = row().apply {
        if (confirmClear) {
            addView(key("إلغاء", weight = 1f, bg = p.specialKeyColor) {
                confirmClear = false
                actions.onRefresh()
            })
            addView(key("تأكيد حذف الكل", weight = 2f, bg = Color.parseColor("#D93025"), fg = Color.WHITE) {
                confirmClear = false
                ClipboardStore.clear()
                actions.onRefresh()
            })
        } else {
            addView(key(null, R.drawable.ic_back, bg = p.specialKeyColor) {
                actions.onSwitchMode(KeyboardMode.LETTERS)
            })
            addView(key(null, R.drawable.ic_trash, bg = p.specialKeyColor) {
                confirmClear = true
                actions.onRefresh()
            })
            addView(key(null, R.drawable.ic_settings, bg = p.specialKeyColor) { actions.onOpenAppSettings() })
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
            addView(key(null, R.drawable.ic_back, bg = special) { actions.onSwitchMode(KeyboardMode.LETTERS) })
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
        addView(key(null, enterIcon, weight = 1.6f, bg = p.accentColor, fg = Color.WHITE) { actions.onEnter() })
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
        val scale = if (down) 0.93f else 1f
        view.animate().scaleX(scale).scaleY(scale).setDuration(60).start()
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
                    actions.onVibrate()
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
                        if (!held) tap() else if (picked != null) actions.onCommitText(picked)
                    }
                }
            }
            true
        }
        return frame
    }
}
