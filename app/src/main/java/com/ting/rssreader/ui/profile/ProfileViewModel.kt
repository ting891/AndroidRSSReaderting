package com.ting.rssreader.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ting.rssreader.RssApp
import com.ting.rssreader.data.local.OverallStat
import com.ting.rssreader.data.repository.DailyRead
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 「我的」页状态：昵称、外观模式、阅读统计与一次性提示 */
class ProfileViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as RssApp).repository
    private val settings = (app as RssApp).settings
    private val networkMonitor = (app as RssApp).networkMonitor

    /** 真实外网可达性，与首页横幅同源 */
    val online: StateFlow<Boolean> = networkMonitor.isOnline

    val nickname: StateFlow<String> = settings.nickname
    val themeMode: StateFlow<Int> = settings.themeMode
    val bodySize: StateFlow<Int> = settings.bodySize

    fun setBodySize(size: Int) = settings.setBodySize(size)

    /** 手动检测外网：依次尝试两个探测地址，结果同时驱动首页的离线横幅 */
    fun checkNetwork() {
        viewModelScope.launch {
            _checking.value = true
            val ok = networkMonitor.probeNow()
            _checking.value = false
            _message.value = if (ok) "网络正常，可以拉取最新文章" else "当前无法连接外网，仅展示离线缓存"
        }
    }

    val stats: StateFlow<OverallStat> = repo.observeOverallStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallStat())

    val feedCount: StateFlow<Int> = repo.observeFeeds()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** 近 7 天每日阅读量，驱动「我的」页柱状图 */
    val dailyReads: StateFlow<List<DailyRead>> = repo.observeDailyReads(7)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()

    fun setNickname(value: String) = settings.setNickname(value)

    fun setThemeMode(mode: Int) = settings.setThemeMode(mode)

    fun clearMessage() {
        _message.value = null
    }

    /** 导出备份 JSON 到应用私有目录，供伴生备份模块（P6）读取 */
    fun exportBackup() {
        viewModelScope.launch {
            runCatching { repo.exportBackupFile() }
                .onSuccess { _message.value = "备份已导出：${it.name}（${it.length() / 1024} KB）" }
                .onFailure { _message.value = "导出失败：${it.message ?: "未知错误"}" }
        }
    }

    /** 清理已读且未收藏的缓存，收藏文章不受影响 */
    fun clearReadCache() {
        viewModelScope.launch {
            runCatching { repo.clearReadCache() }
                .onSuccess { _message.value = "已清理 $it 篇已读缓存" }
                .onFailure { _message.value = "清理失败：${it.message ?: "未知错误"}" }
        }
    }
}
