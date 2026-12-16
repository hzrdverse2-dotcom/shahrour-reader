package com.shahrour.reader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.ui.theme.AppFonts
import com.shahrour.reader.ui.theme.paletteFor
import java.util.Locale

/** تنظیم هم‌زمان اندازه، رنگ و فونت متن — با پیش‌نمایش زنده در همان پنجره. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextSettingsSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var size by remember { mutableStateOf(SettingsStore.fontSize) }
    var lh by remember { mutableStateOf(SettingsStore.lineHeight) }
    var margin by remember { mutableStateOf(SettingsStore.pageMargin) }
    var spacing by remember { mutableStateOf(SettingsStore.paragraphSpacing) }
    var family by remember { mutableStateOf(SettingsStore.fontFamily) }
    var textColor by remember { mutableStateOf(SettingsStore.textColor) } // Int ARGB, 0 = از تم
    val pal = paletteFor(SettingsStore.readingTheme)

    fun persist() { SettingsStore.save() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("متن کتاب", style = MaterialTheme.typography.titleLarge)

            // پیش‌نمایش زنده
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp)
                    .background(pal.bg, RoundedCornerShape(14.dp))
                    .border(1.dp, pal.line, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "سنت رسولی و سنت نبوی — نمونهٔ متن برای دیدن اندازه و رنگ.",
                    fontFamily = AppFonts.pick(family),
                    fontSize = size.sp,
                    lineHeight = (size * lh).sp,
                    color = if (textColor == 0) pal.text else Color(textColor),
                    textAlign = TextAlign.Justify
                )
            }

            // اندازه
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("اندازه: ${size.toInt()}", fontSize = 12.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    size = (size - 1f).coerceAtLeast(13f); SettingsStore.fontSize = size; persist()
                }) { Text("−", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                TextButton(onClick = {
                    size = (size + 1f).coerceAtMost(40f); SettingsStore.fontSize = size; persist()
                }) { Text("+", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            }
            Slider(value = size, onValueChange = {
                size = it; SettingsStore.fontSize = it; persist()
            }, valueRange = 13f..40f)

            // رنگ متن
            Text("رنگ متن", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ColorDot(pal.text, textColor == 0) {
                    textColor = 0; SettingsStore.textColor = 0; persist()
                }
                listOf(
                    0xFF1A1A1A.toInt(), 0xFF4A2E1A.toInt(), 0xFF1B3A2F.toInt(), 0xFF5C1A1A.toInt(),
                    0xFF0B3D6B.toInt(), 0xFF3B1F52.toInt(), 0xFFFFFFFF.toInt(), 0xFFE8C87E.toInt()
                ).forEach { c ->
                    ColorDot(Color(c), textColor == c) {
                        textColor = c; SettingsStore.textColor = c; persist()
                    }
                }
            }

            // فونت
            Spacer(Modifier.height(10.dp))
            Text("فونت", fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppFonts.options.forEach { (k, v) ->
                    FilterChip(selected = family == k, onClick = {
                        family = k; SettingsStore.fontFamily = k; persist()
                    }, label = { Text(v, fontSize = 11.sp) })
                }
            }

            // فاصلهٔ خطوط و حاشیه
            Spacer(Modifier.height(10.dp))
            Text("فاصلهٔ خطوط: ${String.format(Locale.US, "%.1f", lh)}", fontSize = 12.sp)
            Slider(value = lh, onValueChange = {
                lh = it; SettingsStore.lineHeight = it; persist()
            }, valueRange = 1.2f..2.6f)
            Text("فاصلهٔ پاراگراف‌ها", fontSize = 12.sp)
            Slider(value = spacing, onValueChange = {
                spacing = it; SettingsStore.paragraphSpacing = it; persist()
            }, valueRange = 0.2f..2.0f)
            Text("حاشیهٔ صفحه: ${margin.toInt()}", fontSize = 12.sp)
            Slider(value = margin, onValueChange = {
                margin = it; SettingsStore.pageMargin = it; persist()
            }, valueRange = 8f..48f)

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {
                    size = 18f; lh = 1.9f; margin = 20f; spacing = 0.8f; family = "vazir"; textColor = 0
                    SettingsStore.fontSize = size; SettingsStore.lineHeight = lh
                    SettingsStore.pageMargin = margin; SettingsStore.paragraphSpacing = spacing
                    SettingsStore.fontFamily = family; SettingsStore.textColor = 0
                    persist()
                }, label = { Text("بازگشت به پیش‌فرض") })
                AssistChip(onClick = onDismiss, label = { Text("بستن") })
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .background(color, CircleShape)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable { onClick() }
    )
}
