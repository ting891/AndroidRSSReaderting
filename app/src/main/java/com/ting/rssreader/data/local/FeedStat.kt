package com.ting.rssreader.data.local

/** 每个订阅源的缓存文章统计，用于订阅源管理页展示 */
data class FeedStat(
    val feedId: Long,
    val total: Int,
    val unread: Int
)
