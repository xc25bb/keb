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

    private var activeBottomTab = 0 // 0: الثيمات والأزرار، 1: الحجم والإعدادات، 2: الحافظة والأذونات

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderScreen()
    }

    override fun onResume() {
        super.onResume()
        renderScreen()
    }

    private fun isKeyboardEnabled(): Boolean {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        return imm.enabledInputMethodList.any { it.packageName == packageName }
    }

    private fun isKeyboardSelected(): Boolean {
        val currentIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        return currentIme?.startsWith("$packageName/") == true
    }

    private fun renderScreen() {
        val enabled = isKeyboardEnabled()
        val selected = isKeyboardSelected()

        // مرحلة التفعيل التدريجي: زر التفعيل أولاً بلون غامق، ثم يغمق زر الاختيار، وبعد الاختيار تفتح الواجهة الكاملة
        if (!enabled || !selected) {
            setContentView(buildOnboardingView(enabled, selected))
        } else {
            setContentView(buildFullDashboardView())
        }
    }

    private fun buildOnboardingView(enabled: Boolean, selected: Boolean): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 60, 40, 60)
            fitsSystemWindows = true
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#F4F4FB"))
        }

        root.addView(TextView(this).apply {
            text = "إعداد وتشغيل الكيبورد"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#1B1740"))
            setPadding(0, 0, 0, 40)
        })

        // زر 1: تفعيل الكيبورد (غامق جداً قبل التفعيل، ويتحول للون أغمق عند التفعيل/الضغط)
        val enableColor = if (enabled) "#12A884" else "#5B4CF0"
        root.addView(Button(this).apply {
            text = if (enabled) "✓ تم تفعيل الكيبورد (اضغط للتعديل)" else "1. تفعيل الكيبورد"
            textSize = 16f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(enableColor))
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                140
            ).apply { setMargins(0, 0, 0, 24) }
            setOnClickListener {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#3B2FB8"))
                    cornerRadius = 24f
                }
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        })

        // زر 2: اختيار الكيبورد (يصبح بارزاً وداكناً بعد التفعيل)
        val pickColor = if (enabled) "#5B4CF0" else "#64748B"
        root.addView(Button(this).apply {
            text = if (selected) "✓ تم اختيار الكيبورد" else "2. اختيار الكيبورد"
            textSize = 16f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(pickColor))
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                140
            )
            setOnClickListener {
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#3B2FB8"))
                    cornerRadius = 24f
                }
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        })

        return root
    }

    private fun buildFullDashboardView(): View {
        val container = LinearLayout(this).apply {
            fitsSystemWindows = true
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(Color.parseColor("#F4F4FB"))
        }

        // شريط علوي حديث
        container.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(32, 36, 32, 24)
            setBackgroundColor(Color.parseColor("#1B1740"))
            addView(TextView(this@MainActivity).apply {
                text = "استوديو الكيبورد الاحترافي"
                textSize = 20f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(this@MainActivity).apply {
                text = "● نشط"
                textSize = 13f
                setTextColor(Color.parseColor("#5EEAD4"))
            })
        })

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 32)
        }

        when (activeBottomTab) {
            0 -> populateThemesAndFeatures(content)
            1 -> populateSizeAndLayoutSettings(content)
            else -> populateClipboardAndPermissions(content)
        }

        scroll.addView(content)
        container.addView(scroll)
        container.addView(buildBottomNavBar())
        return container
    }

    private fun populateThemesAndFeatures(parent: LinearLayout) {
        parent.addView(sectionTitle("الثيمات والأشكال الحديثة"))

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 16)
        }
        row1.addView(makeThemeCard("فجر فاتح", "أزرار فاتحة أنيقة", "#ECEEF6", "#FFFFFF", "#5B4CF0", 0))
        row1.addView(makeThemeCard("زمردي", "داكن بلمسة خضراء", "#0C1A18", "#17302C", "#12A884", 1))
        parent.addView(row1)

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
        }
        row2.addView(makeThemeCard("ليلي بنفسجي", "داكن هادئ للعين", "#12121C", "#26263D", "#7C6CFF", 2))
        row2.addView(makeFeatureTile("تغيير الكيبورد", "تبديل لوحة النظام", "#7C3AED", R.drawable.ic_keyboard) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        })
        parent.addView(row2)

        parent.addView(sectionTitle("أدوات وميزات مستقلة"))
        val toolsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        toolsRow.addView(makeFeatureTile("إعدادات الحجم", "الكيبورد والأحرف", "#12A884", R.drawable.ic_size) {
            activeBottomTab = 1
            renderScreen()
        })
        toolsRow.addView(makeFeatureTile("الحافظة والأذونات", "${ClipboardStore.count()} عنصر محفوظ", "#EA580C", R.drawable.ic_clipboard) {
            activeBottomTab = 2
            renderScreen()
        })
        parent.addView(toolsRow)
    }

    private fun populateSizeAndLayoutSettings(parent: LinearLayout) {
        parent.addView(sectionTitle("حجم الكيبورد وحجم الأحرف"))

        parent.addView(makeOptionSelectorCard(
            title = "حجم لوحة المفاتيح",
            options = listOf("صغير" to 0, "متوسط" to 1, "كبير" to 2),
            current = KeyboardPrefs.getKeyboardSize(this),
            accentHex = "#5B4CF0"
        ) { chosen ->
            KeyboardPrefs.setKeyboardSize(this, chosen)
            Toast.makeText(this, "تم تحديث حجم الكيبورد", Toast.LENGTH_SHORT).show()
            renderScreen()
        })

        parent.addView(makeOptionSelectorCard(
            title = "حجم الأحرف والرموز",
            options = listOf("صغير" to 0, "متوسط" to 1, "كبير" to 2),
            current = KeyboardPrefs.getFontSize(this),
            accentHex = "#7C3AED"
        ) { chosen ->
            KeyboardPrefs.setFontSize(this, chosen)
            Toast.makeText(this, "تم تحديث حجم الأحرف", Toast.LENGTH_SHORT).show()
            renderScreen()
        })

        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
            }
            addView(Switch(this@MainActivity).apply {
                text = "إظهار الأرقام العلوية الصغيرة"
                setTextColor(Color.parseColor("#1B1740"))
                setPadding(0, 20, 0, 20)
                isChecked = KeyboardPrefs.isMiniNumbersEnabled(this@MainActivity)
                setOnCheckedChangeListener { _, v -> KeyboardPrefs.setMiniNumbersEnabled(this@MainActivity, v) }
            })
            addView(Switch(this@MainActivity).apply {
                text = "اهتزاز عند لمس الأزرار والمسح السريع"
                setTextColor(Color.parseColor("#1B1740"))
                setPadding(0, 20, 0, 20)
                isChecked = KeyboardPrefs.isVibrateEnabled(this@MainActivity)
                setOnCheckedChangeListener { _, v -> KeyboardPrefs.setVibrateEnabled(this@MainActivity, v) }
            })
        })
    }

    private fun populateClipboardAndPermissions(parent: LinearLayout) {
        parent.addView(sectionTitle("الحافظة الذكية وأذونات النظام"))

        parent.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 20) }

            addView(Switch(this@MainActivity).apply {
                text = "حفظ النصوص المنسوخة تلقائياً"
                setTextColor(Color.parseColor("#1B1740"))
                setPadding(0, 20, 0, 20)
                isChecked = KeyboardPrefs.isClipboardEnabled(this@MainActivity)
                setOnCheckedChangeListener { _, v -> KeyboardPrefs.setClipboardEnabled(this@MainActivity, v) }
            })
        })

        parent.addView(makeFeatureTile("طلب إذن الإشعارات", "تفعيل تنبيهات النظام", "#5B4CF0", R.drawable.ic_bell, true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            } else {
                Toast.makeText(this, "الأذونات مفعلة", Toast.LENGTH_SHORT).show()
            }
        })

        parent.addView(TextView(this).apply {
            setPadding(0, 16, 0, 0)
        })

        parent.addView(makeFeatureTile("مسح سجل الحافظة (${ClipboardStore.count()})", "حذف جميع النصوص المحفوظة", "#DC2626", R.drawable.ic_trash, true) {
            ClipboardStore.clear()
            Toast.makeText(this, "تم مسح الحافظة", Toast.LENGTH_SHORT).show()
            renderScreen()
        })
    }

    private fun buildBottomNavBar(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(12, 12, 12, 16)
            addView(navButton("الثيمات", 0, R.drawable.ic_palette))
            addView(navButton("الحجم", 1, R.drawable.ic_size))
            addView(navButton("الحافظة", 2, R.drawable.ic_clipboard))
        }
    }

    private fun navButton(label: String, tabIndex: Int, icon: Int): Button {
        val active = activeBottomTab == tabIndex
        return Button(this).apply {
            text = label
            textSize = 12f
            stateListAnimator = null
            setCompoundDrawablesWithIntrinsicBounds(null, tinted(icon, if (active) "#FFFFFF" else "#1B1740"), null, null)
            setPadding(0, dp(8), 0, dp(6))
            isAllCaps = false
            setTextColor(if (active) Color.WHITE else Color.parseColor("#334155"))
            background = GradientDrawable().apply {
                setColor(if (active) Color.parseColor("#1B1740") else Color.parseColor("#F4F4FB"))
                cornerRadius = 18f
            }
            layoutParams = LinearLayout.LayoutParams(0, dp(62), 1f).apply {
                setMargins(6, 0, 6, 0)
            }
            setOnClickListener {
                activeBottomTab = tabIndex
                renderScreen()
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun tinted(icon: Int, hex: String) =
        androidx.core.content.ContextCompat.getDrawable(this, icon)!!.mutate().apply {
            setTint(Color.parseColor(hex))
        }

    private fun sectionTitle(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 17f
            setTextColor(Color.parseColor("#1B1740"))
            setPadding(4, 0, 0, 14)
        }
    }

    private fun makeOptionSelectorCard(
        title: String,
        options: List<Pair<String, Int>>,
        current: Int,
        accentHex: String,
        onSelect: (Int) -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 18) }

            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 15f
                setTextColor(Color.parseColor("#1B1740"))
                setPadding(8, 0, 8, 12)
            })

            val row = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            options.forEach { (label, value) ->
                val isChosen = current == value
                row.addView(Button(this@MainActivity).apply {
                    text = label
                    isAllCaps = false
                    setTextColor(if (isChosen) Color.WHITE else Color.parseColor("#1E293B"))
                    background = GradientDrawable().apply {
                        setColor(if (isChosen) Color.parseColor(accentHex) else Color.parseColor("#E2E8F0"))
                        cornerRadius = 16f
                    }
                    layoutParams = LinearLayout.LayoutParams(0, 96, 1f).apply {
                        setMargins(6, 0, 6, 0)
                    }
                    setOnClickListener { onSelect(value) }
                })
            }
            addView(row)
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
        val selected = KeyboardPrefs.getThemeId(this) == themeId
        val isDark = themeId == 1 || themeId == 2
        val textColor = if (isDark) Color.WHITE else Color.parseColor("#1B1740")
        val subColor = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(18, 20, 18, 20)
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = 26f
                setStroke(if (selected) 7 else 3, Color.parseColor(accentHex))
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                setMargins(8, 0, 8, 0)
            }
            setOnClickListener {
                KeyboardPrefs.setThemeId(this@MainActivity, themeId)
                Toast.makeText(this@MainActivity, "تم تفعيل ثيم: $title", Toast.LENGTH_SHORT).show()
                renderScreen()
            }

            addView(TextView(this@MainActivity).apply {
                text = if (selected) "✓ ج ح خ هـ" else "ج ح خ هـ"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(textColor)
                setPadding(16, 10, 16, 10)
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
                setPadding(0, 12, 0, 2)
            })

            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 11.5f
                gravity = Gravity.CENTER
                setTextColor(subColor)
            })
        }
    }

    private fun makeFeatureTile(
        title: String,
        subtitle: String,
        accentHex: String,
        icon: Int,
        full: Boolean = false,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(20, 22, 20, 22)
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 24f
                }
            layoutParams = LinearLayout.LayoutParams(
                if (full) ViewGroup.LayoutParams.MATCH_PARENT else 0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                if (full) 0f else 1f
            ).apply {
                setMargins(8, 0, 8, 0)
            }
            setOnClickListener { onClick() }

            addView(android.widget.ImageView(this@MainActivity).apply {
                setImageDrawable(tinted(icon, accentHex))
            }, LinearLayout.LayoutParams(dp(28), dp(28)).apply { bottomMargin = dp(8) })
            addView(TextView(this@MainActivity).apply {
                text = title
                textSize = 15f
                setTextColor(Color.parseColor("#1B1740"))
            })
            addView(TextView(this@MainActivity).apply {
                text = subtitle
                textSize = 12f
                setTextColor(Color.parseColor(accentHex))
                setPadding(0, 6, 0, 0)
            })
        }
    }
}
