package com.ting.rssreader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

/**
 * 文章封面：有图片时加载网络图，缺图或加载失败时退化为品牌色渐变 + 文字标识，
 * 保证列表在离线环境下也有稳定、体面的观感。
 */
@Composable
fun ArticleCover(
    imageUrl: String,
    label: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    contentScale: ContentScale = ContentScale.Crop
) {
    val clipped = modifier.clip(shape)
    if (imageUrl.isBlank()) {
        CoverFallback(label, clipped, shape)
        return
    }
    SubcomposeAsyncImage(
        model = imageUrl,
        contentDescription = null,
        modifier = clipped,
        contentScale = contentScale,
        loading = { CoverFallback(label, Modifier.fillMaxSize(), shape) },
        error = { CoverFallback(label, Modifier.fillMaxSize(), shape) }
    )
}

@Composable
private fun CoverFallback(label: String, modifier: Modifier, shape: Shape) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label.take(1),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp
        )
    }
}
