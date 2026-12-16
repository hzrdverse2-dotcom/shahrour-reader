package com.shahrour.reader.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * کارهای یک صفحه: ویرایش متن آن، کپی، ارسال تصویر صفحه، اشتراک‌گذاری متن.
 * متن ویرایش‌شده در «یادداشت‌های صفحه» ذخیره می‌شود و در همین پنجره خوانده می‌شود.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageActionsSheet(
    pageNumber: Int,
    pageText: String,
    bookTitle: String,
    onShareImage: () -> Unit,
    onDismiss: () -> Unit
) {
    var pageTint by remember { mutableStateOf(0) }

    val ctx = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val savedKey = "page_edit_$pageNumber"
    val prefs = remember { ctx.getSharedPreferences("page_edits", Context.MODE_PRIVATE) }
    var edited by remember { mutableStateOf(prefs.getString(savedKey, pageText) ?: pageText) }
    var saved by remember { mutableStateOf(prefs.contains(savedKey)) }

    fun copy(t: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("book", t))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .padding(horizontal = 18.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("صفحهٔ $pageNumber", style = MaterialTheme.typography.titleLarge)
            Text(
                "متن این صفحه را می‌توانید ویرایش یا کپی کنید، تصویر صفحه را بفرستید یا متن را به اشتراک بگذارید.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = edited,
                onValueChange = { edited = it },
                minLines = 6,
                label = { Text("متن صفحه (قابل ویرایش)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    prefs.edit().putString(savedKey, edited).apply()
                    saved = true
                }) { Text("ذخیرهٔ ویرایش") }
                OutlinedButton(onClick = { copy(edited) }) { Text("کپی متن") }
            }
            if (saved) {
                TextButton(onClick = {
                    prefs.edit().remove(savedKey).apply()
                    edited = pageText
                    saved = false
                }) { Text("بازگرداندن متن اصلی") }
            }
            Spacer(Modifier.height(12.dp))
            Text("رنگ متن صفحه", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    0xFFFFFFFF.toInt(), 0xFFFFF3D6.toInt(), 0xFFE7F3E3.toInt(),
                    0xFFE3EEF8.toInt(), 0xFFFBE3E7.toInt()
                ).forEach { c ->
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .padding(top = 4.dp)
                            .size(30.dp)
                            .background(androidx.compose.ui.graphics.Color(c), androidx.compose.foundation.shape.CircleShape)
                            .clickable { pageTint = c }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (pageTint == 0) "رنگ پیش‌فرض تصویر" else "رنگ برگزیده روی تصویر اعمال می‌شود",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onShareImage) { Text("ارسال تصویر صفحه") }
                OutlinedButton(onClick = {
                    val i = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "«$bookTitle» — صفحهٔ $pageNumber\n\n$edited")
                    }
                    ctx.startActivity(Intent.createChooser(i, "اشتراک‌گذاری متن صفحه"))
                }) { Text("اشتراک متن") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
