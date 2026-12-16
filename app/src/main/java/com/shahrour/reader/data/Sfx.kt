package com.shahrour.reader.data

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * صداهای برنامه: لمس دکمه، باز/بسته شدن پنجره، ورق زدن، موفقیت، خطا و نشانه‌گذاری.
 * با کلید «صدای برنامه» در تنظیمات خاموش/روشن می‌شود و بلندی آن هم قابل تنظیم است.
 */
object Sfx {
    var enabled by mutableStateOf(true)
    var volume by mutableFloatStateOf(0.7f)

    private var pool: SoundPool? = null
    private val ids = mutableMapOf<String, Int>()
    private var ready = false

    private val names = listOf(
        "sfx_tap", "sfx_click", "sfx_on", "sfx_off",
        "sfx_page", "sfx_open", "sfx_close",
        "sfx_success", "sfx_error", "sfx_bookmark"
    )

    fun init(ctx: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
        sp.setOnLoadCompleteListener { _, _, status -> if (status == 0) ready = true }
        names.forEach { n ->
            val resId = ctx.resources.getIdentifier(n, "raw", ctx.packageName)
            if (resId != 0) ids[n] = sp.load(ctx, resId, 1)
        }
        pool = sp
        enabled = SettingsStore.sfxEnabled
        volume = SettingsStore.sfxVolume
    }

    fun play(name: String, gain: Float = 1f) {
        if (!enabled) return
        val sp = pool ?: return
        val id = ids[name] ?: return
        if (!ready) return
        val v = (volume * gain).coerceIn(0f, 1f)
        sp.play(id, v, v, 1, 0, 1f)
    }

    fun tap() = play("sfx_tap", 0.9f)
    fun click() = play("sfx_click", 0.8f)
    fun on() = play("sfx_on")
    fun off() = play("sfx_off")
    fun page() = play("sfx_page", 0.8f)
    fun open() = play("sfx_open", 0.9f)
    fun close() = play("sfx_close", 0.9f)
    fun success() = play("sfx_success")
    fun error() = play("sfx_error")
    fun bookmark() = play("sfx_bookmark")
}
