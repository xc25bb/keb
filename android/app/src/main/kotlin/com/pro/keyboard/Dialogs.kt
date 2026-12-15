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

internal fun MainActivity.open(page: Int) {
    tab = 3
    inner = page
    scroll = null
    render()
}

internal fun MainActivity.listDialog(title: String, items: List<String>, save: (List<String>) -> Unit) {
    val input = EditText(this).apply { hint = "اكتب هنا للإضافة" }
    val content = column().apply { setPadding(dp(20), dp(8), dp(20), 0); addView(input) }
    val dialog = AlertDialog.Builder(this).setTitle(title)
        .setView(ScrollView(this).apply { addView(content) })
        .setPositiveButton("إضافة") { _, _ ->
            val value = input.text.toString().trim()
            if (value.isNotEmpty()) save(items + value)
        }.setNegativeButton("إغلاق", null).create()
    items.forEach { entry ->
        content.addView(pill("$entry   ✕", pale, ContextCompat.getColor(this, android.R.color.black)) {
            save(items - entry)
            dialog.dismiss()
        })
    }
    dialog.show()
}

internal fun MainActivity.tryKeyboard() {
    val input = EditText(this).apply { hint = "اكتب هنا..."; minLines = 3 }
    AlertDialog.Builder(this).setTitle("تجربة الكيبورد").setView(input)
        .setPositiveButton("تم", null).show()
    input.requestFocus()
}
