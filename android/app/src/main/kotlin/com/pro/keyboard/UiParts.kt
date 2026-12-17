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

// شعار التطبيق
internal fun MainActivity.logo(size: Int): ImageView {
    val view = ImageView(this)
    view.setImageResource(R.drawable.logo)
    view.layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    return view
}

// عنوان قسم
internal fun MainActivity.heading(body: LinearLayout, text: String) {
    body.addView(label(text, BODY, ink, true).apply { setPadding(dp(4), dp(6), dp(4), dp(10)) })
}

internal fun MainActivity.card(body: LinearLayout): LinearLayout =
    group(body).apply { setPadding(dp(10), dp(10), dp(10), dp(10)) }

internal fun MainActivity.slider(card: LinearLayout, title: String, key: String, default: Int) {
    val start = KeyboardPrefs.getInt(this, key, default)
    val caption = label("$title: $start%")
    caption.setPadding(dp(8), dp(10), dp(8), 0)
    card.addView(caption)
    val bar = SeekBar(this)
    bar.max = 100
    bar.progress = start
    bar.setPadding(dp(16), dp(12), dp(16), dp(16))
    bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
            caption.text = "$title: $value%"
            KeyboardPrefs.setInt(self, key, value)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) { if (key == "sound") KeySounds.play(self) }
    })
    card.addView(bar)
}

// معاينة مصغرة للوحة المفاتيح مع علامة الاختيار
internal fun MainActivity.layoutChoice(line: LinearLayout, title: String, rows: List<List<KeySpec>>,
                                       selected: Boolean, pick: () -> Unit) {
    val box = column()
    box.setPadding(dp(5), dp(8), dp(5), dp(8))
    box.background = box(Color.WHITE, 14).apply { setStroke(dp(if (selected) 3 else 1), if (selected) sky else pale) }
    rows.forEach { keys ->
        val r = row()
        r.layoutDirection = View.LAYOUT_DIRECTION_LTR
        keys.forEach { spec ->
            val key = label(spec.main, 9f)
            key.gravity = Gravity.CENTER
            key.background = box(pale, 3)
            r.addView(key, LinearLayout.LayoutParams(0, dp(22), 1f).apply { setMargins(1, 2, 1, 2) })
        }
        box.addView(r)
    }
    box.addView(label(if (selected) "◉ $title" else "○ $title", SMALL, if (selected) sky else ink).apply {
        gravity = Gravity.CENTER
        setPadding(0, dp(8), 0, 0)
    })
    box.setOnClickListener { pick(); render() }
    line.addView(box, weighted().apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
}
