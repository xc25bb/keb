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
    val previewBubbleColor: Int
)

object KeyboardPrefs {
    private const val PREFS_NAME = "kb_prefs"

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

    fun getKeyTextSizeSp(context: Context): Float = when (getFontSize(context)) {
        0 -> 15f
        2 -> 20f
        else -> 17.5f
    }

    fun getSubTextSizeSp(context: Context): Float = when (getFontSize(context)) {
        0 -> 8.5f
        2 -> 11f
        else -> 9.5f
    }

    fun getThemeId(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getInt("theme", 0)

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

    fun getPalette(context: Context): KeyboardThemePalette {
        return when (getThemeId(context)) {
            1 -> KeyboardThemePalette(
                id = 1,
                name = "زمردي",
                backgroundColor = Color.parseColor("#0C1A18"),
                keyColor = Color.parseColor("#17302C"),
                specialKeyColor = Color.parseColor("#102421"),
                textColor = Color.parseColor("#E8F7F2"),
                subTextColor = Color.parseColor("#7FB5A6"),
                accentColor = Color.parseColor("#12A884"),
                previewBubbleColor = Color.parseColor("#0E8F70")
            )
            2 -> KeyboardThemePalette(
                id = 2,
                name = "ليلي بنفسجي",
                backgroundColor = Color.parseColor("#12121C"),
                keyColor = Color.parseColor("#26263D"),
                specialKeyColor = Color.parseColor("#1A1A2B"),
                textColor = Color.parseColor("#EEEEFA"),
                subTextColor = Color.parseColor("#9A9AC0"),
                accentColor = Color.parseColor("#7C6CFF"),
                previewBubbleColor = Color.parseColor("#6656E8")
            )
            else -> KeyboardThemePalette(
                id = 0,
                name = "فجر فاتح",
                backgroundColor = Color.parseColor("#ECEEF6"),
                keyColor = Color.parseColor("#FFFFFF"),
                specialKeyColor = Color.parseColor("#D5D9EA"),
                textColor = Color.parseColor("#161A2E"),
                subTextColor = Color.parseColor("#6B7192"),
                accentColor = Color.parseColor("#5B4CF0"),
                previewBubbleColor = Color.parseColor("#4A3CD6")
            )
        }
    }
}
