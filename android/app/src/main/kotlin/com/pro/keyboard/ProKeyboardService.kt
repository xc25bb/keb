package com.pro.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.text.InputType
import android.view.KeyEvent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.PopupWindow
import android.widget.TextView

class ProKeyboardService : InputMethodService(), KeyboardActions {

    private var isArabic = true
    private var isShift = false
    private var mode = KeyboardMode.LETTERS
    private lateinit var hostView: FrameLayout
    private lateinit var renderer: KeyboardRenderer
    private lateinit var deleteController: LongPressDeleteController
    private var previewPopup: PopupWindow? = null
    private var translateOn = false
    private var translatedFrom = ""
    private var translated: String? = null
    private val translateHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var translateTask: Runnable? = null
    private var variantViews: List<TextView> = emptyList()
    private var variantItems: List<String> = emptyList()
    private var variantIndex = 0
    private var variantColumns = 1
    private var variantCell = 1
    private var variantLeft = 0
    private var variantTop = 0
    private var anchorX = 0
    private var anchorY = 0

    override fun onCreate() {
        super.onCreate()
        renderer = KeyboardRenderer(this, this)
        deleteController = LongPressDeleteController(
            onSingleDelete = { onDelete() },
            onFeedback = { onVibrate() }
        )

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.addPrimaryClipChangedListener {
            if (KeyboardPrefs.isClipboardEnabled(this)) {
                val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (ClipboardStore.add(clipText) && mode == KeyboardMode.CLIPBOARD && ::hostView.isInitialized) {
                    refresh()
                }
            }
        }
    }

    override fun onDestroy() {
        deleteController.release()
        previewPopup?.dismiss()
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        hostView = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        refresh()
        return hostView
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (!restarting) translateOn = false
        val type = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        mode = if (type == InputType.TYPE_CLASS_NUMBER || type == InputType.TYPE_CLASS_PHONE) {
            KeyboardMode.NUMPAD
        } else {
            KeyboardMode.LETTERS
        }
        if (::hostView.isInitialized) {
            refresh()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        onHidePreview()
        deleteController.release()
        super.onFinishInputView(finishingInput)
    }

    private fun refresh() {
        onHidePreview()
        hostView.removeAllViews()
        hostView.addView(renderer.build(isArabic, isShift, mode, translateOn))
        updateBars()
    }

    private fun isPassword(): Boolean {
        val type = currentInputEditorInfo?.inputType ?: return false
        val variation = type and InputType.TYPE_MASK_VARIATION
        if (type and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_NUMBER) {
            return variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
    }

    private fun lineBeforeCursor(): String =
        currentInputConnection?.getTextBeforeCursor(120, 0)?.toString()?.substringAfterLast('\n') ?: ""

    private fun currentWord(): String = lineBeforeCursor().takeLastWhile { it.isLetter() || it in '\u064B'..'\u0652' }

    private fun canLearn(): Boolean = !isPassword() &&
        ((currentInputEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) == 0

    private fun wordsBefore(): List<String> =
        lineBeforeCursor().split(' ', '.', '،', ',', '؟', '?', '!').filter { it.isNotEmpty() }

    private fun previousWord(): String {
        val words = wordsBefore()
        return (if (currentWord().isEmpty()) words.lastOrNull() else words.getOrNull(words.size - 2)) ?: ""
    }

    private fun learnCurrent() {
        if (canLearn()) Suggestions.learn(this, previousWord(), currentWord())
    }

    private fun updateBars() {
        if (mode == KeyboardMode.DECOR) {
            renderer.setDecor(if (isPassword()) "" else lineBeforeCursor())
        } else if (mode == KeyboardMode.LETTERS) {
            if (isPassword()) {
                renderer.setSuggestions(emptyList(), emptyList())
            } else {
                val word = currentWord()
                val previous = previousWord()
                renderer.setSuggestions(Suggestions.get(this, word, previous, isArabic),
                    Suggestions.emojis(word.ifEmpty { previous }))
            }
        }
        if (translateOn) requestTranslation()
    }

    private fun requestTranslation() {
        translateTask?.let { translateHandler.removeCallbacks(it) }
        val line = lineBeforeCursor().trim()
        if (isPassword() || line.isEmpty()) {
            translated = null
            renderer.setTranslation("اكتب ليتم الترجمة")
            return
        }
        if (line == translatedFrom && translated != null) {
            renderer.setTranslation("$translated   ⏎ اضغط للإدراج")
            return
        }
        translated = null
        renderer.setTranslation("جارِ الترجمة…")
        // ننتظر توقف الكتابة قبل الإرسال حتى لا نستهلك الحد اليومي
        val task = Runnable {
            Translator.translate(line) { result ->
                if (translateOn && lineBeforeCursor().trim() == line) {
                    translatedFrom = line
                    translated = result
                    renderer.setTranslation(if (result == null) "تعذرت الترجمة، تأكد من الإنترنت"
                        else "$result   ⏎ اضغط للإدراج")
                }
            }
        }
        translateTask = task
        translateHandler.postDelayed(task, 900L)
    }

    override fun onToggleTranslate() {
        translateOn = !translateOn
        mode = KeyboardMode.LETTERS
        refresh()
    }

    override fun onApplyTranslation() {
        val result = translated ?: return
        val old = lineBeforeCursor()
        if (old.trim() != translatedFrom) return
        currentInputConnection?.deleteSurroundingText(old.length, 0)
        translateOn = false
        currentInputConnection?.commitText(result, 1)
        refresh()
    }

    override fun onPickEmoji(emoji: String) {
        val space = if (currentWord().isEmpty()) "" else " "
        learnCurrent()
        currentInputConnection?.commitText("$space$emoji ", 1)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (::hostView.isInitialized) updateBars()
    }

    override fun onPickSuggestion(word: String) {
        val typed = currentWord()
        val previous = previousWord()
        currentInputConnection?.deleteSurroundingText(typed.length, 0)
        currentInputConnection?.commitText("$word ", 1)
        if (canLearn()) Suggestions.learn(this, previous, word)
    }

    override fun onApplyDecor(styled: String) {
        val old = lineBeforeCursor()
        currentInputConnection?.deleteSurroundingText(old.length, 0)
        currentInputConnection?.commitText(styled, 1)
        onSwitchMode(KeyboardMode.LETTERS)
    }

    override fun onShowVariants(anchor: View, items: List<String>) {
        onHidePreview()
        if (anchor.windowToken == null) return
        val density = resources.displayMetrics.density
        val screen = resources.displayMetrics.widthPixels
        variantItems = items
        variantIndex = 0
        variantColumns = minOf(items.size, 7)
        variantCell = minOf((46 * density).toInt(), screen / variantColumns)
        val rows = (items.size + variantColumns - 1) / variantColumns
        val palette = KeyboardPrefs.getPalette(this)
        val grid = GridLayout(this).apply {
            columnCount = variantColumns
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(palette.specialKeyColor)
        }
        variantViews = items.map { item ->
            TextView(this).apply {
                text = item
                textSize = 22f
                gravity = Gravity.CENTER
                setTextColor(palette.textColor)
                grid.addView(this, ViewGroup.LayoutParams(variantCell, variantCell))
            }
        }
        val location = IntArray(2)
        anchor.getLocationInWindow(location)
        anchorX = location[0]
        anchorY = location[1]
        val width = variantColumns * variantCell
        variantLeft = (anchorX + (anchor.width - width) / 2).coerceIn(0, maxOf(0, screen - width))
        variantTop = anchorY - rows * variantCell - (6 * density).toInt()
        previewPopup = PopupWindow(grid, width, rows * variantCell, false).apply {
            isTouchable = false
            isClippingEnabled = false
            showAtLocation(anchor, Gravity.NO_GRAVITY, variantLeft, variantTop)
        }
        highlight()
    }

    private fun highlight() {
        val palette = KeyboardPrefs.getPalette(this)
        variantViews.forEachIndexed { i, view ->
            view.setBackgroundColor(if (i == variantIndex) palette.accentColor else Color.TRANSPARENT)
            view.setTextColor(if (i == variantIndex) Color.WHITE else palette.textColor)
        }
    }

    override fun onMoveVariant(x: Float, y: Float) {
        if (variantItems.isEmpty()) return
        val rows = (variantItems.size + variantColumns - 1) / variantColumns
        val column = ((anchorX + x - variantLeft) / variantCell).toInt().coerceIn(0, variantColumns - 1)
        val row = ((anchorY + y - variantTop) / variantCell).toInt().coerceIn(0, rows - 1)
        variantIndex = (row * variantColumns + column).coerceAtMost(variantItems.lastIndex)
        highlight()
    }

    override fun onPickVariant(): String? = variantItems.getOrNull(variantIndex)

    override fun onBindDeleteView(deleteView: View) {
        deleteController.attach(deleteView)
    }

    override fun onCommitText(text: String) {
        if ((text == " " || text == "." || text == "،" || text == ",") ) {
            learnCurrent()
        }
        currentInputConnection?.commitText(text, 1)
        if (!isArabic && isShift && mode == KeyboardMode.LETTERS) {
            isShift = false
            refresh()
        }
    }

    override fun onDelete() {
        // يحذف التحديد والإيموجي بشكل صحيح
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
    }

    private fun editorAction(): Int {
        val options = currentInputEditorInfo?.imeOptions ?: return EditorInfo.IME_ACTION_NONE
        if (options and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) return EditorInfo.IME_ACTION_NONE
        return options and EditorInfo.IME_MASK_ACTION
    }

    override fun isSearchField(): Boolean = editorAction() == EditorInfo.IME_ACTION_SEARCH

    override fun onEnter() {
        learnCurrent()
        val action = editorAction()
        if (action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        } else {
            currentInputConnection?.performEditorAction(action)
        }
    }

    override fun onMoveCursor(delta: Int) {
        sendDownUpKeyEvents(if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
    }

    override fun onSetArabic(arabic: Boolean) {
        isArabic = arabic
        isShift = false
        mode = KeyboardMode.LETTERS
        refresh()
    }

    override fun onPickKeyboard() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    override fun onToggleShift() {
        if (!isArabic) {
            isShift = !isShift
            refresh()
        }
    }

    override fun onSwitchMode(mode: KeyboardMode) {
        this.mode = mode
        refresh()
    }

    override fun onOpenAppSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun onClearClipboard() {
        ClipboardStore.clear()
        refresh()
    }

    override fun onVibrate() {
        val volume = KeyboardPrefs.getInt(this, "sound", 40)
        if (volume > 0) {
            (getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager)
                .playSoundEffect(android.media.AudioManager.FX_KEYPRESS_STANDARD, volume / 100f)
        }
        if (!KeyboardPrefs.isVibrateEnabled(this)) return
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(18)
        }
    }

    override fun onShowPreview(anchor: View, label: String) {
        onHidePreview()
        if (anchor.windowToken == null) return
        val density = resources.displayMetrics.density
        val width = maxOf((anchor.width * 1.6f).toInt(), (58 * density).toInt())
        val height = (72 * density).toInt()
        val palette = KeyboardPrefs.getPalette(this)
        val bubble = TextView(this).apply {
            text = label
            textSize = 36f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(palette.previewBubbleColor)
                cornerRadius = 10 * density
            }
        }
        previewPopup = PopupWindow(bubble, width, height, false).apply {
            isTouchable = false
            isClippingEnabled = false
            showAsDropDown(anchor, (anchor.width - width) / 2, -(anchor.height + height))
        }
    }

    override fun onHidePreview() {
        previewPopup?.dismiss()
        previewPopup = null
        variantItems = emptyList()
        variantViews = emptyList()
    }
}
