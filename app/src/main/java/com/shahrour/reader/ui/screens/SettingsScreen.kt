package com.shahrour.reader.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.shahrour.reader.data.Backup
import com.shahrour.reader.data.Biometrics
import com.shahrour.reader.data.Library
import com.shahrour.reader.data.Reminders
import com.shahrour.reader.data.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shahrour.reader.data.Sfx

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, onBackup: () -> Unit) {
    val ctx = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showPin by remember { mutableStateOf(false) }
    var pinValue by remember { mutableStateOf(SettingsStore.pin) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("تنظیمات") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { GroupTitle("صدا") }
            item {
                SettingCard {
                    ToggleRow("صدای برنامه (دکمه‌ها و رویدادها)", SettingsStore.sfxEnabled) { v ->
                        SettingsStore.sfxEnabled = v; SettingsStore.save()
                        Sfx.enabled = v
                        if (v) Sfx.on() else Sfx.off()
                    }
                    Text("بلندی صدا: ${(SettingsStore.sfxVolume * 100).toInt()}٪", fontSize = 13.sp)
                    Slider(
                        value = SettingsStore.sfxVolume,
                        onValueChange = { v ->
                            SettingsStore.sfxVolume = v; Sfx.volume = v
                        },
                        onValueChangeFinished = { SettingsStore.save(); Sfx.tap() },
                        valueRange = 0f..1f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = false, onClick = { Sfx.tap() }, label = { Text("لمس", fontSize = 12.sp) })
                        FilterChip(selected = false, onClick = { Sfx.page() }, label = { Text("ورق زدن", fontSize = 12.sp) })
                        FilterChip(selected = false, onClick = { Sfx.success() }, label = { Text("موفقیت", fontSize = 12.sp) })
                        FilterChip(selected = false, onClick = { Sfx.bookmark() }, label = { Text("نشانه", fontSize = 12.sp) })
                    }
                }
            }
            item { GroupTitle("ظاهر برنامه") }
            item {
                SettingCard {
                    Text("تم برنامه", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "سیستم", "light" to "روز", "dark" to "شب", "sepia" to "سپیا").forEach { (k, v) ->
                            FilterChip(selected = SettingsStore.themeMode == k, onClick = {
                                Sfx.tap(); SettingsStore.themeMode = k; SettingsStore.save()
                            }, label = { Text(v, fontSize = 12.sp) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("رنگ تأکید", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("green" to "سبز", "gold" to "طلایی", "blue" to "آبی", "plum" to "بنفش").forEach { (k, v) ->
                            FilterChip(selected = SettingsStore.accent == k, onClick = {
                                Sfx.tap(); SettingsStore.accent = k; SettingsStore.save()
                            }, label = { Text(v, fontSize = 12.sp) })
                        }
                    }
                }
            }

            item { GroupTitle("مطالعه") }
            item {
                SettingCard {
                    Text("حالت مطالعه", fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = SettingsStore.readingMode == "scroll", onClick = {
                            SettingsStore.readingMode = "scroll"; SettingsStore.save()
                        }, label = { Text("اسکرول") })
                        FilterChip(selected = SettingsStore.readingMode == "paged", onClick = {
                            SettingsStore.readingMode = "paged"; SettingsStore.save()
                        }, label = { Text("صفحه‌بندی") })
                    }
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("نمایش ساعت هنگام مطالعه", SettingsStore.showClock) {
                        SettingsStore.showClock = it; SettingsStore.save()
                    }
                    ToggleRow("روشن ماندن صفحه", SettingsStore.keepScreenOn) {
                        SettingsStore.keepScreenOn = it; SettingsStore.save()
                    }
                    ToggleRow("قفل چرخش صفحه", SettingsStore.lockRotation) {
                        SettingsStore.lockRotation = it; SettingsStore.save()
                    }
                    ToggleRow("ورق زدن با لمس دو طرف (راست/چپ)", SettingsStore.tapZones == "lr") {
                        SettingsStore.tapZones = if (it) "lr" else "rl"; SettingsStore.save()
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("روشنایی صفحه در برنامه", fontSize = 13.sp)
                    Slider(
                        value = SettingsStore.brightness,
                        onValueChange = {
                            SettingsStore.brightness = it; SettingsStore.save()
                            com.shahrour.reader.CurrentActivity.weak?.get()?.applyBrightness()
                        },
                        valueRange = -1f..1f
                    )
                }
            }

            item { GroupTitle("هدف و یادآوری") }
            item {
                SettingCard {
                    Text("هدف مطالعهٔ روزانه: ${SettingsStore.dailyGoalMinutes} دقیقه", fontSize = 13.sp)
                    Slider(
                        value = SettingsStore.dailyGoalMinutes.toFloat(),
                        onValueChange = { SettingsStore.dailyGoalMinutes = it.toInt(); SettingsStore.save() },
                        valueRange = 5f..120f
                    )
                    ToggleRow("یادآوری روزانهٔ کتاب‌خوانی", SettingsStore.reminderOn) { on ->
                        SettingsStore.reminderOn = on; SettingsStore.save()
                        if (on) Reminders.schedule(ctx, SettingsStore.reminderHour, SettingsStore.reminderMinute)
                        else Reminders.cancel(ctx)
                    }
                    if (SettingsStore.reminderOn) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("ساعت یادآوری: ${SettingsStore.reminderHour}:${SettingsStore.reminderMinute.toString().padStart(2, '0')}", fontSize = 13.sp)
                            Spacer(Modifier.width(10.dp))
                            Slider(
                                value = SettingsStore.reminderHour.toFloat(),
                                onValueChange = {
                                    SettingsStore.reminderHour = it.toInt(); SettingsStore.save()
                                    Reminders.schedule(ctx, SettingsStore.reminderHour, SettingsStore.reminderMinute)
                                },
                                valueRange = 0f..23f,
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }

            item { GroupTitle("حریم خصوصی") }
            item {
                SettingCard {
                    ToggleRow("قفل برنامه", SettingsStore.appLock) { on ->
                        if (on && SettingsStore.pin.isBlank()) showPin = true
                        SettingsStore.appLock = on; SettingsStore.save()
                    }
                    if (SettingsStore.appLock) {
                        ToggleRow("باز کردن با اثر انگشت", SettingsStore.biometric) { on ->
                            if (on && !Biometrics.available(ctx)) {
                                scope.launch { snackbar.showSnackbar("این دستگاه اثر انگشت ندارد") }
                            } else {
                                SettingsStore.biometric = on; SettingsStore.save()
                            }
                        }
                        TextButton(onClick = { showPin = true }) { Text(if (SettingsStore.pin.isBlank()) "تعیین رمز عبور" else "تغییر رمز عبور") }
                    }
                }
            }

            item { GroupTitle("پشتیبان‌گیری") }
            item {
                SettingCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            scope.launch {
                                val f = withContext(Dispatchers.IO) { Backup.create(ctx) }
                                val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
                                val i = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/zip"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                ctx.startActivity(Intent.createChooser(i, "ذخیرهٔ نسخهٔ پشتیبان"))
                            }
                        }) {
                            Icon(Icons.Filled.Backup, null)
                            Spacer(Modifier.width(6.dp))
                            Text("ساخت پشتیبان")
                        }
                        Button(onClick = onBackup) { Text("بازیابی") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "پشتیبان شامل کتابخانه، یادداشت‌ها و آمار مطالعه است.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { GroupTitle("درباره") }
            item {
                SettingCard {
                    Text("نسخهٔ ۱.۰.۰", fontSize = 13.sp)
                    Text("کتاب‌خوان فارسی — طراحی‌شده برای مطالعهٔ آسان و بی‌تبلیغ", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showPin) {
        var a by remember { mutableStateOf("") }
        var b by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPin = false },
            title = { Text("رمز عبور برنامه") },
            text = {
                Column {
                    OutlinedTextField(a, { a = it }, label = { Text("رمز") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(b, { b = it }, label = { Text("تکرار رمز") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (a.length >= 4 && a == b) {
                        SettingsStore.pin = a; SettingsStore.appLock = true; SettingsStore.save()
                        showPin = false
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showPin = false }) { Text("انصراف") } }
        )
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp))
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = { Sfx.click(); onChange(it) })
    }
}
