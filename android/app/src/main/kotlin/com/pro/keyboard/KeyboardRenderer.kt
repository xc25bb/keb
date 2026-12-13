package com.pro.keyboard

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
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
    fun onKeyFeedback(view: View, previewLabel: String?)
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
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 2, 4, 6)

            addView(buildIconButton("⚙", palette.specialKeyColor, palette.textColor, 1f) {
                actions.onOpenAppSettings()
            })
            addView(buildIconButton("123", if (mode == KeyboardMode.SYMBOLS) palette.accentColor else palette.specialKeyColor,
                if (mode == KeyboardMode.SYMBOLS) Color.WHITE else palette.textColor, 1.1f) {
                val next = if (mode == KeyboardMode.SYMBOLS) KeyboardMode.LETTERS else KeyboardMode.SYMBOLS
                actions.onSwitchMode(next)
            })
            addView(buildIconButton("😀", if (mode == KeyboardMode.EMOJI) palette.accentColor else palette.specialKeyColor,
                if (mode == KeyboardMode.EMOJI) Color.WHITE else palette.textColor, 1.1f) {
                val next = if (mode == KeyboardMode.EMOJI) KeyboardMode.LETTERS else KeyboardMode.EMOJI
                actions.onSwitchMode(next)
            })
            addView(buildIconButton("📋${ClipboardStore.count()}", if (mode == KeyboardMode.CLIPBOARD) palette.accentColor else palette.specialKeyColor,
                if (mode == KeyboardMode.CLIPBOARD) Color.WHITE else palette.textColor, 1.3f) {
                val next = if (mode == KeyboardMode.CLIPBOARD) KeyboardMode.LETTERS else KeyboardMode.CLIPBOARD
                actions.onSwitchMode(next)
            })
            addView(buildIconButton("En", if (!isArabic && mode == KeyboardMode.LETTERS) palette.accentColor else palette.specialKeyColor,
                if (!isArabic && mode == KeyboardMode.LETTERS) Color.WHITE else palette.textColor, 1f) {
                if (isArabic) actions.onToggleLanguage()
                actions.onSwitchMode(KeyboardMode.LETTERS)
            })
            addView(buildIconButton("ع", if (isArabic && mode == KeyboardMode.LETTERS) palette.accentColor else palette.specialKeyColor,
                if (isArabic && mode == KeyboardMode.LETTERS) Color.WHITE else palette.textColor, 1f) {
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
                    heightPx = 76,
                    weight = 1f,
                    onClick = { actions.onCommitText(num) }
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

            if (rowIndex == rows.lastIndex) {
                rowLayout.addView(buildIconButton(
                    text = if (!isArabic && isShift) "⬆" else "⇧",
                    bgColor = palette.specialKeyColor,
                    textColor = palette.textColor,
                    weight = 1.3f,
                    onClick = { actions.onToggleShift() }
                ))
            }

            row.forEach { spec ->
                val label = if (!isArabic && isShift) spec.main.uppercase() else spec.main
                val secondary = spec.secondary
                rowLayout.addView(buildKeyButton(
                    mainText = label,
                    secondaryText = secondary,
                    bgColor = palette.keyColor,
                    textColor = palette.textColor,
                    subTextColor = palette.subTextColor,
                    heightPx = 114,
                    weight = spec.weight,
                    onClick = { actions.onCommitText(label) }
                ))
            }

            if (rowIndex == rows.lastIndex) {
                rowLayout.addView(buildIconButton(
                    text = "⌫",
                    bgColor = palette.specialKeyColor,
                    textColor = palette.textColor,
                    weight = 1.4f,
                    onClick = { actions.onDelete() }
                ))
            }

            grid.addView(rowLayout)
        }

        grid.addView(buildBottomControlRow(palette, isArabic))
        return grid
    }

    private fun buildBottomControlRow(palette: KeyboardThemePalette, isArabic: Boolean): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 0)

            addView(buildIconButton("@?!", palette.specialKeyColor, palette.textColor, 1.3f) {
                actions.onSwitchMode(KeyboardMode.SYMBOLS)
            })
            addView(buildIconButton("123", palette.specialKeyColor, palette.textColor, 1.2f) {
                actions.onSwitchMode(KeyboardMode.SYMBOLS)
            })
            addView(buildIconButton(if (isArabic) "،" else ",", palette.keyColor, palette.textColor, 1.1f) {
                actions.onCommitText(if (isArabic) "،" else ",")
            })
            addView(buildIconButton("◄", palette.keyColor, palette.textColor, 1.1f) {
                actions.onMoveCursor(-1)
            })
            addView(buildIconButton(if (isArabic) "مسافة" else "Space", palette.keyColor, palette.subTextColor, 3.6f) {
                actions.onCommitText(" ")
            })
            addView(buildIconButton("►", palette.keyColor, palette.textColor, 1.1f) {
                actions.onMoveCursor(1)
            })
            addView(buildIconButton(".", palette.keyColor, palette.textColor, 1.1f) {
                actions.onCommitText(".")
            })
            addView(buildIconButton("⏎", palette.accentColor, Color.WHITE, 1.5f) {
                actions.onNewLine()
            })
        }
    }

    private fun buildSymbolsGrid(palette: KeyboardThemePalette): LinearLayout {
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        KeyboardLayouts.symbolRows.forEach { row ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 3, 0, 3)
            }
            row.forEach { sym ->
                rowLayout.addView(buildIconButton(sym, palette.keyColor, palette.textColor, 1f) {
                    if (sym == "←") {
                        actions.onSwitchMode(KeyboardMode.LETTERS)
                    } else {
                        actions.onCommitText(sym)
                    }
                })
            }
            grid.addView(rowLayout)
        }

        grid.addView(buildBottomControlRow(palette, true))
        return grid
    }

    private fun buildEmojiGrid(palette: KeyboardThemePalette): LinearLayout {
        val wrapper = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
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
                row.addView(buildIconButton(emoji, palette.keyColor, Color.BLACK, 1f) {
                    actions.onCommitText(emoji)
                })
            }
            box.addView(row)
        }
        scroll.addView(box)
        wrapper.addView(scroll)
        wrapper.addView(buildBottomControlRow(palette, true))
        return wrapper
    }

    private fun buildClipboardList(palette: KeyboardThemePalette): LinearLayout {
        val wrapper = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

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
        wrapper.addView(buildBottomControlRow(palette, true))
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
        onClick: () -> Unit
    ): FrameLayout {
        val frame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, heightPx, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 12f
            }
            setOnClickListener { v ->
                actions.onKeyFeedback(v, mainText)
                onClick()
            }
        }

        if (secondaryText != null) {
            frame.addView(TextView(context).apply {
                text = secondaryText
                textSize = 9.5f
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
            textSize = if (heightPx < 90) 14f else 17f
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

    private fun buildIconButton(
        text: String,
        bgColor: Int,
        textColor: Int,
        weight: Float,
        onClick: () -> Unit
    ): Button {
        return Button(context).apply {
            this.text = text
            textSize = 13.5f
            isAllCaps = false
            setPadding(0, 0, 0, 0)
            setTextColor(textColor)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 12f
            }
            layoutParams = LinearLayout.LayoutParams(0, 106, weight).apply {
                setMargins(3, 0, 3, 0)
            }
            setOnClickListener { v ->
                actions.onKeyFeedback(v, text)
                onClick()
            }
        }
    }
}
