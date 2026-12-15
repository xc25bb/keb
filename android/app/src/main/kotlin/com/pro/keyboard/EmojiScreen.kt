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
import android.widget.FrameLayout
import android.widget.ImageView
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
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
    val active = EmojiPacks.active(this)
    heading(body, "نوع الإيموجي")
    EmojiPacks.names.forEachIndexed { index, name ->
        val line = row().apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = ripple()
            setOnClickListener {
                KeyboardPrefs.setInt(self, "emojiPack", index)
                render()
            }
        }
        line.addView(label(name, BODY, ink, true), weighted())
        line.addView(label(if (index == active) "نشط ✓" else "تفعيل", SMALL, if (index == active) sky else gray, true))
        group(body).addView(line)
    }
    heading(body, "معاينة")
    val preview = card(body)
    "😀 😂 🥰 😍 😎 😭 😡 👍 🙏 ❤️".split(" ").chunked(5).forEach { chunk ->
        val line = row()
        chunk.forEach { e ->
            val cell = FrameLayout(this)
            val text = label(e, 30f).apply { gravity = Gravity.CENTER }
            cell.addView(text, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
            if (active != 0) {
                val image = ImageView(this)
                cell.addView(image, FrameLayout.LayoutParams(dp(40), dp(40), Gravity.CENTER))
                EmojiPacks.load(this, e) { bitmap ->
                    image.setImageBitmap(bitmap)
                    text.alpha = 0f
                }
            }
            line.addView(cell, LinearLayout.LayoutParams(0, dp(56), 1f))
        }
        preview.addView(line)
    }
    body.addView(label(
        "رسومات Twemoji بترخيص CC-BY 4.0. تُنزَّل أول مرة وتُحفظ على جهازك، وتحتاج إنترنت. " +
            "تغيّر شكل الإيموجي داخل الكيبورد فقط، أما الرسالة فيعرضها جهاز المستلم بخطه.",
        SMALL, gray).apply { setPadding(dp(6), dp(4), dp(6), dp(8)) })
}
