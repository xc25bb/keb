package com.pro.keyboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F1F5F9"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 48)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        root.addView(TextView(this).apply {
            text = "الأشكال والثيمات"
            textSize = 24f
            setTextColor(Color.parseColor("#0F172A"))
            setPadding(0, 0, 0, 24)
        })

        // شريط التفعيل السريع للكيبورد
        val quickRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
        }
        quickRow.addView(makeActionButton("تفعيل الكيبورد", "#0288D1", 1f) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        quickRow.addView(makeActionButton("اختيار الكيبورد", "#1E88E5", 1f) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        })
        root.addView(quickRow)

        // قسم الثيمات المرئية
        val themeCardsRow1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 16)
        }
        themeCardsRow1.addView(makeThemeCard(
            title = "سماوي iOS",
            subtitle = "تصميم فاتح نظيف",
            bgHex = "#DCEBFA",
            keyHex = "#FFFFFF",
            accentHex = "#1E88E5",
            themeId = 0
        ))
        themeCardsRow1.addView(makeThemeCard(
            title = "أسود ذهبي",
            subtitle = "فخامة ذهبية داكنة",
            bgHex = "#1C1810",
            keyHex = "#2E2618",
            accentHex = "#D4AF37",
            themeId = 1
        ))
        root.addView(themeCardsRow1)

        val themeCardsRow2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
        }
        themeCardsRow2.addView(makeThemeCard(
            title = "أسود بسيط",
            subtitle = "داكن مريح للعين",
            bgHex = "#1E222B",
            keyHex = "#2D3340",
            accentHex = "#2196F3",
            themeId = 2
        ))
        themeCardsRow2.addView(makeThemeCard(
            title = "إذن الإشعارات",
            subtitle = "تفعيل التنبيهات",
            bgHex = "#E0F2FE",
            keyHex = "#FFFFFF",
            accentHex = "#0288D1",
            themeId = -1
        ))
        root.addView(themeCardsRow2)

        // إعدادات الكيبورد
        val settingsBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 20, 24, 20)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
            }
        }

        settingsBox.addView(Switch(this).apply {
            text = "إظهار الأرقام الصغيرة أعلى الحروف"
            isChecked = KeyboardPrefs.isMiniNumbersEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                KeyboardPrefs.setMiniNumbersEnabled(this@MainActivity, checked)
            }
        })

        settingsBox.addView(Switch(this).apply {
            text = "اهتزاز عند لمس الأزرار"
            isChecked = KeyboardPrefs.isVibrateEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                KeyboardPrefs.setVibrateEnabled(this@MainActivity, checked)
            }
        })

        settingsBox.addView(Switch(this).apply {
            text = "تفعيل الحافظة الذكية"
            isChecked = KeyboardPrefs.isClipboardEnabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                KeyboardPrefs.setClipboardEnabled(this@MainActivity, checked)
            }
        })

        root.addView(settingsBox)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun makeActionButton(label: String, colorHex: String, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 13f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(colorHex))
                cornerRadius = 20f
            }
            layoutParams = LinearLayout.LayoutParams(0, 120, weight).apply {
                setMargins(8, 0, 8, 0)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun makeThemeCard(
        title: String,
        subtitle: String,
        bgHex: String,
        keyHex: String,
        accentHex: String,
        themeId: Int
    ): LinearLayout {
        val isDark = themeId == 1 || themeId == 2
        val textColor = if (isDark) Color.WHITE else Color.parseColor("#0F172A")
        val subColor = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(18, 22, 18, 22)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = 26f
                setStroke(4, Color.parseColor(accentHex))
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(8, 0, 8, 0)
            }
            setOnClickListener {
                if (themeId == -1) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ActivityCompat.requestPermissions(
                            this@MainActivity,
                            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                            101
                        )
                    } else {
                        Toast.makeText(this@MainActivity, "الأذونات جاهزة", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    KeyboardPrefs.setThemeId(this@MainActivity, themeId)
                    Toast.makeText(this@MainActivity, "تم تطبيق ثيم: $title", Toast.LENGTH_SHORT).show()
                }
            }

            addView(TextView(this@MainActivity).apply {
                text = "ض ص ث ق"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setPadding(18, 10, 18, 10)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor(keyHex))
                    cornerRadius = 14f
                }
            })

            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setPadding(0, 14, 0, 2)
            })

            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTextColor(subColor)
            })
        }
    }
}
