package com.pro.keyboard

import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

// شاشة الإيموجي: اختيار نوع الرسومات، ثم كل الإيموجي بقائمة واحدة سريعة
internal fun MainActivity.emojiList(): ListView {
    val active = EmojiPacks.active(this)
    val categories = KeyboardExtras.emojiCategories + KeyboardExtras.moreEmojis +
        listOf("✨" to KeyboardExtras.extraEmojis, "🆕" to KeyboardExtras.newEmojis)
    // كل صف إما عنوان قسم (قائمة فارغة) أو ثمانية إيموجي
    val rows = mutableListOf<Pair<String, List<String>>>()
    var total = 0
    categories.forEach { (icon, text) ->
        val items = text.split(" ").filter { it.isNotEmpty() }.distinct()
        total += items.size
        rows.add(icon to emptyList())
        items.chunked(8).forEach { rows.add("" to it) }
    }

    val header = column().apply { setPadding(dp(14), dp(12), dp(14), dp(8)) }
    heading(header, "نوع رسومات الإيموجي")
    val choices = group(header)
    EmojiPacks.names.forEachIndexed { index, name ->
        val line = row().apply {
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = ripple()
            setOnClickListener {
                KeyboardPrefs.setInt(self, "emojiPack", index)
                render()
            }
        }
        line.addView(label(name, BODY, ink, true), weighted())
        line.addView(label(if (index == active) "نشط ✓" else "تفعيل", SMALL, if (index == active) sky else gray, true))
        choices.addView(line)
    }
    val importLine = row().apply {
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = ripple()
        setOnClickListener {
            importPack.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"))
        }
    }
    importLine.addView(label("استيراد حزمة من ملف ZIP", BODY, ink), weighted())
    importLine.addView(label("${EmojiPacks.customCount(this)} صورة", SMALL, gray))
    choices.addView(importLine)
    header.addView(label(
        "Twemoji رسومات مفتوحة بترخيص CC-BY 4.0، تُنزَّل أول مرة وتُحفظ على جهازك. " +
            "الحزمة الخاصة: ملف ZIP فيه صور PNG سميت برمز الإيموجي مثل 1f600.png، وتُقرأ من جهازك فقط. " +
            "ما يتضمن التطبيق رسومات آبل، وأنت مسؤول عن حقوق أي حزمة تستوردها. " +
            "الرسومات تظهر داخل الكيبورد فقط، والمستلم يرى الرسالة بخط جهازه. الإجمالي: $total إيموجي.",
        SMALL, gray).apply { setPadding(dp(6), dp(4), dp(6), dp(4)) })

    val list = ListView(this)
    list.divider = null
    list.setBackgroundColor(pale)
    list.isVerticalScrollBarEnabled = false
    list.overScrollMode = View.OVER_SCROLL_NEVER
    list.addHeaderView(header, null, false)
    list.adapter = object : BaseAdapter() {
        override fun getCount() = rows.size
        override fun getItem(position: Int) = rows[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, old: View?, parent: ViewGroup): View {
            val (icon, items) = rows[position]
            val line = row().apply { setPadding(dp(10), 0, dp(10), 0) }
            if (items.isEmpty()) {
                line.addView(label(icon, TITLE, ink).apply { setPadding(dp(8), dp(14), 0, dp(4)) })
                return line
            }
            items.forEach { e ->
                val cell = FrameLayout(this@emojiList)
                val text = label(e, 28f).apply { gravity = Gravity.CENTER }
                cell.addView(text, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
                if (active != 0) {
                    val image = ImageView(this@emojiList)
                    cell.addView(image, FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER))
                    EmojiPacks.load(this@emojiList, e) { bitmap ->
                        image.setImageBitmap(bitmap)
                        text.alpha = 0f
                    }
                }
                line.addView(cell, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            repeat(8 - items.size) { line.addView(View(this@emojiList), LinearLayout.LayoutParams(0, 1, 1f)) }
            return line
        }
    }
    return list
}
