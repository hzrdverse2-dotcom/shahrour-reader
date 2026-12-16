package com.shahrour.reader.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * All user settings, persisted in SharedPreferences.
 * Reading settings can be global or per-book (bookId suffix).
 */
object SettingsStore {
    private lateinit var prefs: SharedPreferences

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("settings", Context.MODE_PRIVATE)
        load()
    }

    // ---------- App-wide appearance ----------
    var themeMode by mutableStateOf("system")        // system | light | dark | sepia
    var accent by mutableStateOf("green")            // green | gold | blue | plum
    var libraryView by mutableStateOf("grid")        // grid | list
    var sortOrder by mutableStateOf("recent")        // recent | title | author | progress
    var appLock by mutableStateOf(false)
    var biometric by mutableStateOf(false)
    var pin by mutableStateOf("")
    var dailyGoalMinutes by mutableStateOf(20)
    var reminderHour by mutableStateOf(21)
    var reminderMinute by mutableStateOf(0)
    var reminderOn by mutableStateOf(false)

    // ---------- Reading appearance (defaults; per-book overrides) ----------
    var fontSize by mutableStateOf(19f)
    var lineHeight by mutableStateOf(1.9f)
    var paragraphSpacing by mutableStateOf(0.9f)
    var pageMargin by mutableStateOf(20f)
    var fontFamily by mutableStateOf("vazir")        // vazir | noto | amiri | system
    var readingTheme by mutableStateOf("sepia")      // light | dark | sepia | night-paper
    var readingMode by mutableStateOf("scroll")
    var pageDirection by mutableStateOf("horizontal")   // horizontal | vertical      // scroll | paged
    var textColor by mutableStateOf(0)               // 0 = from theme, else ARGB
    var pageAnim by mutableStateOf("slide")          // slide | curl | fade | none
    var showClock by mutableStateOf(true)
    var keepScreenOn by mutableStateOf(false)
    var lockRotation by mutableStateOf(false)
    var tapZones by mutableStateOf("lr")             // lr | rl | scroll
    var brightness by mutableStateOf(-1f)            // -1 = follow system
    var tapToZoom by mutableStateOf(true)
    var readingBgImage by mutableStateOf("")         // uri of custom background

    // ---------- TTS ----------
    var ttsSpeed by mutableStateOf(1.0f)
    var ttsPitch by mutableStateOf(1.0f)
    var ttsAutoScroll by mutableStateOf(true)
    var sfxEnabled by mutableStateOf(true)
    var sfxVolume by mutableFloatStateOf(0.7f)

    private val perBook = HashMap<String, Boolean>()

    private fun b(k: String) = prefs.getBoolean(k, false)
    private fun f(k: String, d: Float) = prefs.getFloat(k, d)
    private fun s(k: String, d: String) = prefs.getString(k, d) ?: d
    private fun i(k: String, d: Int) = prefs.getInt(k, d)

    private fun load() {
        themeMode = s("themeMode", "system")
        accent = s("accent", "green")
        libraryView = s("libraryView", "grid")
        sortOrder = s("sortOrder", "recent")
        appLock = b("appLock")
        biometric = b("biometric")
        pin = s("pin", "")
        dailyGoalMinutes = i("dailyGoal", 20)
        reminderHour = i("reminderHour", 21)
        reminderMinute = i("reminderMinute", 0)
        reminderOn = b("reminderOn")
        fontSize = f("fontSize", 19f)
        lineHeight = f("lineHeight", 1.9f)
        paragraphSpacing = f("paragraphSpacing", 0.9f)
        pageMargin = f("pageMargin", 20f)
        fontFamily = s("fontFamily", "vazir")
        readingTheme = s("readingTheme", "sepia")
        readingMode = s("readingMode", "scroll")
        pageDirection = s("pageDirection", "horizontal")
        directionChannel.value = pageDirection
        textColor = i("textColor", 0)
        pageAnim = s("pageAnim", "slide")
        showClock = prefs.getBoolean("showClock", true)
        keepScreenOn = b("keepScreenOn")
        lockRotation = b("lockRotation")
        tapZones = s("tapZones", "lr")
        brightness = f("brightness", -1f)
        tapToZoom = prefs.getBoolean("tapToZoom", true)
        readingBgImage = s("readingBgImage", "")
        ttsSpeed = f("ttsSpeed", 1.0f)
        ttsPitch = f("ttsPitch", 1.0f)
        ttsAutoScroll = prefs.getBoolean("ttsAutoScroll", true)
        sfxEnabled = prefs.getBoolean("sfxEnabled", true)
        sfxVolume = prefs.getFloat("sfxVolume", 0.55f)
    }

    private val directionChannel = kotlinx.coroutines.flow.MutableStateFlow("horizontal")

    /** جریان تغییر جهت، تا صفحهٔ خواندن بی‌درنگ عوض شود. */
    val pageDirectionFlow: kotlinx.coroutines.flow.StateFlow<String> get() = directionChannel

    fun save() {
        directionChannel.value = pageDirection
        prefs.edit()
            .putString("themeMode", themeMode)
            .putString("accent", accent)
            .putString("libraryView", libraryView)
            .putString("sortOrder", sortOrder)
            .putBoolean("appLock", appLock)
            .putBoolean("biometric", biometric)
            .putString("pin", pin)
            .putInt("dailyGoal", dailyGoalMinutes)
            .putInt("reminderHour", reminderHour)
            .putInt("reminderMinute", reminderMinute)
            .putBoolean("reminderOn", reminderOn)
            .putFloat("fontSize", fontSize)
            .putFloat("lineHeight", lineHeight)
            .putFloat("paragraphSpacing", paragraphSpacing)
            .putFloat("pageMargin", pageMargin)
            .putString("fontFamily", fontFamily)
            .putString("readingTheme", readingTheme)
            .putString("readingMode", readingMode)
            .putString("pageDirection", pageDirection)
            .putInt("textColor", textColor)
            .putString("pageAnim", pageAnim)
            .putBoolean("showClock", showClock)
            .putBoolean("keepScreenOn", keepScreenOn)
            .putBoolean("lockRotation", lockRotation)
            .putString("tapZones", tapZones)
            .putFloat("brightness", brightness)
            .putBoolean("tapToZoom", tapToZoom)
            .putString("readingBgImage", readingBgImage)
            .putFloat("ttsSpeed", ttsSpeed)
            .putFloat("ttsPitch", ttsPitch)
            .putBoolean("ttsAutoScroll", ttsAutoScroll)
            .putBoolean("sfxEnabled", sfxEnabled)
            .putFloat("sfxVolume", sfxVolume)
            .apply()
    }

    // ---- per-book style overrides ----
    fun hasOwnStyle(bookId: String) = perBook[bookId] == true

    fun saveBookStyle(bookId: String, size: Float, lh: Float, theme: String, font: String) {
        prefs.edit()
            .putFloat("bs_${bookId}_size", size)
            .putFloat("bs_${bookId}_lh", lh)
            .putString("bs_${bookId}_theme", theme)
            .putString("bs_${bookId}_font", font)
            .putBoolean("bs_${bookId}_on", true)
            .apply()
        perBook[bookId] = true
    }

    fun clearBookStyle(bookId: String) {
        prefs.edit().putBoolean("bs_${bookId}_on", false).apply()
        perBook[bookId] = false
    }

    fun applyBookStyle(bookId: String): Boolean {
        if (!prefs.getBoolean("bs_${bookId}_on", false)) {
            perBook[bookId] = false
            return false
        }
        fontSize = prefs.getFloat("bs_${bookId}_size", fontSize)
        lineHeight = prefs.getFloat("bs_${bookId}_lh", lineHeight)
        readingTheme = prefs.getString("bs_${bookId}_theme", readingTheme) ?: readingTheme
        fontFamily = prefs.getString("bs_${bookId}_font", fontFamily) ?: fontFamily
        perBook[bookId] = true
        return true
    }
}
