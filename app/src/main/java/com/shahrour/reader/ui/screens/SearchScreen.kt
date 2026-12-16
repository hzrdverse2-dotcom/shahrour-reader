package com.shahrour.reader.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.shahrour.reader.data.BookContent
import com.shahrour.reader.data.BookText
import com.shahrour.reader.data.Library
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SearchHit(val chapter: Int, val chapterTitle: String, val text: String, val snippet: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(bookId: String?, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        if (query.length < 2) {
            hits = emptyList(); searched = false; return@LaunchedEffect
        }
        busy = true
        val q = query
        val books = if (bookId != null) listOfNotNull(Library.find(bookId)) else Library.books.toList()
        val found = withContext(Dispatchers.Default) {
            val out = ArrayList<SearchHit>()
            for (b in books) {
                val text: BookText = try {
                    BookContent.load(ctx, b)
                } catch (t: Throwable) {
                    continue
                }
                text.chapters.forEachIndexed { ci, ch ->
                    for (p in ch.paragraphs) {
                        var idx = p.text.indexOf(q, ignoreCase = true)
                        while (idx >= 0 && out.size < 300) {
                            val from = (idx - 45).coerceAtLeast(0)
                            val to = (idx + q.length + 60).coerceAtMost(p.text.length)
                            val snip = (if (from > 0) "…" else "") + p.text.substring(from, to) + (if (to < p.text.length) "…" else "")
                            out.add(SearchHit(ci, if (books.size > 1) "${b.title} — ${ch.title}" else ch.title, p.text, snip))
                            idx = p.text.indexOf(q, idx + 1, ignoreCase = true)
                        }
                    }
                }
            }
            out
        }
        hits = found
        busy = false
        searched = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (bookId == null) "جست‌وجو در کتابخانه" else "جست‌وجو در متن کتاب") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("واژه یا عبارت…") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            if (busy) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (searched && hits.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("نتیجه‌ای یافت نشد", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                if (hits.isNotEmpty()) {
                    Text(
                        "${hits.size} نتیجه",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(hits) { h ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(h.chapterTitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(4.dp))
                                Text(h.snippet, fontSize = 13.sp, lineHeight = 22.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
