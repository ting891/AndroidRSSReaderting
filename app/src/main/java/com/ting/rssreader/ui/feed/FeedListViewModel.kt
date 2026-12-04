package com.ting.rssreader.ui.feed

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ting.rssreader.RssApp
import com.ting.rssreader.data.local.ArticleEntity
import com.ting.rssreader.data.local.FeedEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FeedListUiState(
    val feeds: List<FeedEntity> = emptyList(),
    val articles: List<ArticleEntity> = emptyList(),
    val selectedFeedId: Long = 0,
    val query: String = "",
    val refreshing: Boolean = false,
    val unreadOnly: Boolean = false,
    val online: Boolean = true,
    val error: String? = null
)

class FeedListViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as RssApp).repository
    private val networkMonitor = (app as RssApp).networkMonitor

    private val selectedFeedId = MutableStateFlow(0L)
    private val query = MutableStateFlow("")
    private val refreshing = MutableStateFlow(false)
    private val unreadOnly = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)

    /** 网络断开时界面降级：只展示离线缓存，不发起网络刷新 */
    private val online: StateFlow<Boolean> = networkMonitor.isOnline

    private val feeds: StateFlow<List<FeedEntity>> =
        repo.observeFeeds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val articles: StateFlow<List<ArticleEntity>> =
        combine(selectedFeedId, query, unreadOnly) { feedId, q, onlyUnread ->
            Triple(feedId, q, onlyUnread)
        }
            .flatMapLatest { (feedId, q, onlyUnread) ->
                if (q.isBlank()) repo.observeArticles(feedId, onlyUnread) else repo.searchArticles(q.trim())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val uiState: StateFlow<FeedListUiState> = combine(
        feeds, articles, selectedFeedId, query, refreshing, unreadOnly, online, error
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        FeedListUiState(
            feeds = values[0] as List<FeedEntity>,
            articles = values[1] as List<ArticleEntity>,
            selectedFeedId = values[2] as Long,
            query = values[3] as String,
            refreshing = values[4] as Boolean,
            unreadOnly = values[5] as Boolean,
            online = values[6] as Boolean,
            error = values[7] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FeedListUiState())

    init {
        viewModelScope.launch {
            repo.seedDefaultsIfEmpty()
            refresh()
        }
    }

    fun selectFeed(id: Long) {
        selectedFeedId.value = id
    }

    fun toggleUnreadOnly() {
        unreadOnly.value = !unreadOnly.value
    }

    fun setQuery(q: String) {
        query.value = q
    }

    fun markAllRead() {
        viewModelScope.launch { repo.markAllRead(selectedFeedId.value) }
    }

    fun clearError() {
        error.value = null
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            error.value = null
            // 双击刷新时先确认网络真实可用，避免在断网状态下空转
            if (!online.value && !networkMonitor.probeNow()) {
                error.value = "无网络，无法刷新最新内容"
                refreshing.value = false
                return@launch
            }
            runCatching { repo.refreshAll() }
                .onFailure { error.value = it.message ?: "刷新失败" }
            refreshing.value = false
        }
    }

    fun markRead(articleId: Long) {
        viewModelScope.launch { repo.markRead(articleId) }
    }

    fun toggleStar(articleId: Long, starred: Boolean) {
        viewModelScope.launch { repo.toggleStar(articleId, starred) }
    }
}
