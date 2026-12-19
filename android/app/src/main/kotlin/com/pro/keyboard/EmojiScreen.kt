package com.pro.keyboard

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout

// قسم الإيموجي: إضافة حزم من ملفاتك واختيار الحزمة المعروضة داخل الكيبورد
internal fun MainActivity.emojiPage(body: LinearLayout) {
    heading(body, "حزم الإيموجي")
    val packs = group(body)
    val active = EmojiPacks.activeName(this)

    fun packRow(title: String, subtitle: String, selected: Boolean, pick: () -> Unit, remove: (() -> Unit)?) {
        val line = row().apply {
            setPadding(dp(16), dp(14), dp(10), dp(14))
            background = ripple()
            setOnClickListener { pick(); render() }
        }
        val texts = column()
        texts.addView(label(title, BODY, ink, true))
        texts.addView(label(subtitle, SMALL, gray))
        line.addView(texts, weighted())
        line.addView(label(if (selected) "نشط ✓" else "تفعيل", SMALL, if (selected) sky else gray, true))
        if (remove != null) {
            line.addView(icon(R.drawable.ic_trash, gray, 22).apply {
                setPadding(dp(12), 0, dp(6), 0)
                setOnClickListener { remove() }
            })
        }
        packs.addView(line)
    }

    packRow("إيموجي أندرويد", "الافتراضي: خط الجهاز", active == null, { EmojiPacks.setActive(this, null) }, null)
    EmojiPacks.list(this).forEach { name ->
        packRow(name, "${EmojiPacks.count(this, name)} صورة", active == name, { EmojiPacks.setActive(this, name) }) {
            AlertDialog.Builder(this).setTitle("حذف الحزمة")
                .setMessage("هل تريد حذف الحزمة $name؟")
                .setPositiveButton("حذف") { _, _ ->
                    EmojiPacks.delete(this, name)
                    render()
                }.setNegativeButton("إلغاء", null).show()
        }
    }

    body.addView(pill("+  إضافة حزمة إيموجي", sky, Color.WHITE) {
        importPack.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
    }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(6); bottomMargin = dp(12) })

    if (active != null) {
        heading(body, "معاينة الحزمة")
        val preview = card(body)
        val line = row()
        "😀 😂 😍 😎 😭 👍 🙏 ❤️".split(" ").forEach { e ->
            val cell = FrameLayout(this)
            val text = label(e, 26f).apply { gravity = Gravity.CENTER }
            val image = ImageView(this)
            cell.addView(text, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
            cell.addView(image, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
            EmojiPacks.load(this, e) { bitmap ->
                image.setImageBitmap(bitmap)
                text.alpha = 0f
            }
            line.addView(cell, LinearLayout.LayoutParams(0, dp(46), 1f))
        }
        preview.addView(line)
    }
    body.addView(label(
        "اختر ملف ZIP فيه صور PNG سميت برمز الإيموجي مثل 1f600.png. تظهر الحزمة داخل الكيبورد فقط، " +
            "والرسائل تُرسل كإيموجي عادي ويراها المستلمون بخط أجهزتهم. تأكد أن لديك حق استعمال أي حزمة تضيفها.",
        SMALL, gray).apply { setPadding(dp(6), dp(4), dp(6), dp(8)) })
}
