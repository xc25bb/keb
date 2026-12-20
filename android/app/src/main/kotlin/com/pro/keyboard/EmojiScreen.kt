package com.pro.keyboard

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout

// قسم الإيموجي: إضافة ملف خط TTF يغيّر شكل الإيموجي داخل الكيبورد فقط
internal fun MainActivity.emojiPage(body: LinearLayout) {
    heading(body, "خط الإيموجي")
    val box = group(body)
    val installed = EmojiFont.installedName(this)
    val enabled = EmojiFont.enabled(this)

    fun fontRow(title: String, subtitle: String, selected: Boolean, pick: () -> Unit, remove: (() -> Unit)?) {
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
        box.addView(line)
    }

    fontRow("إيموجي أندرويد", "الافتراضي: خط الجهاز", !enabled, { EmojiFont.setEnabled(this, false) }, null)
    if (installed != null) {
        fontRow(installed, "الخط المضاف", enabled, { EmojiFont.setEnabled(this, true) }) {
            AlertDialog.Builder(this).setTitle("حذف الخط")
                .setMessage("هل تريد حذف خط الإيموجي المضاف؟")
                .setPositiveButton("حذف") { _, _ ->
                    EmojiFont.remove(this)
                    render()
                }.setNegativeButton("إلغاء", null).show()
        }
    }

    body.addView(pill("+  إضافة خط إيموجي (TTF)", sky, Color.WHITE) {
        importPack.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
    }, LinearLayout.LayoutParams(-1, dp(52)).apply { topMargin = dp(6); bottomMargin = dp(12) })

    heading(body, "المعاينة")
    val preview = card(body)
    val line = row()
    val font = EmojiFont.typeface(this)
    "😀 😂 😍 😎 😭 👍 🙏 ❤️".split(" ").forEach { e ->
        line.addView(label(e, 28f).apply {
            gravity = Gravity.CENTER
            if (font != null) typeface = font
        }, weighted())
    }
    preview.addView(line)
    body.addView(label(
        "يقبل التطبيق ملفات TTF فقط. الخط يغيّر شكل الإيموجي داخل الكيبورد، وتُرسل الرسائل كإيموجي عادي " +
            "ويراها المستلمون بخط أجهزتهم. يعمل الخط إذا كان بصيغة الإيموجي الملوّن التي يدعمها أندرويد " +
            "(CBDT أو COLR)، أما الخطوط بصيغة آبل الأصلية sbix فلن تظهر. وتأكد أن لديك حق استعمال الخط.",
        SMALL, gray).apply { setPadding(dp(6), dp(4), dp(6), dp(8)) })
}
