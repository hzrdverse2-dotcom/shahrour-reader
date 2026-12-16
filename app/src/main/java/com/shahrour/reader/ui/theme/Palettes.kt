package com.shahrour.reader.ui.theme

import androidx.compose.ui.graphics.Color

data class Palette(
    val bg: Color,
    val surface: Color,
    val primary: Color,
    val onPrimary: Color,
    val text: Color,
    val muted: Color,
    val line: Color,
    val dark: Boolean
)

val readingLight = Palette(
    bg = Color(0xFFFFFDF8), surface = Color(0xFFF5F1E8), primary = Color(0xFF1B3A2F),
    onPrimary = Color(0xFFFFFFFF), text = Color(0xFF1E2321), muted = Color(0xFF6B7269),
    line = Color(0xFFE2DCCD), dark = false
)

val readingSepia = Palette(
    bg = Color(0xFFF4EAD5), surface = Color(0xFFEADFC5), primary = Color(0xFF6B4A24),
    onPrimary = Color(0xFFFFF7E8), text = Color(0xFF3B2E1E), muted = Color(0xFF8A775A),
    line = Color(0xFFDCCDAC), dark = false
)

val readingDark = Palette(
    bg = Color(0xFF121513), surface = Color(0xFF1C211E), primary = Color(0xFF8FD3B3),
    onPrimary = Color(0xFF10201A), text = Color(0xFFDCE3DE), muted = Color(0xFF93A199),
    line = Color(0xFF2A312D), dark = true
)

val readingNight = Palette(
    bg = Color(0xFF1A1409), surface = Color(0xFF241B0D), primary = Color(0xFFE8C87E),
    onPrimary = Color(0xFF241B0D), text = Color(0xFFD8C7A4), muted = Color(0xFF9A8A6D),
    line = Color(0xFF342A18), dark = true
)

fun paletteFor(name: String): Palette = when (name) {
    "light" -> readingLight
    "sepia" -> readingSepia
    "night-paper" -> readingNight
    else -> readingDark
}

fun accentColor(name: String): Color = when (name) {
    "gold" -> Color(0xFFC9A227)
    "blue" -> Color(0xFF2C6E9B)
    "plum" -> Color(0xFF7B3F5E)
    else -> Color(0xFF1B6B4F)
}

fun accentColorDark(name: String): Color = when (name) {
    "gold" -> Color(0xFFE8C87E)
    "blue" -> Color(0xFF8FC1E3)
    "plum" -> Color(0xFFD6A0BC)
    else -> Color(0xFF7FD1AC)
}

val HighlightColors = listOf(
    0xFFFFE082.toInt(), 0xFFA5D6A7.toInt(), 0xFF90CAF9.toInt(),
    0xFFF48FB1.toInt(), 0xFFFFAB91.toInt(), 0xFFCE93D8.toInt()
)
