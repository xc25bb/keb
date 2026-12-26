package com.pro.keyboard

import android.content.Context
import android.graphics.Color

data class KeyboardThemePalette(
    val id: Int,
    val name: String,
    val backgroundColor: Int,
    val keyColor: Int,
    val specialKeyColor: Int,
    val textColor: Int,
    val subTextColor: Int,
    val accentColor: Int,
    val previewBubbleColor: Int,
    val backgroundEnd: Int = backgroundColor
)

object KeyboardPrefs {
    const val PREFS_NAME = "kb_prefs"

    // 0: صغير، 1: متوسط، 2: كبير
    fun getKeyboardSize(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt("kb_size", 1)

    fun setKeyboardSize(context: Context, size: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt("kb_size", size).apply()
    }

    // 0: صغير، 1: متوسط، 2: كبير
    fun getFontSize(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt("font_size", 1)

    fun setFontSize(context: Context, size: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt("font_size", size).apply()
    }

    fun getKeyHeightPx(context: Context): Int = dp(context, when (getKeyboardSize(context)) {
        0 -> 44
        2 -> 58
        else -> 51
    })

    fun getTopBarHeightPx(context: Context): Int = dp(context, when (getKeyboardSize(context)) {
        0 -> 40
        2 -> 48
        else -> 44
    })

    private fun dp(context: Context, v: Int): Int = (v * context.resources.displayMetrics.density).toInt()

    // حجم الحرف: شريط من 0 إلى 100، وإن لم يضبطه المستخدم نستعمل الأحجام القديمة
    fun getKeyTextSizeSp(context: Context): Float {
        val scale = getInt(context, "letterScale", -1)
        if (scale >= 0) return 12f + scale * 0.2f
        return when (getFontSize(context)) {
            0 -> 15f
            2 -> 20f
            else -> 17.5f
        }
    }

    fun getSubTextSizeSp(context: Context): Float = when (getFontSize(context)) {
        0 -> 8.5f
        2 -> 11f
        else -> 9.5f
    }

    // الثيم التلقائي: حسب وضع الجوال أو حسب الوقت، وإلا فالثيم الذي اخترته
    fun getThemeId(context: Context): Int {
        val store = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val auto = store.getInt("autoTheme", 0)
        if (auto == 0) return store.getInt("theme", 0)
        val night = if (auto == 1) {
            (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        } else {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            hour < 6 || hour >= 18
        }
        return if (night) store.getInt("nightTheme", 11) else store.getInt("dayTheme", 0)
    }

    fun setThemeId(context: Context, themeId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putInt("theme", themeId).apply()
    }

    fun isVibrateEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("vibrate", true)

    fun setVibrateEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean("vibrate", enabled).apply()
    }

    fun isMiniNumbersEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("mini_numbers", true)

    fun setMiniNumbersEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean("mini_numbers", enabled).apply()
    }

    fun isClipboardEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean("clipboard", true)

    fun setClipboardEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putBoolean("clipboard", enabled).apply()
    }

    private fun sp(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getInt(context: Context, key: String, default: Int): Int = sp(context).getInt(key, default)
    fun setInt(context: Context, key: String, value: Int) = sp(context).edit().putInt(key, value).apply()

    val fontFaces = listOf("sans-serif", "sans-serif-medium", "serif", "sans-serif-condensed", "cursive", "monospace")
    val fontNames = listOf("افتراضي", "عريض", "نسخ", "ضيق", "حر", "ثابت")

    fun flag(context: Context, key: String, default: Boolean = true): Boolean =
        getInt(context, key, if (default) 1 else 0) == 1

    fun getPhrases(context: Context): List<String> =
        sp(context).getStringSet("phrases", emptySet())!!.toList().sorted()

    fun setPhrases(context: Context, list: List<String>) =
        sp(context).edit().putStringSet("phrases", list.toSet()).apply()

    fun backgroundFile(context: Context) = java.io.File(context.filesDir, "kb_bg.jpg")

    private fun c(hex: String) = Color.parseColor(hex)

    private fun theme(id: Int, name: String, vararg h: String) = KeyboardThemePalette(
        id, name, c(h[0]), c(h[2]), c(h[3]), c(h[4]), c(h[5]), c(h[6]), c(h[6]), c(h[1])
    )

    // الخلفية، نهاية التدرج، الزر، الزر الخاص، النص، النص الفرعي، اللون المميز
    val themes: List<KeyboardThemePalette> by lazy {
        listOf(
            theme(0, "سماوي", "#E3F4FD", "#CBE8FA", "#FFFFFF", "#B4DBF4", "#10324A", "#5C87A6", "#0A8FF0"),
            theme(1, "أسود ذهبي", "#14110A", "#14110A", "#2B2414", "#1F1A0E", "#F7E3A1", "#B79D55", "#C99A1E"),
            theme(2, "أسود بسيط", "#0F1416", "#0F1416", "#232B2F", "#171D20", "#F1F5F6", "#8EA0A6", "#12B8A6"),
            theme(3, "بنفسجي", "#3B1D52", "#7E3AA8", "#33FFFFFF", "#22FFFFFF", "#FFFFFF", "#D9C4EA", "#B45CF0"),
            theme(4, "محيط", "#1F2F40", "#05589A", "#33FFFFFF", "#22FFFFFF", "#FFFFFF", "#BBD6EC", "#1E9BFF"),
            theme(5, "وردي", "#FF6F91", "#E62BF2", "#44FFFFFF", "#2AFFFFFF", "#FFFFFF", "#FFE3F1", "#C2186B"),
            theme(6, "فيروزي", "#26CDEB", "#35E3C4", "#F2FFFFFF", "#99FFFFFF", "#07404A", "#3D7E87", "#067C8C"),
            theme(8, "أبيض", "#F2F3F5", "#F2F3F5", "#FFFFFF", "#D6DAE0", "#15181C", "#6B737D", "#1F6FEB"),
            theme(9, "نعناع", "#E6F7EF", "#CDEFE0", "#FFFFFF", "#B5E3CF", "#0F3D2E", "#4E8371", "#10A36F"),
            theme(10, "غروب", "#FF9A5A", "#C2417A", "#40FFFFFF", "#28FFFFFF", "#FFFFFF", "#FFE7D6", "#8E2A63"),
            theme(11, "كحلي", "#0A1020", "#0A1020", "#1C2640", "#141C31", "#E8EEFF", "#8D9BC2", "#4C7DFF"),
            theme(7, "رمضان", "#0B1233", "#1B1650", "#2AFFD675", "#1AFFD675", "#FFE9A8", "#CBB26A", "#B8860B")
        )
    }

    fun getPalette(context: Context): KeyboardThemePalette {
        val id = getThemeId(context)
        if (id != 100) return themes.firstOrNull { it.id == id } ?: themes[0]
        val hsv = floatArrayOf(getInt(context, "hue", 200).toFloat(), 0.6f, 0.35f)
        val dark = Color.HSVToColor(hsv)
        hsv[2] = 0.65f
        val light = Color.HSVToColor(hsv)
        return KeyboardThemePalette(100, "مخصص", dark, c("#33FFFFFF"), c("#22FFFFFF"), Color.WHITE,
            c("#D0E0EA"), light, light, light)
    }
}
