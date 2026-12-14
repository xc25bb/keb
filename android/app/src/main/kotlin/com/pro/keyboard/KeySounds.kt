package com.pro.keyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool

object KeySounds {
    val names = listOf("صوت النظام", "نقرة", "فقاعة", "ناعم", "آلة كاتبة", "فقاعة ماء", "خشبي", "قطرة", "تنبيه")
    private val files = listOf(R.raw.key_click, R.raw.key_pop, R.raw.key_soft, R.raw.key_typer,
        R.raw.key_bubble, R.raw.key_wood, R.raw.key_drop, R.raw.key_beep)
    private var pool: SoundPool? = null
    private var ids: List<Int> = emptyList()

    fun load(context: Context) {
        if (pool != null) return
        val created = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build()).build()
        ids = files.map { created.load(context.applicationContext, it, 1) }
        pool = created
    }

    fun play(context: Context) {
        val volume = KeyboardPrefs.getInt(context, "sound", 40) / 100f
        if (volume <= 0f) return
        val type = KeyboardPrefs.getInt(context, "soundType", 0)
        if (type == 0) {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
                .playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
            return
        }
        load(context)
        ids.getOrNull(type - 1)?.let { pool?.play(it, volume, volume, 1, 0, 1f) }
    }
}
