package com.ting.rssreader.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ting.rssreader.R
import com.ting.rssreader.data.repository.DailyRead
import com.ting.rssreader.data.settings.UserSettings
import com.ting.rssreader.ui.theme.brandGradient

/** 个人账户页：本地昵称、阅读统计、外观模式与数据管理（无服务端，数据仅存本机） */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    modifier: Modifier = Modifier
) {
    val nickname by viewModel.nickname.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val feedCount by viewModel.feedCount.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val bodySize by viewModel.bodySize.collectAsState()
    val online by viewModel.online.collectAsState()
    val checking by viewModel.checking.collectAsState()
    val message by viewModel.message.collectAsState()
    val dailyReads by viewModel.dailyReads.collectAsState()

    var showEditName by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showEditName) {
        NicknameDialog(
            current = nickname,
            onDismiss = { showEditName = false },
            onConfirm = {
                viewModel.setNickname(it)
                showEditName = false
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清理已读缓存") },
            text = { Text("将删除已读且未收藏的文章，收藏内容会保留。确定清理吗？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearReadCache()
                    showClearConfirm = false
                }) { Text("清理") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("取消") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        ProfileHeader(
            nickname = nickname,
            articleCount = stats.total,
            readCount = stats.readCount,
            starredCount = stats.starredCount,
            feedCount = feedCount,
            onEditName = { showEditName = true }
        )

        Spacer(Modifier.height(14.dp))

        // 阅读统计：近 7 天每日阅读量，纯 Compose Canvas 手绘
        SectionCard(title = "阅读统计") {
            ReadChart(
                data = dailyReads,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        // 外观设置
        SectionCard(title = "外观") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("跟随系统", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (themeMode == UserSettings.THEME_SYSTEM) {
                            "当前跟随系统深浅色自动切换"
                        } else {
                            "关闭后可在下方手动指定浅色或深色"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = themeMode == UserSettings.THEME_SYSTEM,
                    onCheckedChange = { followSystem ->
                        viewModel.setThemeMode(
                            if (followSystem) {
                                UserSettings.THEME_SYSTEM
                            } else {
                                UserSettings.THEME_LIGHT
                            }
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "主题",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeChip("浅色", UserSettings.THEME_LIGHT, themeMode, viewModel::setThemeMode)
                    ThemeChip("深色", UserSettings.THEME_DARK, themeMode, viewModel::setThemeMode)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 阅读设置：字号会同步到详情页正文
        SectionCard(title = "阅读") {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "正文字号",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SizeChip("小", 15, bodySize, viewModel::setBodySize)
                    SizeChip("标准", 17, bodySize, viewModel::setBodySize)
                    SizeChip("大", 19, bodySize, viewModel::setBodySize)
                    SizeChip("特大", 21, bodySize, viewModel::setBodySize)
                }
                Spacer(Modifier.height(12.dp))
                // 实时预览当前字号
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(14.dp)
                ) {
                    Text(
                        text = "清晨读几篇好文章，比刷十分钟短视频更值得。",
                        fontSize = bodySize.sp,
                        lineHeight = (bodySize * 1.7f).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 网络：手动检测外网可达性（与首页离线横幅共用同一状态）
        SectionCard(title = "网络") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("外网连接", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (online) "已连接 · 可拉取最新文章" else "未连接 · 仅展示离线缓存",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (online) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
                if (checking) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    TextButton(onClick = { viewModel.checkNetwork() }) { Text("检测") }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // 数据管理
        SectionCard(title = "数据管理") {
            SettingRow(
                icon = Icons.Default.Share,
                title = "导出备份 JSON",
                subtitle = "供伴生模块 P6 备份与恢复读取",
                onClick = { viewModel.exportBackup() }
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            SettingRow(
                icon = Icons.Default.Delete,
                title = "清理已读缓存",
                subtitle = "释放空间，收藏文章不会被删除",
                onClick = { showClearConfirm = true }
            )
        }

        Spacer(Modifier.height(14.dp))

        SectionCard(title = "关于") {
            SettingRow(
                icon = Icons.Default.Info,
                title = "RSS 阅读器 1.0",
                subtitle = "课程设计 B3 · 学号 65 肖婷 · 数据仅保存在本机"
            )
        }

        message?.let { msg ->
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable { viewModel.clearMessage() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = msg,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "关闭",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "本地账户 · 无需登录 · 数据不离开本机",
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ProfileHeader(
    nickname: String,
    articleCount: Int,
    readCount: Int,
    starredCount: Int,
    feedCount: Int,
    onEditName: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(brandGradient()))
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.avatar_default),
                    contentDescription = "头像",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nickname,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "本地账户 · 数据仅存本机",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
                IconButton(onClick = onEditName) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "编辑昵称",
                        tint = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                HeaderStat("$articleCount", "文章", Modifier.weight(1f))
                HeaderStat("$readCount", "已读", Modifier.weight(1f))
                HeaderStat("$starredCount", "收藏", Modifier.weight(1f))
                HeaderStat("$feedCount", "订阅源", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HeaderStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun SizeChip(
    label: String,
    size: Int,
    current: Int,
    onSelect: (Int) -> Unit
) {
    FilterChip(
        selected = current == size,
        onClick = { onSelect(size) },
        label = { Text(label) },
        shape = RoundedCornerShape(18.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun ThemeChip(    label: String,
    mode: Int,
    current: Int,
    onSelect: (Int) -> Unit
) {
    FilterChip(
        selected = current == mode,
        onClick = { onSelect(mode) },
        label = { Text(label) },
        shape = RoundedCornerShape(18.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    )
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NicknameDialog(
    current: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("修改昵称") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 12) text = it },
                singleLine = true,
                label = { Text("昵称（最多 12 字）") }
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text) }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

/**
 * 近 7 天阅读量柱状图：用 Canvas 直接绘制，不依赖第三方图表库。
 * 柱子高度按当天最大值归一化，末位（今天）用强调色区分。
 */
@Composable
private fun ReadChart(data: List<DailyRead>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val labelStyle = MaterialTheme.typography.labelSmall
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val total = data.sumOf { it.count }
    val maxCount = (data.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    val avg = if (data.isEmpty()) 0f else total.toFloat() / data.size
    val activeDays = data.count { it.count > 0 }

    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "近 7 天共读 $total 篇",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "日均 ${"%.1f".format(avg)} 篇 · 活跃 $activeDays 天",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            val labelHeight = with(density) { 18.dp.toPx() }
            val topPad = with(density) { 14.dp.toPx() }
            val chartBottom = size.height - labelHeight
            val chartHeight = chartBottom - topPad

            // 三条横向参考线
            for (i in 0..3) {
                val y = chartBottom - chartHeight * i / 3f
                drawLine(
                    color = scheme.outlineVariant.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = with(density) { 0.8.dp.toPx() }
                )
            }

            if (data.isEmpty()) return@Canvas
            val slot = size.width / data.size
            val barWidth = slot * 0.44f
            val radius = barWidth / 2f

            data.forEachIndexed { index, item ->
                val isToday = index == data.lastIndex
                val ratio = item.count.toFloat() / maxCount
                val barHeight = chartHeight * ratio
                val left = slot * index + (slot - barWidth) / 2f
                val top = chartBottom - barHeight

                if (barHeight > 0f) {
                    drawRoundRect(
                        color = if (isToday) scheme.secondary else scheme.primary.copy(alpha = 0.80f),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                    // 柱顶数字
                    val countLayout = textMeasurer.measure(
                        text = AnnotatedString(item.count.toString()),
                        style = labelStyle.copy(
                            fontSize = 9.sp,
                            color = if (isToday) scheme.secondary else scheme.onSurfaceVariant
                        )
                    )
                    drawText(
                        textLayoutResult = countLayout,
                        topLeft = Offset(
                            left + barWidth / 2f - countLayout.size.width / 2f,
                            top - countLayout.size.height - with(density) { 3.dp.toPx() }
                        )
                    )
                }

                // 底部日期标签
                val dayLabel = if (isToday) "今天" else "周" + "一二三四五六日"[item.date.dayOfWeek.value - 1]
                val dayLayout = textMeasurer.measure(
                    text = AnnotatedString(dayLabel),
                    style = labelStyle.copy(
                        fontSize = 10.sp,
                        color = if (isToday) scheme.secondary else scheme.onSurfaceVariant
                    )
                )
                drawText(
                    textLayoutResult = dayLayout,
                    topLeft = Offset(
                        left + barWidth / 2f - dayLayout.size.width / 2f,
                        chartBottom + with(density) { 4.dp.toPx() }
                    )
                )
            }
        }

        if (total == 0) {
            Text(
                text = "还没有阅读记录，打开文章后这里会生成图表",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
