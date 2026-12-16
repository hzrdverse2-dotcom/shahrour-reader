package com.shahrour.reader.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.shahrour.reader.R

/** Persian-capable typefaces bundled with the app. */
object AppFonts {
    val vazir = FontFamily(
        Font(R.font.vazirmatn_regular, androidx.compose.ui.text.font.FontWeight.Normal),
        Font(R.font.vazirmatn_bold, androidx.compose.ui.text.font.FontWeight.Bold)
    )
    val noto = FontFamily(
        Font(R.font.noto_naskh_arabic_regular, androidx.compose.ui.text.font.FontWeight.Normal),
        Font(R.font.noto_naskh_arabic_bold, androidx.compose.ui.text.font.FontWeight.Bold)
    )
    val amiri = FontFamily(
        Font(R.font.amiri_regular, androidx.compose.ui.text.font.FontWeight.Normal),
        Font(R.font.amiri_bold, androidx.compose.ui.text.font.FontWeight.Bold)
    )

    fun pick(key: String): FontFamily = when (key) {
        "noto" -> noto
        "amiri" -> amiri
        "system" -> FontFamily.Serif
        else -> vazir
    }

    val options = listOf(
        "vazir" to "وزیرمتن (مدرن)",
        "noto" to "نسخ (رسمی)",
        "amiri" to "امیری (سنتی)",
        "system" to "پیش‌فرض سیستم"
    )
}
