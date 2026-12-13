package com.pro.keyboard

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

enum class KeyboardMode {
    LETTERS,
    SYMBOLS,
    EMOJI,
    CLIPBOARD
}

interface KeyboardActions {
    fun onCommitText(text: String)
    fun onDelete()
    fun onNewLine()
    fun onMoveCursor(delta: Int)
    fun onToggleLanguage()
    fun onToggleShift()
    fun onSwitchMode(mode: KeyboardMode)
    fun onOpenAppSettings()
    fun onClearClipboard()
    fun onKeyFeedback(view: View, previewLabel: String?, vibrateOnly: Boolean = false)
    fun onBindDeleteView(deleteView: View)
}

class KeyboardRenderer(
    private val context: Context,
    private val actions: KeyboardActions
) {

    fun build(
        isArabic: Boolean,
        isShift: Boolean,
        mode: KeyboardMode
    ): View {
        val palette = KeyboardPrefs.getPalette(context)

        val container = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setBackgroundColor(palette.backgroundColor)
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(6, 6, 6, 10)
        }

        root.addView(buildTopActionBar(palette, isArabic, mode))

        when (mode) {
            KeyboardMode.EMOJI -> root.addView(buildEmojiGrid(palette))
            KeyboardMode.SYMBOLS -> root.addView(buildSymbolsGrid(palette))
            KeyboardMode.CLIPBOARD -> root.addView(buildClipboardList(palette))
            KeyboardMode.LETTERS -> root.addView(buildLettersGrid(palette, isArabic, isShift))
        }

        container.addView(root)
        return container
    }

    private fun buildTopActionBar(
        palette: KeyboardThemePalette,
        isArabic: Boolean,
        mode: KeyboardMode
    ): LinearLayout {
        val h = KeyboardPrefs.getTopBarHeightPx(context)
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 2, 4, 6)

            addView(buildVectorButton(R.drawable.ic_settings, palette.specialKeyColor, palette.textColor, 1f, h) {
                actions.onOpenAppSettings()
            })
            addView(buildIconButton(
                "123",
                if (mode == KeyboardMode.SYMBOLS) palette.accentColor else palette.specialKeyColor,
                if (mode == KeyboardMode.SYMBOLS) Color.WHITE else palette.textColor,
                1.1f,
                h
            ) {
                actions.onSwitchMode(if (mode == KeyboardMode.SYMBOLS) KeyboardMode.LETTERS else KeyboardMode.SYMBOLS)
            })
            addView(buildVectorButton(R.drawable.ic_emoji,
                if (mode == KeyboardMode.EMOJI) palette.accentColor else palette.specialKeyColor,
                if (mode == KeyboardMode.EMOJI) Color.WHITE else palette.textColor,
                1.1f,
                h
            ) {
                actions.onSwitchMode(if (mode == KeyboardMode.EMOJI) KeyboardMode.LETTERS else KeyboardMode.EMOJI)
            })
            addView(buildVectorButton(R.drawable.ic_clipboard,
                if (mode == KeyboardMode.CLIPBOARD) palette.accentColor else palette.specialKeyColor,
                if (mode == KeyboardMode.CLIPBOARD) Color.WHITE else palette.textColor,
                1.3f,
                h
            ) {
                actions.onSwitchMode(if (mode == KeyboardMode.CLIPBOARD) KeyboardMode.LETTERS else KeyboardMode.CLIPBOARD)
            })
            addView(buildIconButton(
                "En",
                if (!isArabic && mode == KeyboardMode.LETTERS) palette.accentColor else palette.specialKeyColor,
                if (!isArabic && mode == KeyboardMode.LETTERS) Color.WHITE else palette.textColor,
                1f,
                h
            ) {
                if (isArabic) actions.onToggleLanguage()
                actions.onSwitchMode(KeyboardMode.LETTERS)
            })
            addView(buildIconButton(
                "ع",
                if (isArabic && mode == KeyboardMode.LETTERS) palette.accentColor else palette.specialKeyColor,
                if (isArabic && mode == KeyboardMode.LETTERS) Color.WHITE else palette.textColor,
                1f,
                h
            ) {
                if (!isArabic) actions.onToggleLanguage()
                actions.onSwitchMode(KeyboardMode.LETTERS)
            })
        }
    }

    private fun buildLettersGrid(
        palette: KeyboardThemePalette,
        isArabic: Boolean,
        isShift: Boolean
    ): LinearLayout {
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val keyHeight = KeyboardPrefs.getKeyHeightPx(context)

        if (KeyboardPrefs.isMiniNumbersEnabled(context)) {
            val numRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 2, 0, 3)
            }
            KeyboardLayouts.topMiniNumbers.forEach { num ->
                numRow.addView(buildKeyButton(
                    mainText = num,
                    secondaryText = null,
                    bgColor = palette.keyColor,
                    textColor = palette.textColor,
                    subTextColor = palette.subTextColor,
                    heightPx = (keyHeight * 0.68f).toInt(),
                    weight = 1f,
                    onTap = { actions.onCommitText(num) },
                    onLongPress = null
                ))
            }
            grid.addView(numRow)
        }

        val rows = if (isArabic) KeyboardLayouts.arabicRows else KeyboardLayouts.englishRows
        rows.forEachIndexed { rowIndex, row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 3, 0, 3)
            }

            if (!isArabic && rowIndex == rows.lastIndex) {
                rowLayout.addView(buildVectorButton(
                    icon = if (isShift) R.drawable.ic_caps else R.drawable.ic_shift,
                    bgColor = if (isShift) palette.accentColor else palette.specialKeyColor,
                    textColor = if (isShift) Color.WHITE else palette.textColor,
                    weight = 1.3f,
                    heightPx = keyHeight,
                    onClick = { actions.onToggleShift() }
                ))
            }

            row.forEach { spec ->
                val label = if (!isArabic && isShift) spec.main.uppercase() else spec.main
                val alt = spec.secondary
                rowLayout.addView(buildKeyButton(
                    mainText = label,
                    secondaryText = alt,
                    bgColor = palette.keyColor,
                    textColor = palette.textColor,
                    subTextColor = palette.subTextColor,
                    heightPx = keyHeight,
                    weight = spec.weight,
                    onTap = { actions.onCommitText(label) },
                    onLongPress = if (alt != null) {
                        { actions.onCommitText(alt) }
                    } else null
                ))
            }

            // زر المسح في جهة اليمين حسب الطلب
            if (rowIndex == rows.lastIndex) {
                val delBtn = buildVectorButton(
                    icon = R.drawable.ic_delete,
                    bgColor = palette.specialKeyColor,
                    textColor = palette.textColor,
                    weight = 1.4f,
                    heightPx = keyHeight,
                    onClick = { actions.onDelete() }
                )
                actions.onBindDeleteView(delBtn)
                rowLayout.addView(delBtn)
            }

            grid.addView(rowLayout)
        }

        grid.addView(buildBottomControlRow(palette, isArabic, keyHeight))
        return grid
    }

    // صف التحكم السفلي: 123 و @?! في اليسار، والأسهم والمسافة في الوسط، والإدخال/البحث في اليمين
    private fun buildBottomControlRow(
        palette: KeyboardThemePalette,
        isArabic: Boolean,
        keyHeight: Int
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 0)

            addView(buildIconButton("123", palette.specialKeyColor, palette.textColor, 1.2f, keyHeight) {
                actions.onSwitchMode(KeyboardMode.SYMBOLS)
            })
            addView(buildVectorButton(R.drawable.ic_emoji, palette.specialKeyColor, palette.textColor, 1.25f, keyHeight) {
                actions.onSwitchMode(KeyboardMode.EMOJI)
            })
            addView(buildIconButton(if (isArabic) "،" else ",", palette.keyColor, palette.textColor, 1.05f, keyHeight) {
                actions.onCommitText(if (isArabic) "،" else ",")
            })
            addView(buildVectorButton(R.drawable.ic_left, palette.keyColor, palette.textColor, 1.05f, keyHeight) {
                actions.onMoveCursor(-1)
            })
            addView(buildVectorButton(R.drawable.ic_space, palette.keyColor, palette.subTextColor, 3.3f, keyHeight) {
                actions.onCommitText(" ")
            })
            addView(buildVectorButton(R.drawable.ic_right, palette.keyColor, palette.textColor, 1.05f, keyHeight) {
                actions.onMoveCursor(1)
            })
            addView(buildIconButton(".", palette.keyColor, palette.textColor, 1.05f, keyHeight) {
                actions.onCommitText(".")
            })
            addView(buildVectorButton(R.drawable.ic_enter, palette.accentColor, Color.WHITE, 1.5f, keyHeight) {
                actions.onNewLine()
            })
        }
    }

    private fun buildSymbolsGrid(palette: KeyboardThemePalette): LinearLayout {
        val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val keyHeight = KeyboardPrefs.getKeyHeightPx(context)

        KeyboardLayouts.symbolRows.forEach { row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 3, 0, 3)
            }
            row.forEach { sym ->
                rowLayout.addView(buildIconButton(sym, palette.keyColor, palette.textColor, 1f, keyHeight) {
                    if (sym == "←") {
                        actions.onSwitchMode(KeyboardMode.LETTERS)
                    } else {
                        actions.onCommitText(sym)
                    }
                })
            }
            grid.addView(rowLayout)
        }

        grid.addView(buildBottomControlRow(palette, true, keyHeight))
        return grid
    }

    private fun buildEmojiGrid(palette: KeyboardThemePalette): LinearLayout {
        val wrapper = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val keyHeight = KeyboardPrefs.getKeyHeightPx(context)
        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 460)
        }
        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        KeyboardLayouts.emojis.chunked(6).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 3, 0, 3)
            }
            chunk.forEach { emoji ->
                row.addView(buildIconButton(emoji, palette.keyColor, Color.BLACK, 1f, keyHeight) {
                    actions.onCommitText(emoji)
                })
            }
            box.addView(row)
        }
        scroll.addView(box)
        wrapper.addView(scroll)
        wrapper.addView(buildBottomControlRow(palette, true, keyHeight))
        return wrapper
    }

    private fun buildClipboardList(palette: KeyboardThemePalette): LinearLayout {
        val wrapper = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val keyHeight = KeyboardPrefs.getKeyHeightPx(context)

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 2, 8, 6)
        }
        val title = TextView(context).apply {
            text = "سجل الحافظة"
            textSize = 14f
            setTextColor(palette.textColor)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val clearBtn = Button(context).apply {
            text = "مسح الكل"
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(palette.accentColor)
                cornerRadius = 14f
            }
            setOnClickListener { actions.onClearClipboard() }
        }
        header.addView(title)
        header.addView(clearBtn)
        wrapper.addView(header)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 420)
        }
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(6, 4, 6, 8)
        }

        val saved = ClipboardStore.getAll()
        if (saved.isEmpty()) {
            list.addView(TextView(context).apply {
                text = "لا توجد نصوص محفوظة بعد. انسخ أي نص وسيظهر هنا."
                textSize = 14f
                setTextColor(palette.subTextColor)
                gravity = Gravity.CENTER
                setPadding(16, 60, 16, 60)
            })
        } else {
            saved.forEach { item ->
                list.addView(Button(context).apply {
                    text = item
                    maxLines = 2
                    isAllCaps = false
                    gravity = Gravity.START or Gravity.CENTER_VERTICAL
                    setTextColor(palette.textColor)
                    setPadding(24, 16, 24, 16)
                    background = GradientDrawable().apply {
                        setColor(palette.keyColor)
                        cornerRadius = 14f
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { setMargins(0, 5, 0, 5) }
                    setOnClickListener { actions.onCommitText(item) }
                })
            }
        }

        scroll.addView(list)
        wrapper.addView(scroll)
        wrapper.addView(buildBottomControlRow(palette, true, keyHeight))
        return wrapper
    }

    private fun buildKeyButton(
        mainText: String,
        secondaryText: String?,
        bgColor: Int,
        textColor: Int,
        subTextColor: Int,
        heightPx: Int,
        weight: Float,
        onTap: () -> Unit,
        onLongPress: (() -> Unit)?
    ): FrameLayout {
        val mainSp = KeyboardPrefs.getKeyTextSizeSp(context)
        val subSp = KeyboardPrefs.getSubTextSizeSp(context)

        val frame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, heightPx, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            background = keyBackground(bgColor)
            setOnClickListener { v ->
                actions.onKeyFeedback(v, mainText, vibrateOnly = false)
                onTap()
            }
            if (onLongPress != null) {
                setOnLongClickListener { v ->
                    actions.onKeyFeedback(v, secondaryText ?: mainText, vibrateOnly = false)
                    onLongPress()
                    true
                }
            }
        }

        if (secondaryText != null) {
            frame.addView(TextView(context).apply {
                text = secondaryText
                textSize = subSp
                setTextColor(subTextColor)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END
                ).apply { setMargins(0, 4, 10, 0) }
            })
        }

        frame.addView(TextView(context).apply {
            text = mainText
            textSize = if (heightPx < 88) mainSp - 2f else mainSp
            setTextColor(textColor)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        })

        return frame
    }

    private fun keyBackground(color: Int): RippleDrawable = RippleDrawable(
        ColorStateList.valueOf(Color.argb(70, 128, 128, 160)),
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = 20f
        },
        null
    )

    private fun buildVectorButton(
        icon: Int,
        bgColor: Int,
        textColor: Int,
        weight: Float,
        heightPx: Int,
        onClick: () -> Unit
    ): FrameLayout = FrameLayout(context).apply {
        background = keyBackground(bgColor)
        isClickable = true
        layoutParams = LinearLayout.LayoutParams(0, heightPx, weight).apply {
            setMargins(3, 0, 3, 0)
        }
        val size = (heightPx * 0.52f).toInt()
        addView(ImageView(context).apply {
            setImageResource(icon)
            setColorFilter(textColor)
        }, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
        setOnClickListener { v ->
            actions.onKeyFeedback(v, null)
            onClick()
        }
    }

    private fun buildIconButton(
        text: String,
        bgColor: Int,
        textColor: Int,
        weight: Float,
        heightPx: Int,
        onClick: () -> Unit
    ): Button {
        val sp = (KeyboardPrefs.getKeyTextSizeSp(context) - 3.5f).coerceAtLeast(12f)
        return Button(context).apply {
            this.text = text
            textSize = sp
            isAllCaps = false
            setPadding(0, 0, 0, 0)
            setTextColor(textColor)
            background = keyBackground(bgColor)
            stateListAnimator = null
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            layoutParams = LinearLayout.LayoutParams(0, heightPx, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener { v ->
                actions.onKeyFeedback(v, text, vibrateOnly = false)
                onClick()
            }
        }
    }
}
