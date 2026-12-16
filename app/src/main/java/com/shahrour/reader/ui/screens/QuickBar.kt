package com.shahrour.reader.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.SettingsStore
import com.shahrour.reader.data.Sfx

/** نوار باریک بالای صفحه: همهٔ تنظیمات با یک لمس، بدون بستن کتاب. */
@Composable
fun QuickBar(
    isImage: Boolean,
    onStyle: () -> Unit,
    onTextMode: () -> Unit,
    onToc: () -> Unit,
    onSearch: () -> Unit,
    onAnnotations: () -> Unit,
    onSettings: () -> Unit
) {
    val themes = listOf("light" to "روز", "sepia" to "سپیا", "dark" to "شب", "night-paper" to "کاغذی")
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shadowElevation = 3.dp,
        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // تغییر سریع تم مطالعه
            themes.forEach { (k, v) ->
                AssistChip(
                    onClick = { Sfx.tap(); SettingsStore.readingTheme = k; SettingsStore.save() },
                    label = { Text(v, fontSize = 11.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (SettingsStore.readingTheme == k)
                            MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.size(width = 62.dp, height = 32.dp)
                )
            }
            ChipButton("متن و رنگ", Icons.Filled.FormatSize, onStyle)
            ChipButton("فونت", Icons.Filled.TextFields, onStyle)
            ChipButton("روشنایی", Icons.Filled.LightMode, onStyle)
            ChipButton(
                if (SettingsStore.pageDirection == "vertical") "افقی" else "عمودی",
                Icons.Filled.SwapVert,
                onTextMode
            )
            ChipButton("فهرست", Icons.Filled.List, onToc)
            ChipButton("جست‌وجو", Icons.Filled.Search, onSearch)
            ChipButton("یادداشت", Icons.Filled.Bookmarks, onAnnotations)
            ChipButton("تنظیمات", Icons.Filled.Settings, onSettings)
        }
    }
}

@Composable
private fun ChipButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    AssistChip(
        onClick = { Sfx.tap(); onClick() },
        label = { Text(label, fontSize = 11.sp) },
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) },
        modifier = Modifier.height(32.dp)
    )
}
