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

internal fun MainActivity.screen(content: LinearLayout) {
    val view = ScrollView(this).apply {
        isFillViewport = true
        fitsSystemWindows = true
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setBackgroundColor(pale)
        addView(content)
    }
    setContentView(view)
    WindowInsetsControllerCompat(window, view).isAppearanceLightStatusBars = true
}

internal fun MainActivity.page(title: String, subtitle: String) = column().apply {
    gravity = Gravity.CENTER
    setPadding(dp(24), dp(24), dp(24), dp(24))
    addView(icon(R.drawable.ic_keyboard, sky, 88))
    addView(label(title, TITLE, ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(8)) })
    addView(label(subtitle, BODY, gray).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(24)) })
}

internal fun MainActivity.wide() = LinearLayout.LayoutParams(-1, dp(56)).apply { bottomMargin = dp(12) }

internal fun MainActivity.setupScreen(enabled: Boolean) {
    val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val content = page("أهلاً بك", "خطوتين بسيطتين لتشغيل الكيبورد")
    content.addView(pill(if (enabled) "١. تم التفعيل ✓" else "١. تفعيل الكيبورد",
        if (enabled) Color.WHITE else sky, if (enabled) gray else Color.WHITE) {
        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    }, wide())
    content.addView(pill("٢. اختيار الكيبورد", if (enabled) sky else Color.WHITE,
        if (enabled) Color.WHITE else gray) {
        if (enabled) manager.showInputMethodPicker() else toast("فعّل الكيبورد أولاً")
    }, wide())
    screen(content)
}

internal fun MainActivity.permissionsScreen() {
    val content = page("الأذونات والإعدادات", "اختر ما يناسبك، ويمكنك تغييره لاحقاً")
    val card = group(content)
    if (Build.VERSION.SDK_INT >= 33) {
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        card.item(R.drawable.ic_bell, "الإشعارات", if (granted) "مسموح ✓" else "سماح") {
            if (!granted) ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }
    }
    val sound = KeyboardPrefs.getInt(this, "sound", 40) > 0
    card.item(R.drawable.ic_bell, "صوت الكتابة", if (sound) "مفعل ✓" else "متوقف") {
        KeyboardPrefs.setInt(this, "sound", if (sound) 0 else 40)
        render()
    }
    val vibrate = KeyboardPrefs.isVibrateEnabled(this)
    card.item(R.drawable.ic_keyboard, "الاهتزاز", if (vibrate) "مفعل ✓" else "متوقف") {
        KeyboardPrefs.setVibrateEnabled(this, !vibrate)
        render()
    }
    card.item(R.drawable.ic_mic, "المايكروفون",
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED) "مسموح ✓" else "سماح") { requestMic() }
    content.addView(pill("متابعة", sky, Color.WHITE) {
        KeyboardPrefs.setInt(this, "onboarded", 1)
        render()
    }, wide())
    screen(content)
}
