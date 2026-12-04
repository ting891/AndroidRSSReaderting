package com.ting.rssreader.ui.sources

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ting.rssreader.RssApp
import com.ting.rssreader.data.local.FeedEntity
import com.ting.rssreader.data.local.FeedStat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 订阅源列表项：源信息 + 已缓存文章统计 */
data class SourceItem(
    val feed: FeedEntity,
    val total: Int,
    val unread: Int
)

data class SourcesUiState(
    val sources: List<SourceItem> = emptyList(),
    val message: String? = null,
    val working: Boolean = false,
    val pendingDelete: FeedEntity? = null
)

class SourcesViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as RssApp).repository
    private val message = MutableStateFlow<String?>(null)
    private val working = MutableStateFlow(false)
    private val pendingDelete = MutableStateFlow<FeedEntity?>(null)

    private val feeds = repo.observeFeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val stats = repo.observeFeedStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<FeedStat>())

    private val sources: StateFlow<List<SourceItem>> =
        combine(feeds, stats) { f, s ->
            val statMap = s.associateBy { it.feedId }
            f.map { feed ->
                val stat = statMap[feed.id]
                SourceItem(feed, stat?.total ?: 0, stat?.unread ?: 0)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<SourcesUiState> =
        combine(sources, message, working, pendingDelete) { s, m, w, d ->
            SourcesUiState(s, m, w, d)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SourcesUiState())

    fun addFeed(url: String) {
        if (url.isBlank()) {
            message.value = "请输入 RSS 链接"
            return
        }
        viewModelScope.launch {
            working.value = true
            val result = repo.addFeed(url)
            result.onSuccess { message.value = "已添加：${it.title}" }
                .onFailure { message.value = "添加失败：${it.message ?: "未知错误"}" }
            working.value = false
        }
    }

    /** 删除前先请求确认，避免误删订阅源和缓存 */
    fun askRemove(feed: FeedEntity) {
        pendingDelete.value = feed
    }

    fun cancelRemove() {
        pendingDelete.value = null
    }

    fun confirmRemove() {
        val feed = pendingDelete.value ?: return
        pendingDelete.value = null
        viewModelScope.launch {
            repo.removeFeed(feed)
            message.value = "已移除：${feed.title}"
        }
    }

    fun refreshFeed(feedId: Long) {
        viewModelScope.launch {
            working.value = true
            val result = repo.refreshFeed(feedId)
            message.value = result.exceptionOrNull()?.let { "刷新失败：${it.message}" } ?: "已刷新该源"
            working.value = false
        }
    }

    fun exportBackup() {
        viewModelScope.launch {
            working.value = true
            runCatching { repo.exportBackupFile() }
                .onSuccess { message.value = "已导出备份文件：${it.name}" }
                .onFailure { message.value = "导出失败：${it.message ?: "未知错误"}" }
            working.value = false
        }
    }

    fun clearMessage() {
        message.value = null
    }

    /** 从系统文件选择器选中的 OPML 文件批量导入订阅源 */
    fun importOpml(uri: android.net.Uri) {
        viewModelScope.launch {
            working.value = true
            val text = runCatching {
                getApplication<Application>().contentResolver
                    .openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("无法读取文件")
            }
            text.onSuccess { content ->
                repo.importOpml(content)
                    .onSuccess { (added, failed) ->
                        message.value = "导入完成：新增 $added 个源" +
                            if (failed > 0) "，$failed 个失败" else ""
                    }
                    .onFailure { message.value = "导入失败：${it.message ?: "未知错误"}" }
            }.onFailure { message.value = "读取失败：${it.message ?: "未知错误"}" }
            working.value = false
        }
    }

    /** 把当前订阅列表导出为 OPML 文件，写入用户选择的位置 */
    fun exportOpml(uri: android.net.Uri) {
        viewModelScope.launch {
            working.value = true
            runCatching {
                val content = repo.exportOpml()
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                    it.write(content.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("无法写入文件")
            }.onSuccess { message.value = "OPML 已导出" }
                .onFailure { message.value = "导出失败：${it.message ?: "未知错误"}" }
            working.value = false
        }
    }
}
