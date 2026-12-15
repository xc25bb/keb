package com.pro.keyboard

import android.graphics.Color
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

    heading(body, "وصول سريع")
    val tiles = listOf(
        Triple(R.drawable.ic_palette, "الثيمات") { go(1) },
        Triple(R.drawable.ic_emoji, "الإيموجي") { go(2) },
        Triple(R.drawable.ic_bell, "الأصوات") { go(3, 4) },
        Triple(R.drawable.ic_translate, "اللغات") { go(3, 1) }
    )
    tiles.chunked(2).forEach { pair ->
        val line = row()
        pair.forEach { (res, title, action) ->
            val tile = column().apply {
                gravity = Gravity.CENTER_HORIZONTAL
                background = ripple()
                setPadding(0, dp(18), 0, dp(14))
            }
            val holder = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                background = box(soft, 16)
                addView(icon(res, sky, 26))
            }
            tile.addView(holder, LinearLayout.LayoutParams(dp(52), dp(52)).apply { gravity = Gravity.CENTER_HORIZONTAL })
            tile.addView(label(title, BODY, ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0) },
                LinearLayout.LayoutParams(-1, -2))
            val cardBox = column().apply {
                background = box(Color.WHITE, 18)
                elevation = dp(1).toFloat()
                addView(tile)
                setOnClickListener { action() }
            }
            line.addView(cardBox, weighted().apply { setMargins(dp(5), dp(5), dp(5), dp(5)) })
        }
        body.addView(line)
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
