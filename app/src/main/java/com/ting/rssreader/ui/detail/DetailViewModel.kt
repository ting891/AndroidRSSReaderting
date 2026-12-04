package com.ting.rssreader.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ting.rssreader.RssApp
import com.ting.rssreader.data.local.ArticleEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {

    private val repo = (app as RssApp).repository
    private val settings = (app as RssApp).settings
    private val articleId: Long = savedStateHandle.get<Long>("articleId") ?: -1L

    val article: StateFlow<ArticleEntity?> =
        repo.observeArticle(articleId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** 正文字号来自全局阅读设置，与「我的」页联动 */
    val bodySize: StateFlow<Int> = settings.bodySize

    init {
        if (articleId > 0) {
            viewModelScope.launch { repo.markRead(articleId) }
        }
    }

    fun setBodySize(size: Int) = settings.setBodySize(size)

    fun toggleStar(starred: Boolean) {
        if (articleId > 0) viewModelScope.launch { repo.toggleStar(articleId, starred) }
    }
}
