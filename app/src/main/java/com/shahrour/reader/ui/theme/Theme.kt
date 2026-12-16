package com.shahrour.reader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.SettingsStore

@Composable
fun ReaderTheme(content: @Composable () -> Unit) {
    val mode = SettingsStore.themeMode
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        "sepia" -> false
        else -> isSystemInDarkTheme()
    }
    val primary = if (dark) accentColorDark(SettingsStore.accent) else accentColor(SettingsStore.accent)
    val scheme = if (dark) darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF0F1512),
        primaryContainer = Color(0xFF243029),
        secondary = Color(0xFF9BC7B0),
        background = Color(0xFF0F1211),
        surface = Color(0xFF161A18),
        surfaceVariant = Color(0xFF212825),
        onSurface = Color(0xFFE4EAE6),
        onSurfaceVariant = Color(0xFFA9B5AE),
        outline = Color(0xFF3A4640)
    ) else lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE3F0E9),
        secondary = Color(0xFF5A7D6C),
        background = Color(0xFFFAF9F5),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF0EEE6),
        onSurface = Color(0xFF1B211E),
        onSurfaceVariant = Color(0xFF5B665F),
        outline = Color(0xFFD7D3C6)
    )

    val typography = Typography(
        displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp),
        headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp),
        bodyLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 26.sp),
        bodyMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 22.sp),
        labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    )

    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
