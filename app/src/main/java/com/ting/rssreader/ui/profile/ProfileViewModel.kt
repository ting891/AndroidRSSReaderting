package com.ting.rssreader.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ting.rssreader.RssApp
import com.ting.rssreader.data.local.OverallStat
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

    val nickname: StateFlow<String> = settings.nickname
    val themeMode: StateFlow<Int> = settings.themeMode

    val stats: StateFlow<OverallStat> = repo.observeOverallStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallStat())

    val feedCount: StateFlow<Int> = repo.observeFeeds()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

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
