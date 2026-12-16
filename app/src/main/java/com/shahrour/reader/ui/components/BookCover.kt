package com.shahrour.reader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahrour.reader.data.Book

private val coverGradients = listOf(
    Color(0xFF1B3A2F) to Color(0xFF2F6B52),
    Color(0xFF3B2E1E) to Color(0xFF6B4A24),
    Color(0xFF2B2F4A) to Color(0xFF4C557F),
    Color(0xFF4A2530) to Color(0xFF7B3F5E),
    Color(0xFF25303A) to Color(0xFF44586B)
)

@Composable
fun BookCover(book: Book, modifier: Modifier = Modifier, showTitle: Boolean = true) {
    val (c1, c2) = coverGradients[(book.id.hashCode().let { if (it < 0) -it else it }) % coverGradients.size]
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.linearGradient(listOf(c1, c2)))
    ) {
        if (showTitle) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.35f)
                        .height(2.dp)
                        .background(Color(0x88E8C87E), RoundedCornerShape(2.dp))
                )
                Box(Modifier.height(10.dp))
                Text(
                    text = book.title,
                    color = Color(0xFFF3E6C8),
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                if (book.author.isNotBlank()) {
                    Box(Modifier.height(6.dp))
                    Text(
                        text = book.author,
                        color = Color(0xCCF3E6C8),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(6.dp)
                .background(Color(0x22000000))
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 8.dp)
    )
}
