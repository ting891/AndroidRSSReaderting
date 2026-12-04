package com.ting.rssreader.ui.detail

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ting.rssreader.ui.components.ArticleCover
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
    // 正文字号跟随全局阅读设置（13~24sp），A-/A+ 会把新字号写回设置
    val bodySize by viewModel.bodySize.collectAsState()
    val bodySizeSp = bodySize.toFloat()

    // 正文朗读：系统 TTS，切句播报，支持暂停与语速切换
    var speechState by remember { mutableStateOf(SpeechState.IDLE) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    val speech = remember {
        SpeechController(
            context = context,
            onStateChanged = { speechState = it },
            onNotice = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        )
    }
    DisposableEffect(Unit) {
        onDispose { speech.shutdown() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("文章详情", style = MaterialTheme.typography.titleMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.setBodySize(bodySize - 1) }) {
                        Text("A-", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(onClick = { viewModel.setBodySize(bodySize + 1) }) {
                        Text("A+", style = MaterialTheme.typography.labelLarge)
                    }
                    article?.let { a ->
                        IconButton(onClick = { share(context, a.title, a.link) }) {
                            Icon(Icons.Default.Share, contentDescription = "分享")
                        }
                        IconButton(onClick = { viewModel.toggleStar(!a.isStarred) }) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = "收藏",
                                tint = if (a.isStarred) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            if (current.imageUrl.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                ArticleCover(
                    imageUrl = current.imageUrl,
                    label = current.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(Modifier.height(20.dp))
            } else {
                Spacer(Modifier.height(8.dp))
            }

            Text(
                text = current.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = listOf(current.author, formatDate(current.pubDate))
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(12.dp))
            SpeechBar(
                state = speechState,
                rate = speechRate,
                onToggle = { speech.toggle(current.content.ifBlank { current.summary }) },
                onRate = {
                    speechRate = it
                    speech.setRate(it)
                }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = current.content.ifBlank { current.summary.ifBlank { "（暂无正文，离线缓存缺失）" } },
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = bodySizeSp.sp,
                    lineHeight = (bodySizeSp * 1.75f).sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (current.link.isNotBlank()) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(current.link)))
                            }
                        },
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Text("阅读原文")
                    }
                }
                OutlinedButton(
                    onClick = { share(context, current.title, current.link) },
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("分享给朋友")
                }
            }
            Spacer(Modifier.height(32.dp))
            Text(
                text = "来源：RSS 订阅 · 离线缓存已保存",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )
        }
    }
}

private fun share(context: android.content.Context, title: String, link: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, listOf(title, link).filter { it.isNotBlank() }.joinToString("\n"))
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "分享文章")) }
}

private fun formatDate(time: Long): String {
    if (time <= 0) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(time))
}

/** 朗读控制条：主按钮三态切换 + 语速档位 */
@Composable
private fun SpeechBar(
    state: SpeechState,
    rate: Float,
    onToggle: () -> Unit,
    onRate: (Float) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val label = when (state) {
            SpeechState.SPEAKING -> "暂停朗读"
            SpeechState.PAUSED -> "继续朗读"
            SpeechState.UNAVAILABLE -> "朗读不可用"
            SpeechState.IDLE -> "朗读全文"
        }
        FilledTonalButton(
            onClick = onToggle,
            enabled = state != SpeechState.UNAVAILABLE,
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.width(12.dp))
        listOf(0.8f, 1.0f, 1.2f).forEach { option ->
            FilterChip(
                selected = rate == option,
                onClick = { onRate(option) },
                label = { Text("${option}x", style = MaterialTheme.typography.labelSmall) },
                shape = RoundedCornerShape(14.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = scheme.secondaryContainer,
                    selectedLabelColor = scheme.onSecondaryContainer
                ),
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}
