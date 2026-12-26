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
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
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
    private var pendingClip: String? = null
    private var dismissed = false
    private var lastSpace = 0L
    private var recognizer: SpeechRecognizer? = null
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
        KeySounds.load(this)
        ClipboardStore.load(this)
        renderer = KeyboardRenderer(this, this)
        deleteController = LongPressDeleteController(
            onSingleDelete = { onDelete() },
            onFeedback = { onVibrate() }
        )

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.addPrimaryClipChangedListener {
            val sensitive = Build.VERSION.SDK_INT >= 24 && clipboard.primaryClipDescription?.extras
                ?.getBoolean("android.content.extra.IS_SENSITIVE") == true
            if (KeyboardPrefs.isClipboardEnabled(this) && !sensitive && !KeyboardPrefs.flag(this, "incognito", false)) {
                clipboard.primaryClip?.getItemAt(0)?.text?.toString()?.trim()?.let {
                    if (it.isNotEmpty()) {
                        pendingClip = it
                        dismissed = false
                        if (::hostView.isInitialized) updateBars()
                    }
                }
                val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                if (!KeyboardPrefs.flag(this, "clipLock", false) && ClipboardStore.add(clipText) && mode == KeyboardMode.CLIPBOARD && ::hostView.isInitialized) {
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
        if (!restarting) dismissed = false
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
        recognizer?.destroy()
        recognizer = null
        Vault.lock()
        onHidePreview()
        deleteController.release()
        super.onFinishInputView(finishingInput)
    }

    private fun refresh() {
        onHidePreview()
        hostView.removeAllViews()
        // وضع اليد الواحدة: الكيبورد أضيق وملتصق بجهة واحدة
        val side = KeyboardPrefs.getInt(this, "oneHand", 0)
        val width = if (side == 0) FrameLayout.LayoutParams.MATCH_PARENT
            else (resources.displayMetrics.widthPixels * 0.86f).toInt()
        val gravity = when (side) { 1 -> Gravity.LEFT; 2 -> Gravity.RIGHT; else -> Gravity.NO_GRAVITY }
        hostView.addView(renderer.build(isArabic, isShift, mode, translateOn),
            FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT, gravity))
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

    private fun canLearn(): Boolean = !isPassword() && !KeyboardPrefs.flag(this, "incognito", false) &&
        ((currentInputEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) == 0

    private fun wordsBefore(): List<String> =
        lineBeforeCursor().split(' ', '.', '،', ',', '؟', '?', '!').filter { it.isNotEmpty() }

    private fun previousWord(): String {
        val words = wordsBefore()
        return (if (currentWord().isEmpty()) words.lastOrNull() else words.getOrNull(words.size - 2)) ?: ""
    }

    private fun learnCurrent() {
        // لا نتعلم الكلمات المزخرفة
        if (canLearn() && KeyboardPrefs.getInt(this, "style", 0) == 0) {
            Suggestions.learn(this, previousWord(), currentWord())
        }
    }

    private fun updateBars() {
        if (mode == KeyboardMode.DECOR) {
            renderer.setDecor(if (isPassword()) "" else lineBeforeCursor())
        } else if (mode == KeyboardMode.LETTERS) {
            if (isPassword() || dismissed) {
                renderer.setSuggestions(emptyList(), emptyList(), null)
            } else {
                val word = currentWord()
                val previous = previousWord()
                val result = if (KeyboardPrefs.flag(this, "calc")) Calculator.calculate(lineBeforeCursor()) else null
                val words = when {
                    result != null -> listOf("=$result")
                    fieldExtras().isNotEmpty() -> fieldExtras()
                    KeyboardPrefs.flag(this, "suggest") && KeyboardPrefs.getInt(this, "style", 0) == 0 ->
                        Suggestions.get(this, word, previous, isArabic).let { list ->
                            val extra = Suggestions.special(word)
                            if (extra.isEmpty()) list else list.take(1) + extra + list.drop(1)
                        }
                    else -> emptyList()
                }
                val emojis = if (KeyboardPrefs.flag(this, "emojiSuggest"))
                    Suggestions.emojis(this, word.ifEmpty { previous }) else emptyList()
                renderer.setSuggestions(words, emojis, pendingClip)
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

    private fun fieldExtras(): List<String> {
        val info = currentInputEditorInfo ?: return emptyList()
        if (info.inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return emptyList()
        return when (info.inputType and InputType.TYPE_MASK_VARIATION) {
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ->
                listOf("@", "@gmail.com", "@hotmail.com", "@outlook.com", "_", "-", ".com")
            InputType.TYPE_TEXT_VARIATION_URI -> listOf("www.", ".com", ".net", ".org", ".edu", "/")
            else -> emptyList()
        }
    }

    override fun onVoice() {
        if (isPassword()) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            startActivity(Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra("mic", true))
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            voiceMessage("الإدخال الصوتي غير متوفر على هذا الجهاز")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = voiceMessage("تحدث الآن…")
                override fun onResults(results: Bundle?) {
                    val said = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    said?.firstOrNull()?.let { currentInputConnection?.commitText("$it ", 1) }
                }
                override fun onError(error: Int) = voiceMessage("لم أسمعك، حاول مرة أخرى")
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) "ar" else "en-US"))
        }
    }

    private fun voiceMessage(text: String) {
        android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_SHORT).show()
    }

    override fun onPickEmoji(emoji: String) {
        val space = if (currentWord().isEmpty()) "" else " "
        val typedWord = currentWord().ifEmpty { previousWord() }
        if (typedWord.isNotEmpty() && canLearn()) Suggestions.learnEmoji(this, typedWord, emoji)
        learnCurrent()
        currentInputConnection?.commitText("$space$emoji ", 1)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!::hostView.isInitialized) return
        if (!isArabic && !isShift && mode == KeyboardMode.LETTERS && KeyboardPrefs.flag(this, "autoCaps", false)) {
            val before = currentInputConnection?.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.isEmpty() || before in listOf(". ", "! ", "? ")) {
                isShift = true
                refresh()
                return
            }
        }
        updateBars()
    }

    override fun onPickSuggestion(word: String) {
        if (word.startsWith("=") || word in fieldExtras()) {
            currentInputConnection?.commitText(word, 1)
            return
        }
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
        if (anchor.windowToken == null || !KeyboardPrefs.flag(this, "popup")) return
        val density = resources.displayMetrics.density
        val screen = resources.displayMetrics.widthPixels
        variantItems = items
        variantIndex = 0
        variantColumns = minOf(items.size, 7)
        val pad = (6 * density).toInt()
        val bigCells = items.any { it.codePointAt(0) > 0x2000 }
        variantCell = minOf(((if (bigCells) 50 else 40) * density).toInt(), (screen - pad * 2) / variantColumns)
        val rows = (items.size + variantColumns - 1) / variantColumns
        val palette = KeyboardPrefs.getPalette(this)
        val grid = GridLayout(this).apply {
            columnCount = variantColumns
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(solid(palette.specialKeyColor, palette.backgroundColor))
                cornerRadius = 14 * density
                setStroke(maxOf(1, density.toInt()), palette.accentColor)
            }
            elevation = 8 * density
        }
        variantViews = items.map { item ->
            TextView(this).apply {
                text = item
                val isEmoji = item.codePointAt(0) > 0x2000
                textSize = if (isEmoji) 30f else 19f
                if (isEmoji) EmojiFont.typeface(this@ProKeyboardService)?.let { typeface = it }
                gravity = Gravity.CENTER
                setTextColor(palette.textColor)
                grid.addView(this, ViewGroup.LayoutParams(variantCell, variantCell))
            }
        }
        val location = IntArray(2)
        anchor.getLocationInWindow(location)
        anchorX = location[0]
        anchorY = location[1]
        val width = variantColumns * variantCell + pad * 2
        val tall = rows * variantCell + pad * 2
        variantLeft = (anchorX + (anchor.width - width) / 2).coerceIn(0, maxOf(0, screen - width))
        variantTop = anchorY - tall - (4 * density).toInt()
        previewPopup = PopupWindow(grid, width, tall, false).apply {
            isTouchable = false
            isClippingEnabled = false
            runCatching { showAtLocation(anchor, Gravity.NO_GRAVITY, variantLeft, variantTop) }
        }
        highlight()
    }

    private fun highlight() {
        val palette = KeyboardPrefs.getPalette(this)
        variantViews.forEachIndexed { i, view ->
            view.background = if (i != variantIndex) null else GradientDrawable().apply {
                setColor(palette.accentColor)
                cornerRadius = 10 * resources.displayMetrics.density
            }
            view.setTextColor(if (i == variantIndex) Color.WHITE else palette.textColor)
        }
    }

    override fun onMoveVariant(x: Float, y: Float) {
        if (variantItems.isEmpty()) return
        val rows = (variantItems.size + variantColumns - 1) / variantColumns
        val pad = (6 * resources.displayMetrics.density).toInt()
        val column = ((anchorX + x - variantLeft - pad) / variantCell).toInt().coerceIn(0, variantColumns - 1)
        val row = ((anchorY + y - variantTop - pad) / variantCell).toInt().coerceIn(0, rows - 1)
        val index = (row * variantColumns + column).coerceAtMost(variantItems.lastIndex)
        if (index != variantIndex) {
            variantIndex = index
            highlight()
        }
    }

    override fun onPickVariant(): String? = variantItems.getOrNull(variantIndex)

    override fun onBindDeleteView(deleteView: View) {
        deleteController.attach(deleteView)
    }

    override fun onCommitText(text: String) {
        if ((text == " " || text == "." || text == "،" || text == ",") ) {
            learnCurrent()
        }
        if (text == " " && !isPassword() && fieldExtras().isEmpty()) {
            val token = lineBeforeCursor().substringAfterLast(' ')
            Shortcuts.expand(this, token)?.let { full ->
                currentInputConnection?.deleteSurroundingText(token.length, 0)
                currentInputConnection?.commitText(Templates.expand(full), 1)
            }
        }
        val before = currentInputConnection?.getTextBeforeCursor(2, 0)?.toString() ?: ""
        val afterWord = before.length == 2 && before[1] == ' ' && before[0].isLetter()
        val now = System.currentTimeMillis()
        val style = KeyboardPrefs.getInt(this, "style", 0)
        var output = if (isArabic && style > 0 && !isPassword() && fieldExtras().isEmpty()) {
            LiveStyles.apply(style, text, currentInputConnection?.getTextBeforeCursor(6, 0)?.toString() ?: "")
        } else {
            text
        }
        if (afterWord && fieldExtras().isEmpty()) {
            if (text == " " && now - lastSpace < 500 && KeyboardPrefs.flag(this, "doubleSpace")) {
                currentInputConnection?.deleteSurroundingText(1, 0)
                output = ". "
            } else if (text in listOf(".", "،", ",", "؟", "?", "!") && KeyboardPrefs.flag(this, "autoSpace", false)) {
                currentInputConnection?.deleteSurroundingText(1, 0)
                output = "$text "
            }
        }
        lastSpace = if (text == " ") now else 0L
        output = matchBrackets(output)
        if (text == " ") dismissed = false
        currentInputConnection?.commitText(output, 1)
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

    override fun onMoveLine(delta: Int) {
        sendDownUpKeyEvents(if (delta < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN)
    }

    // السحب على المسافة: عربي، ثم زخرفة 1 إلى 5، ثم English
    override fun onSwipeSpace(delta: Int) {
        val state = if (!isArabic) 6 else KeyboardPrefs.getInt(this, "style", 0)
        val next = (state + delta + 7) % 7
        isArabic = next < 6
        KeyboardPrefs.setInt(this, "style", if (next in 1..5) next else 0)
        isShift = false
        mode = KeyboardMode.LETTERS
        refresh()
    }

    // في السطر العربي يعرض النظام الأقواس معكوسة، فنبدلها ليظهر ما ضغطته
    private fun matchBrackets(text: String): String {
        if (text.length != 1) return text
        val pairs = "()[]{}<>«»﴾﴿"
        val index = pairs.indexOf(text[0])
        if (index < 0) return text
        val strong = lineBeforeCursor().firstOrNull { it.isLetter() }
        val rightToLeft = if (strong == null) isArabic else strong in '\u0600'..'\u06FF'
        // ﴾﴿ لا ينعكسان تلقائياً
        if (!rightToLeft || text[0] == '﴾' || text[0] == '﴿') return text
        return pairs[index xor 1].toString()
    }

    private fun solid(color: Int, base: Int): Int =
        androidx.core.graphics.ColorUtils.compositeColors(color, base)

    override fun onPasteClip() {
        val clip = pendingClip ?: return
        pendingClip = null
        currentInputConnection?.commitText(clip, 1)
        updateBars()
    }

    override fun onDismissSuggestions() {
        dismissed = true
        pendingClip = null
        updateBars()
    }

    override fun onRefresh() {
        refresh()
    }

    // زر + يحفظ السطر المكتوب ضمن الجمل المستخدمة
    override fun onAddPhrase() {
        val line = lineBeforeCursor().trim()
        if (line.isEmpty() || isPassword()) {
            voiceMessage("اكتب الجملة أولاً ثم اضغط +")
            return
        }
        KeyboardPrefs.setPhrases(this, KeyboardPrefs.getPhrases(this) + line)
        voiceMessage("تم حفظ الجملة")
        refresh()
    }

    // يضع وصف التطبيق ورابطه في خانة الكتابة جاهزاً للإرسال
    override fun onShareApp() {
        if (isPassword()) return
        val link = Links.APP_LINK
        val text = "جرّب كيبورد الذهبي ⌨️✨\nكيبورد عربي سريع وأنيق بالزخرفة والترجمة والحاسبة والإيموجي." +
            (if (link.isNotEmpty()) "\n$link" else "")
        currentInputConnection?.commitText(text, 1)
        if (link.isEmpty()) voiceMessage("ضع رابط التطبيق في ملف Links.kt")
    }

    private fun ctrlKey(code: Int, shift: Boolean) {
        val meta = KeyEvent.META_CTRL_ON or (if (shift) KeyEvent.META_SHIFT_ON else 0)
        val now = android.os.SystemClock.uptimeMillis()
        currentInputConnection?.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0, meta))
        currentInputConnection?.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0, meta))
    }

    override fun onEdit(action: String) {
        val connection = currentInputConnection ?: return
        when (action) {
            "selectAll" -> connection.performContextMenuAction(android.R.id.selectAll)
            "copy" -> connection.performContextMenuAction(android.R.id.copy)
            "cut" -> connection.performContextMenuAction(android.R.id.cut)
            "paste" -> connection.performContextMenuAction(android.R.id.paste)
            "undo" -> ctrlKey(KeyEvent.KEYCODE_Z, false)
            "redo" -> ctrlKey(KeyEvent.KEYCODE_Z, true)
            "home" -> sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_HOME)
            "end" -> sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_END)
            "delWord" -> {
                val line = lineBeforeCursor()
                val trimmed = line.trimEnd()
                val word = trimmed.takeLastWhile { !it.isWhitespace() }
                connection.deleteSurroundingText(line.length - trimmed.length + word.length, 0)
            }
        }
    }

    // أدوات النص تعمل على النص المحدد، وإن لم يوجد فعلى السطر الحالي
    override fun onTextTool(op: String) {
        val connection = currentInputConnection ?: return
        if (isPassword()) return
        val selected = connection.getSelectedText(0)?.toString()
        val hasSelection = !selected.isNullOrEmpty()
        val source = if (hasSelection) selected!! else lineBeforeCursor()
        if (source.isEmpty()) {
            voiceMessage("اكتب نصاً أو حدده أولاً")
            return
        }
        if (op == "count") {
            val words = source.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
            voiceMessage("${source.length} حرف، $words كلمة، المتبقي من 280: ${280 - source.length}")
            return
        }
        val result = when (op) {
            "tashkeel" -> source.replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
            "tatweel" -> source.replace("ـ", "")
            "reverse" -> StringBuilder(source).reverse().toString()
            "upper" -> source.uppercase()
            "lower" -> source.lowercase()
            "title" -> source.split(" ").joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
            "spaces" -> source.replace(Regex("[ \\t]+"), " ").trim()
            "digits" -> if (source.any { it in '0'..'9' }) {
                source.map { if (it in '0'..'9') "٠١٢٣٤٥٦٧٨٩"[it - '0'] else it }.joinToString("")
            } else {
                source.map { val i = "٠١٢٣٤٥٦٧٨٩".indexOf(it); if (i >= 0) '0' + i else it }.joinToString("")
            }
            else -> source
        }
        if (!hasSelection) connection.deleteSurroundingText(source.length, 0)
        connection.commitText(result, 1)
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
        KeySounds.play(this)
        if (!KeyboardPrefs.isVibrateEnabled(this)) return
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        val strength = KeyboardPrefs.getInt(this, "vibeStrength", 50).coerceIn(0, 100)
        if (strength == 0) return
        // مدة قصيرة تزيد قليلاً مع القوة حتى لا يتحول الاهتزاز إلى طنين
        val duration = 8L + strength * 18L / 100
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, (strength * 254 / 100 + 1).coerceAtMost(255)))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(duration)
        }
    }

    override fun onShowPreview(anchor: View, label: String) {
        onHidePreview()
        if (anchor.windowToken == null) return
        val density = resources.displayMetrics.density
        val zoom = 0.6f + KeyboardPrefs.getInt(this, "popupSize", 50) / 125f
        val width = maxOf((anchor.width * 1.3f * zoom).toInt(), (46 * density * zoom).toInt())
        val height = (56 * density * zoom).toInt()
        val palette = KeyboardPrefs.getPalette(this)
        val bubble = TextView(this).apply {
            text = label
            textSize = 28f * zoom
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
            runCatching { showAsDropDown(anchor, (anchor.width - width) / 2, -(anchor.height + height)) }
        }
    }

    override fun onHidePreview() {
        previewPopup?.dismiss()
        previewPopup = null
        variantItems = emptyList()
        variantViews = emptyList()
    }
}
