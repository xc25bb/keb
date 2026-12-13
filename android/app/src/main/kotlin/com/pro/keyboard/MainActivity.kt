package com.pro.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("kb_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 60)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val title = TextView(this).apply {
            text = "إعدادات كيبورد الاحتراف (Kotlin)"
            textSize = 22f
            setPadding(0, 0, 0, 32)
        }
        layout.addView(title)

        val enableBtn = Button(this).apply {
            text = "1. تفعيل الكيبورد من إعدادات النظام"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }
        layout.addView(enableBtn)

        val pickBtn = Button(this).apply {
            text = "2. اختيار الكيبورد كافتراضي"
            setOnClickListener {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        }
        layout.addView(pickBtn)

        val permBtn = Button(this).apply {
            text = "منح إذن الإشعارات"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ActivityCompat.requestPermissions(
                        this@MainActivity,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        101
                    )
                }
            }
        }
        layout.addView(permBtn)

        val themeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 24, 0, 24)
        }
        val themes = listOf("سماوي" to 0, "ليلي" to 1, "ذهبي" to 2)
        for ((label, code) in themes) {
            val btn = Button(this).apply {
                text = label
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    prefs.edit().putInt("theme", code).apply()
                }
            }
            themeRow.addView(btn)
        }
        layout.addView(themeRow)

        val vibSwitch = Switch(this).apply {
            text = "اهتزاز عند الضغط"
            isChecked = prefs.getBoolean("vibrate", true)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("vibrate", isChecked).apply()
            }
        }
        layout.addView(vibSwitch)

        val numSwitch = Switch(this).apply {
            text = "إظهار صف الأرقام"
            isChecked = prefs.getBoolean("numbers", true)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("numbers", isChecked).apply()
            }
        }
        layout.addView(numSwitch)

        val clipSwitch = Switch(this).apply {
            text = "حفظ الحافظة تلقائياً"
            isChecked = prefs.getBoolean("clipboard", true)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("clipboard", isChecked).apply()
            }
        }
        layout.addView(clipSwitch)

        scroll.addView(layout)
        setContentView(scroll)
    }
}
