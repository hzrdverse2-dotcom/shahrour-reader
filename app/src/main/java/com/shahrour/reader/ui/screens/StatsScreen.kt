package com.shahrour.reader.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.Library
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(bookId: String?, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    val sessions = remember { Library.allSessions() }
    val todayStart = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todaySecs = sessions.filter { it.startedAt >= todayStart }.sumOf { it.seconds }
    val weekStart = todayStart - 6 * 86_400_000L
    val weekSecs = sessions.filter { it.startedAt >= weekStart }.sumOf { it.seconds }
    val totalSecs = sessions.sumOf { it.seconds }
    val goal = com.shahrour.reader.data.SettingsStore.dailyGoalMinutes * 60

    val book = bookId?.let { Library.find(it) }
    val shownBooks = remember(q, Library.books.size) {
        Library.books.filter { q.isBlank() || it.title.contains(q, true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("آمار مطالعه") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("امروز", formatDuration(todaySecs), Modifier.weight(1f))
                    StatCard("۷ روز اخیر", formatDuration(weekSecs), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("مجموع", formatDuration(totalSecs), Modifier.weight(1f))
                    StatCard("هدف روزانه", "${goal / 60} دقیقه", Modifier.weight(1f))
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("پیشرفت امروز نسبت به هدف", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { if (goal == 0) 0f else (todaySecs.toFloat() / goal).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("${formatDuration(todaySecs)} از ${goal / 60} دقیقه", fontSize = 12.sp)
                    }
                }
            }
            if (book != null) {
                item {
                    val b = book
                    val remaining = ((1f - b.progress).coerceAtLeast(0f) * b.totalChars).toInt()
                    val minutesLeft = remaining / 900 // ~900 chars per minute
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(b.title, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("پیشرفت: ${(b.progress * 100).toInt()}٪", fontSize = 13.sp)
                            Text("صفحه‌های خوانده‌شده در جلسات: ${b.pagesRead}", fontSize = 13.sp)
                            if (minutesLeft > 0) Text("زمان تقریبی باقی‌مانده: حدود ${minutesLeft} دقیقه", fontSize = 13.sp)
                        }
                    }
                }
            }
            item { Text("کتاب‌ها", style = MaterialTheme.typography.titleMedium) }
            items(shownBooks) { b ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(
                                    "${(b.progress * 100).toInt()}٪ • ${if (b.lastOpenedAt > 0) SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(b.lastOpenedAt)) else "خوانده نشده"}",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("${b.pagesRead} صفحه", fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { b.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return when {
        h > 0 -> "$h ساعت و $m دقیقه"
        m > 0 -> "$m دقیقه"
        else -> "$seconds ثانیه"
    }
}
