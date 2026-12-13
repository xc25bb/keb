package com.pro.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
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
            onFeedback = { vibrateOnly() }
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
        if (::hostView.isInitialized) {
            refresh()
        }
    }

    private fun refresh() {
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
        currentInputConnection?.deleteSurroundingText(1, 0)
    }

    override fun onNewLine() {
        val ic = currentInputConnection ?: return
        val sentAction = ic.performEditorAction(EditorInfo.IME_ACTION_SEARCH) ||
            ic.performEditorAction(EditorInfo.IME_ACTION_SEND) ||
            ic.performEditorAction(EditorInfo.IME_ACTION_GO)
        if (!sentAction) {
            ic.commitText("\n", 1)
        }
    }

    override fun onMoveCursor(delta: Int) {
        val ic = currentInputConnection ?: return
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        val currentPos = extracted?.selectionStart ?: return
        val target = (currentPos + delta).coerceAtLeast(0)
        ic.setSelection(target, target)
    }

    override fun onToggleLanguage() {
        isArabic = !isArabic
        isShift = false
        refresh()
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

    private fun vibrateOnly() {
        if (!KeyboardPrefs.isVibrateEnabled(this)) return
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(18)
        }
    }

    override fun onKeyFeedback(view: View, previewLabel: String?, vibrateOnly: Boolean) {
        vibrateOnly()
        if (vibrateOnly) return

        if (previewLabel != null && previewLabel.length <= 3) {
            val palette = KeyboardPrefs.getPalette(this)
            previewPopup?.dismiss()
            val bubble = TextView(this).apply {
                text = previewLabel
                textSize = 22f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(24, 14, 24, 14)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(palette.previewBubbleColor)
                    cornerRadius = 22f
                }
            }
            val popup = PopupWindow(bubble, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false)
            popup.showAsDropDown(view, 0, -140)
            previewPopup = popup
            view.postDelayed({ popup.dismiss() }, 140)
        }
    }
}
