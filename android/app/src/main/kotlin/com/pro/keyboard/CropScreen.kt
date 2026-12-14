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

internal fun MainActivity.cropScreen(crop: CropView) {
    (crop.parent as? ViewGroup)?.removeView(crop)
    val content = column().apply {
        gravity = Gravity.CENTER
        setPadding(0, dp(24), 0, dp(24))
    }
    content.addView(label("ضبط صورة الخلفية", TITLE, ink, true).apply { gravity = Gravity.CENTER })
    content.addView(label("حرّك الصورة بإصبعك، وكبّرها بإصبعين", BODY, gray).apply {
        gravity = Gravity.CENTER
        setPadding(dp(16), dp(8), dp(16), dp(24))
    })
    // نفس قياس الكيبورد: الشريط العلوي + أربعة صفوف
    val height = KeyboardPrefs.getTopBarHeightPx(this) + KeyboardPrefs.getKeyHeightPx(this) * 4 + dp(38)
    content.addView(crop, LinearLayout.LayoutParams(-1, height))
    val buttons = column().apply { setPadding(dp(24), dp(24), dp(24), 0) }
    buttons.addView(pill("تطبيق", sky, Color.WHITE) {
        KeyboardPrefs.backgroundFile(this).outputStream().use {
            crop.result().compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        cropView = null
        toast("تم تطبيق الخلفية")
        render()
    }, wide())
    buttons.addView(pill("إلغاء", Color.WHITE, gray) {
        cropView = null
        render()
    }, wide())
    content.addView(buttons)
    screen(content)
}
