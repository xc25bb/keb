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

internal fun MainActivity.soundPage(body: LinearLayout) {
    KeySounds.load(this)
    heading(body, "الصوت")
    group(body).apply {
        val type = KeyboardPrefs.getInt(self, "soundType", 0)
        choice(R.drawable.ic_bell, "نوع الصوت", KeySounds.names, KeySounds.names.indices.toList(), type) {
            KeyboardPrefs.setInt(self, "soundType", it)
            KeySounds.play(self)
        }
    }
    slider(card(body), "مستوى الصوت (0 = إيقاف)", "sound", 40)
    heading(body, "الاهتزاز")
    group(body).apply {
        val vibrate = KeyboardPrefs.isVibrateEnabled(self)
        item(R.drawable.ic_keyboard, "الاهتزاز عند الضغط", if (vibrate) "مفعل ●" else "متوقف ○") {
            KeyboardPrefs.setVibrateEnabled(self, !vibrate)
            render()
        }
    }
    slider(card(body), "قوة الاهتزاز", "vibeStrength", 50)
    heading(body, "النافذة المنبثقة")
    group(body).apply { toggle(R.drawable.ic_size, "تكبير الحرف عند الضغط", "popup") }
    slider(card(body), "حجم النافذة المنبثقة", "popupSize", 50)
}
