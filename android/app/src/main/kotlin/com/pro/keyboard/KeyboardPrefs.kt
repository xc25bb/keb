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

    fun getKeyHeightPx(context: Context): Int = when (getKeyboardSize(context)) {
        0 -> 96
        2 -> 132
        else -> 114
    }

    fun getTopBarHeightPx(context: Context): Int = when (getKeyboardSize(context)) {
        0 -> 72
        2 -> 94
        else -> 82
    }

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
                name = "أسود ذهبي",
                backgroundColor = Color.parseColor("#14120E"),
                keyColor = Color.parseColor("#26221A"),
                specialKeyColor = Color.parseColor("#383020"),
                textColor = Color.parseColor("#F5D77F"),
                subTextColor = Color.parseColor("#C9A646"),
                accentColor = Color.parseColor("#D4AF37"),
                previewBubbleColor = Color.parseColor("#B8860B")
            )
            2 -> KeyboardThemePalette(
                id = 2,
                name = "أسود بسيط",
                backgroundColor = Color.parseColor("#181A1F"),
                keyColor = Color.parseColor("#2A2E37"),
                specialKeyColor = Color.parseColor("#20242B"),
                textColor = Color.parseColor("#F1F5F9"),
                subTextColor = Color.parseColor("#94A3B8"),
                accentColor = Color.parseColor("#1E88E5"),
                previewBubbleColor = Color.parseColor("#1976D2")
            )
            else -> KeyboardThemePalette(
                id = 0,
                name = "سماوي iOS",
                backgroundColor = Color.parseColor("#E6EAF0"),
                keyColor = Color.parseColor("#FFFFFF"),
                specialKeyColor = Color.parseColor("#CBD2DC"),
                textColor = Color.parseColor("#111827"),
                subTextColor = Color.parseColor("#64748B"),
                accentColor = Color.parseColor("#1E88E5"),
                previewBubbleColor = Color.parseColor("#1E88E5")
            )
        }
    }
}
