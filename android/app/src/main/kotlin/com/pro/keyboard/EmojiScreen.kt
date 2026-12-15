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

internal fun MainActivity.emojiPage(body: LinearLayout) {
    heading(body, "نوع الإيموجي")
    val type = card(body)
    type.addView(label("كلاسيكي أندرويد (خط جهازك)  ✓ نشط", BODY, sky, true).apply { gravity = Gravity.CENTER })
    type.addView(label("شكل الإيموجي يحدده خط الجهاز الذي يعرض الرسالة", SMALL, gray).apply {
        gravity = Gravity.CENTER
        setPadding(0, dp(6), 0, 0)
    })
    heading(body, "معاينة")
    val preview = card(body)
    (KeyboardExtras.emojiCategories.flatMap { it.second.split(" ").take(12) } +
        KeyboardExtras.extraEmojis.split(" ")).chunked(7).forEach { chunk ->
        val line = row()
        chunk.forEach { line.addView(label(it, 24f).apply { gravity = Gravity.CENTER }, weighted()) }
        preview.addView(line)
    }
}
