package com.ting.rssreader.ui.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ting.rssreader.ui.feed.LoadingState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(
    viewModel: DetailViewModel,
    onBack: () -> Unit
) {
    val article by viewModel.article.collectAsState()
    val context = LocalContext.current
    // 正文字号可调，方便不同阅读习惯；范围 13~24sp
    var bodySize by rememberSaveable { mutableStateOf(17f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("文章详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = { bodySize = (bodySize - 1f).coerceAtLeast(13f) }) {
                        Text("A-", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(onClick = { bodySize = (bodySize + 1f).coerceAtMost(24f) }) {
                        Text("A+", style = MaterialTheme.typography.labelLarge)
                    }
                    article?.let { a ->
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, a.title)
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    listOf(a.title, a.link).filter { it.isNotBlank() }.joinToString("\n")
                                )
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "分享文章")) }
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "分享")
                        }
                        IconButton(onClick = { viewModel.toggleStar(!a.isStarred) }) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "收藏",
                                tint = if (a.isStarred) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        val current = article
        if (current == null) {
            LoadingState(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = current.title,
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = listOf(current.author, formatDate(current.pubDate))
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = current.content.ifBlank { current.summary.ifBlank { "（暂无正文，离线缓存缺失）" } },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = bodySize.sp, lineHeight = (bodySize * 1.6f).sp)
            )
            if (current.link.isNotBlank()) {
                Spacer(Modifier.height(24.dp))
                Button(onClick = {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(current.link))
                        context.startActivity(intent)
                    }
                }) {
                    Text("在浏览器打开原文")
                }
            }
        }
    }
}

private fun formatDate(time: Long): String {
    if (time <= 0) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(time))
}
