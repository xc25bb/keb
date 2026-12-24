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

internal fun MainActivity.languagesPage(body: LinearLayout) {
    fun flag(key: String) = KeyboardPrefs.flag(this, key, false)
    fun set(key: String, on: Boolean) = KeyboardPrefs.setInt(this, key, if (on) 1 else 0)

    heading(body, "لوحة المفاتيح العربية")
    val arabicLine = row()
    layoutChoice(arabicLine, "10 أحرف", KeyboardLayouts.arabicRows, !flag("arabic11")) { set("arabic11", false) }
    layoutChoice(arabicLine, "11 حرف", KeyboardLayouts.arabic11, flag("arabic11")) { set("arabic11", true) }
    card(body).addView(arabicLine)

    heading(body, "اللغة الثانية")
    val latinLine = row()
    layoutChoice(latinLine, "English", KeyboardLayouts.englishRows, !flag("azerty")) { set("azerty", false) }
    layoutChoice(latinLine, "Français", KeyboardLayouts.azerty, flag("azerty")) { set("azerty", true) }
    card(body).addView(latinLine)

    heading(body, "الأرقام والرموز")
    group(body).apply {
        toggle(R.drawable.ic_size, "صف الأرقام العلوي", "numRow", false)
        val arabicDigits = KeyboardPrefs.flag(self, "arDigits", false)
        choice(R.drawable.ic_keyboard, "شكل الأرقام", listOf("١٢٣", "123"), listOf(1, 0),
            if (arabicDigits) 1 else 0) { KeyboardPrefs.setInt(self, "arDigits", it) }
        toggle(R.drawable.ic_check, "رموز صغيرة على الأحرف", "hints")
        toggle(R.drawable.ic_decor, "صف التشكيل فوق الحروف", "tashkeel", false)
        choice(R.drawable.ic_keyboard, "خط المفاتيح", KeyboardPrefs.fontNames, KeyboardPrefs.fontNames.indices.toList(),
            KeyboardPrefs.getInt(self, "font", 0)) { KeyboardPrefs.setInt(self, "font", it) }
        choice(R.drawable.ic_left, "وضع اليد الواحدة", listOf("متوقف", "يمين", "يسار"), listOf(0, 2, 1),
            KeyboardPrefs.getInt(self, "oneHand", 0)) { KeyboardPrefs.setInt(self, "oneHand", it) }
    }
    heading(body, "التحكم")
    group(body).apply {
        toggle(R.drawable.ic_left, "مؤشر الكتابة (أربعة أسهم)", "arrows", false)
        toggle(R.drawable.ic_mic, "الإدخال الصوتي بالضغط على المسافة", "voice")
        item(R.drawable.ic_settings, "تخصيص الشريط العلوي") { open(3) }
    }
}
