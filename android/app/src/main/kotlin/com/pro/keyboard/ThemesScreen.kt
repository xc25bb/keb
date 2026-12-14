package com.pro.keyboard

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat

internal fun MainActivity.themeCard(theme: KeyboardThemePalette): View {
    val selected = KeyboardPrefs.getThemeId(this) == theme.id
    val preview = column().apply {
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setPadding(dp(6), dp(10), dp(6), dp(8))
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(theme.backgroundColor, theme.backgroundEnd)).apply { cornerRadius = dp(14).toFloat() }
    }
    listOf("ضصقفغعهخ", "شسيبلات", "ظطذدزرو").forEach { letters ->
        val line = row().apply { gravity = Gravity.CENTER }
        letters.forEach { ch ->
            line.addView(label(ch.toString(), 11f, theme.textColor).apply {
                gravity = Gravity.CENTER
                background = box(theme.keyColor, 4)
            }, LinearLayout.LayoutParams(0, dp(24), 1f).apply { setMargins(dp(1), dp(2), dp(1), dp(2)) })
        }
        preview.addView(line)
    }
    return column().apply {
        setPadding(dp(4), dp(4), dp(4), dp(8))
        background = box(Color.WHITE, 16).apply { if (selected) setStroke(dp(3), sky) }
        addView(preview)
        addView(label(if (selected) "✓ ${theme.name}" else theme.name, SMALL, if (selected) sky else ink)
            .apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
        setOnClickListener {
            KeyboardPrefs.setThemeId(self, theme.id)
            KeyboardPrefs.backgroundFile(self).delete()
            render()
        }
    }
}

internal fun MainActivity.hueDialog() {
    val bar = SeekBar(this).apply {
        max = 359
        progress = KeyboardPrefs.getInt(self, "hue", 200)
        setPadding(dp(24), dp(24), dp(24), dp(24))
    }
    fun paint(hue: Int) {
        bar.thumb?.setTint(Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.8f, 0.9f)))
    }
    paint(bar.progress)
    bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) = paint(value)
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    })
    AlertDialog.Builder(this).setTitle("اختر اللون").setView(bar)
        .setPositiveButton("حفظ") { _, _ ->
            KeyboardPrefs.setInt(this, "hue", bar.progress)
            KeyboardPrefs.setThemeId(this, 100)
            KeyboardPrefs.backgroundFile(this).delete()
            render()
        }.setNegativeButton("إلغاء", null).show()
}


internal fun MainActivity.themesPage(body: LinearLayout) {
    val current = KeyboardPrefs.getPalette(this)
    heading(body, "الثيم الحالي: ${current.name}")
    val hero = card(body)
    hero.addView(themeCard(current))
    val tools = row()
    fun tool(res: Int, title: String, action: () -> Unit) {
        val item = column()
        item.setPadding(0, dp(14), 0, dp(8))
        val picture = icon(res, sky, 30)
        (picture.layoutParams as LinearLayout.LayoutParams).gravity = Gravity.CENTER_HORIZONTAL
        item.addView(picture)
        val caption = label(title, SMALL, gray)
        caption.gravity = Gravity.CENTER
        item.addView(caption, LinearLayout.LayoutParams(-1, -2))
        item.setOnClickListener { action() }
        tools.addView(item, weighted())
    }
    tool(R.drawable.ic_size, "صورة خلفية") { pickImage.launch("image/*") }
    tool(R.drawable.ic_palette, "لون مخصص") { hueDialog() }
    tool(R.drawable.ic_trash, "إزالة الصورة") {
        KeyboardPrefs.backgroundFile(this).delete()
        toast("تمت إزالة الصورة")
    }
    hero.addView(tools)
    val sections = listOf("فاتحة" to listOf(0, 8, 9, 6), "داكنة" to listOf(1, 2, 11, 7), "متدرجة" to listOf(3, 4, 5, 10))
    sections.forEach { (title, ids) ->
        heading(body, "ثيمات $title")
        ids.mapNotNull { id -> KeyboardPrefs.themes.firstOrNull { it.id == id } }.chunked(2).forEach { pair ->
            val line = row()
            pair.forEach { line.addView(themeCard(it), weighted().apply { setMargins(dp(5), dp(5), dp(5), dp(5)) }) }
            body.addView(line)
        }
    }
}
