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
        hostView.addView(renderer.build(isArabic, isShift, mode))
    }

    override fun onBindDeleteView(deleteView: View) {
        deleteController.attach(deleteView)
    }

    override fun onCommitText(text: String) {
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
    }
}
