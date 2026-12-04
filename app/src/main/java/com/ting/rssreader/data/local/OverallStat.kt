package com.ting.rssreader.data.local

/** 全库统计：用于「我的」页展示阅读量、收藏量等账户信息 */
data class OverallStat(
    val total: Int = 0,
    val readCount: Int = 0,
    val starredCount: Int = 0
)
