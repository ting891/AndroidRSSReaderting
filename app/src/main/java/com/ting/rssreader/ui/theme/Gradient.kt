package com.ting.rssreader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * 品牌渐变色：浅色主题用品牌主色 → 辅助色，深色主题改用两档容器色，
 * 保证上面叠的白色文字始终有足够对比度。
 */
@Composable
fun brandGradient(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    // 背景足够亮说明是浅色主题；深色主题改用容器色，避免白字压在浅色渐变上
    return if (scheme.background.luminance() > 0.5f) {
        listOf(scheme.primary, scheme.secondary)
    } else {
        listOf(scheme.primaryContainer, scheme.secondaryContainer)
    }
}
