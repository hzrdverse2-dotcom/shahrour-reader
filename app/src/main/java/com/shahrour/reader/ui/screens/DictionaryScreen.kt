package com.shahrour.reader.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.net.URLEncoder

/** Small built-in Persian dictionary + online translation hand-off. */
object MiniDict {
    private val entries = listOf(
        "سنت" to "راه و روش؛ در این کتاب: آنچه از پیامبر (ص) در گفتار و کردار نقل شده است.",
        "رسالت" to "پیام‌رسانی وحی الهی؛ مقامی که پیامبر پیام خدا را به مردم ابلاغ می‌کند.",
        "نبوت" to "مقام دریافت وحی و رهبری جامعه؛ در این کتاب از مقام رسالت جدا می‌شود.",
        "حدیث" to "سخنی که به پیامبر (ص) یا معصومان نسبت داده شده است.",
        "اجتهاد" to "کوشش آگاهانه برای استنباط حکم از منابع، با توجه به شرایط زمان و مکان.",
        "تنزیل" to "فرود آوردن وحی؛ در این کتاب مراد قرآن کریم است.",
        "تشریع" to "قانون‌گذاری الهی در حلال و حرام.",
        "شعائر" to "آیین‌های عبادی آشکار مانند نماز، روزه، زکات و حج.",
        "ظرفی" to "وابسته به ظرف زمان و مکان؛ ناظر به شرایط تاریخی.",
        "ثوابت" to "امور تغییرناپذیر و ابدی.",
        "متغیرات" to "اموری که با تغییر زمان و شرایط دگرگون می‌شوند.",
        "حکمت" to "در این کتاب: سنت رسولی؛ دانش و فرزانگی برخاسته از وحی.",
        "عصمت" to "پاک‌بودن از گناه و خطا.",
        "قصص" to "داستان‌ها؛ در این کتاب «قصص محمدی» یعنی سرگذشت و سیرهٔ پیامبر.",
        "امت" to "جامعهٔ مؤمنان.",
        "فقیه" to "دانشمند دین که در احکام شرعی اجتهاد می‌کند.",
        "نسخ" to "برداشتن حکم پیشین با حکم تازه.",
        "وحی" to "پیام الهی که بر پیامبر فرود می‌آید."
    )

    fun lookup(word: String): Pair<String, String>? {
        val w = word.trim().replace("ی", "ی").replace("ک", "ک")
        return entries.firstOrNull { it.first == w || w.startsWith(it.first) || it.first.startsWith(w) }
    }

    fun suggestions(prefix: String): List<Pair<String, String>> =
        if (prefix.isBlank()) entries.take(8) else entries.filter { it.first.contains(prefix) }.take(10)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(initial: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var word by remember { mutableStateOf(initial.trim()) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val hit = remember(word) { MiniDict.lookup(word) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("واژه‌نامه") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier
                .padding(pad)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("واژه") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        if (hit != null) {
                            Text(hit.first, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(8.dp))
                            Text(hit.second, fontSize = 14.sp, lineHeight = 24.sp)
                        } else {
                            Text("واژه در واژه‌نامهٔ داخلی نیست.", fontWeight = FontWeight.SemiBold)
                            Text(
                                "می‌توانید معنی آن را در واژه‌نامه‌های آنلاین جست‌وجو کنید.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                val q = URLEncoder.encode(word, "UTF-8")
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.vajehyab.com/?q=$q")))
                            }) {
                                Icon(Icons.Filled.Language, null)
                                Spacer(Modifier.width(6.dp))
                                Text("واژه‌یاب")
                            }
                            Button(onClick = {
                                val q = URLEncoder.encode(word, "UTF-8")
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://fa.wiktionary.org/wiki/$q")))
                            }) {
                                Text("ویکی‌واژه")
                            }
                        }
                    }
                }
            }
            item { Text("واژه‌های کتاب", style = MaterialTheme.typography.titleMedium) }
            item {
                Column {
                    MiniDict.suggestions(word).forEach { (k, v) ->
                        Card(
                            onClick = { word = k },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(k, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(v, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslateScreen(initial: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(initial) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("ترجمه") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }
            )
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                "متن انتخاب‌شده را می‌توانید با سرویس‌های ترجمه باز کنید.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("متن") },
                minLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val q = URLEncoder.encode(text, "UTF-8")
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/?sl=fa&tl=en&text=$q")))
                }) { Text("ترجمه به انگلیسی") }
                Button(onClick = {
                    val q = URLEncoder.encode(text, "UTF-8")
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/?sl=fa&tl=ar&text=$q")))
                }) { Text("به عربی") }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("text", text))
                    scope.launch { snackbar.showSnackbar("کپی شد") }
                }) {
                    Icon(Icons.Filled.ContentCopy, null)
                    Spacer(Modifier.width(6.dp))
                    Text("کپی")
                }
                Button(onClick = {
                    val i = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    ctx.startActivity(Intent.createChooser(i, "اشتراک‌گذاری"))
                }) { Text("اشتراک") }
            }
            Spacer(Modifier.height(18.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("یادداشت", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        "ترجمه و خلاصه‌سازی با هوش مصنوعی در این نسخه به‌صورت آنلاین و با انتخاب خودتان باز می‌شود؛ هیچ متنی بدون اقدام شما ارسال نمی‌شود.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
