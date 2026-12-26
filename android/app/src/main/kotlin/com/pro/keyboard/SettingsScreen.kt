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

internal fun MainActivity.settingsPage(body: LinearLayout) {
    val sizes = listOf("صغير", "متوسط", "كبير")
    val about = row().apply {
        background = box(Color.WHITE, 18)
        elevation = dp(1).toFloat()
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
    about.addView(logo(48))
    val names = column().apply { setPadding(dp(14), 0, 0, 0) }
    names.addView(label("كيبورد الذهبي", BODY, ink, true))
    names.addView(label("الإصدار " + (packageManager.getPackageInfo(packageName, 0).versionName ?: ""), SMALL, gray))
    about.addView(names, weighted())
    body.addView(about, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

    heading(body, "لوحة المفاتيح")
    group(body).apply {
        item(R.drawable.ic_translate, "اللغات ولوحة المفاتيح",
            if (KeyboardPrefs.flag(self, "arabic11", false)) "11 حرف" else "10 أحرف") { open(1) }
        item(R.drawable.ic_bell, "الأصوات والاهتزاز", "${KeyboardPrefs.getInt(self, "sound", 40)}%") { open(4) }
        item(R.drawable.ic_check, "مساعد الكتابة",
            if (KeyboardPrefs.flag(self, "suggest")) "مفعل" else "متوقف") { open(2) }
        item(R.drawable.ic_keyboard, "الشريط العلوي") { open(3) }
    }
    heading(body, "المظهر")
    group(body).apply {
        choice(R.drawable.ic_size, "حجم الكيبورد", sizes, listOf(0, 1, 2),
            KeyboardPrefs.getKeyboardSize(self)) { KeyboardPrefs.setKeyboardSize(self, it) }
        toggle(R.drawable.ic_decor, "الحركات والتأثيرات", "anim")
        choice(R.drawable.ic_palette, "الثيم التلقائي", listOf("متوقف", "حسب وضع الجوال", "حسب الوقت"),
            listOf(0, 1, 2), KeyboardPrefs.getInt(self, "autoTheme", 0)) { KeyboardPrefs.setInt(self, "autoTheme", it) }
        choice(R.drawable.ic_palette, "ثيم النهار", KeyboardPrefs.themes.map { it.name },
            KeyboardPrefs.themes.map { it.id }, KeyboardPrefs.getInt(self, "dayTheme", 0)) { KeyboardPrefs.setInt(self, "dayTheme", it) }
        choice(R.drawable.ic_palette, "ثيم الليل", KeyboardPrefs.themes.map { it.name },
            KeyboardPrefs.themes.map { it.id }, KeyboardPrefs.getInt(self, "nightTheme", 11)) { KeyboardPrefs.setInt(self, "nightTheme", it) }
        choice(R.drawable.ic_palette, "نعومة الأزرار", listOf("خفيفة", "ناعمة", "دائرية"),
            listOf(6, 12, 22), KeyboardPrefs.getInt(self, "radius", 12)) { KeyboardPrefs.setInt(self, "radius", it) }
    }
    heading(body, "حجم الحرف")
    val sizeCard = card(body)
    val saved = KeyboardPrefs.getInt(self, "letterScale", -1)
    val start = if (saved >= 0) saved else ((KeyboardPrefs.getKeyTextSizeSp(self) - 12f) / 0.2f).toInt().coerceIn(0, 100)
    val sample = label("ض ص ق ف غ ع", 12f + start * 0.2f + 3f, ink, true)
    sample.gravity = Gravity.CENTER
    sample.setPadding(0, dp(10), 0, dp(4))
    sizeCard.addView(sample)
    val caption = label("حجم الحرف: $start%", SMALL, gray)
    caption.gravity = Gravity.CENTER
    sizeCard.addView(caption)
    val bar = SeekBar(self)
    bar.max = 100
    bar.progress = start
    bar.setPadding(dp(16), dp(10), dp(16), dp(14))
    bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
            sample.textSize = 12f + value * 0.2f + 3f
            caption.text = "حجم الحرف: $value%"
            KeyboardPrefs.setInt(self, "letterScale", value)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    })
    sizeCard.addView(bar)

    heading(body, "بياناتي")
    group(body).apply {
        item(R.drawable.ic_clipboard, "الجمل المستخدمة") {
            listDialog("الجمل (يمكنك استعمال {التاريخ} {الوقت} {اليوم} {الهجري})", KeyboardPrefs.getPhrases(self)) { KeyboardPrefs.setPhrases(self, it) }
        }
        item(R.drawable.ic_enter, "اختصارات النصوص") {
            listDialog("اختصارات النصوص (اختصار=النص)", Shortcuts.all(self)) { Shortcuts.save(self, it) }
        }
        item(R.drawable.ic_check, "قاموسي") {
            val words = getSharedPreferences("kb_words", Context.MODE_PRIVATE)
            listDialog("قاموسي", words.all.keys.sorted()) { list ->
                if (list.size < words.all.size) {
                    getSharedPreferences("kb_pairs", Context.MODE_PRIVATE).edit().clear().apply()
                }
                val editor = words.edit().clear()
                list.forEach { editor.putInt(it, 5) }
                editor.apply()
            }
        }
        item(R.drawable.ic_lock, "حذف خزنة الحافظة") {
            AlertDialog.Builder(self).setTitle("حذف الخزنة")
                .setMessage("ستُحذف كل النصوص المحفوظة بالخزنة والرمز نهائياً.")
                .setPositiveButton("حذف") { _, _ -> Vault.reset(self); toast("تم حذف الخزنة") }
                .setNegativeButton("إلغاء", null).show()
        }
        item(R.drawable.ic_back, "إعادة ضبط الإعدادات") {
            AlertDialog.Builder(self).setTitle("إعادة الضبط")
                .setMessage("ستعود كل الإعدادات للوضع الافتراضي. الجمل والقاموس لن تُحذف.")
                .setPositiveButton("إعادة ضبط") { _, _ ->
                    getSharedPreferences(KeyboardPrefs.PREFS_NAME, Context.MODE_PRIVATE).edit()
                        .clear().putInt("onboarded", 1).apply()
                    render()
                }.setNegativeButton("إلغاء", null).show()
        }
        item(R.drawable.ic_trash, "مسح الحافظة المؤقتة") {
            ClipboardStore.load(self)
            ClipboardStore.clear()
            toast("تم المسح")
        }
    }
    heading(body, "النسخ الاحتياطي")
    group(body).apply {
        item(R.drawable.ic_enter, "تصدير الإعدادات والقاموس") {
            saveBackup.launch(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json").putExtra(Intent.EXTRA_TITLE, "golden-keyboard-backup.json"))
        }
        item(R.drawable.ic_back, "استيراد نسخة احتياطية") {
            loadBackup.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
        }
    }
    heading(body, "حول التطبيق")
    group(body).apply {
        item(R.drawable.ic_enter, "مشاركة التطبيق") {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "جرّب تطبيق كيبورد الذهبي" +
                    (if (Links.APP_LINK.isEmpty()) "" else "\n" + Links.APP_LINK))
            startActivity(Intent.createChooser(send, "مشاركة"))
        }
        item(R.drawable.ic_keyboard, "الإصدار",
            packageManager.getPackageInfo(packageName, 0).versionName ?: "") {}
    }
}
