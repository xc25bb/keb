package com.pro.keyboard

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout

internal fun MainActivity.homePage(body: LinearLayout) {
    val hero = column().apply {
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#1E88F5"), Color.parseColor("#0B5FC4"))).apply {
            cornerRadius = dp(22).toFloat()
        }
        setPadding(dp(20), dp(22), dp(20), dp(20))
        elevation = dp(3).toFloat()
    }
    hero.addView(label("كيبورد الذهبي", 24f, Color.WHITE, true))
    hero.addView(label("كيبورد عربي سريع وأنيق، بالزخرفة والترجمة والحاسبة", SMALL, Color.parseColor("#D6E8FF"))
        .apply { setPadding(0, dp(6), 0, dp(16)) })
    val status = row()
    status.addView(label("● الكيبورد مفعل", SMALL, Color.WHITE, true), weighted())
    status.addView(label("جرّب الآن", SMALL, sky, true).apply {
        background = box(Color.WHITE, 18)
        setPadding(dp(16), dp(8), dp(16), dp(8))
        setOnClickListener { tryKeyboard() }
    })
    hero.addView(status)
    body.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

    heading(body, "تابعنا على منصات التواصل")
    listOf(
        Triple("تيليجرام" to Links.TELEGRAM, "#229ED9", R.drawable.ic_telegram),
        Triple("يوتيوب" to Links.YOUTUBE, "#FF0000", R.drawable.ic_youtube),
        Triple("إكس (تويتر)" to Links.X, "#14171A", R.drawable.ic_x)
    ).forEach { (info, color, res) ->
        val line = row().apply {
            setPadding(dp(18), 0, dp(18), 0)
            background = box(Color.parseColor(color), 16)
            elevation = dp(2).toFloat()
            setOnClickListener {
                if (info.second.isEmpty()) {
                    toast("ضع رابط الحساب في ملف Links.kt")
                } else {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.second)))
                    } catch (e: Exception) {
                        toast("تعذر فتح الرابط")
                    }
                }
            }
        }
        line.addView(icon(res, Color.WHITE, 26))
        line.addView(label(info.first, BODY, Color.WHITE, true).apply { setPadding(dp(14), 0, 0, 0) }, weighted())
        line.addView(label("‹", TITLE, Color.WHITE))
        body.addView(line, LinearLayout.LayoutParams(-1, dp(58)).apply { bottomMargin = dp(10) })
    }

    heading(body, "نصائح")
    val tips = card(body)
    listOf(
        "اضغط مطولاً على أي حرف لتظهر أشكاله وأرقامه",
        "اسحب على المسافة لتبديل اللغة والزخرفة",
        "اضغط مطولاً على المسافة للكتابة بالصوت",
        "اضغط على الكرة في الشريط العلوي للترجمة"
    ).forEach { tip ->
        tips.addView(label("• $tip", SMALL + 1, gray).apply { setPadding(dp(8), dp(6), dp(8), dp(6)) })
    }
}
