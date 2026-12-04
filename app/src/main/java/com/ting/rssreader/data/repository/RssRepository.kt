package com.ting.rssreader.data.repository

import android.content.Context
import com.google.gson.Gson
import com.ting.rssreader.data.format.Opml
import com.ting.rssreader.data.local.AppDatabase
import com.ting.rssreader.data.local.ArticleEntity
import com.ting.rssreader.data.local.FeedEntity
import com.ting.rssreader.data.local.FeedStat
import com.ting.rssreader.data.local.OverallStat
import com.ting.rssreader.data.model.ArticleBackup
import com.ting.rssreader.data.model.BackupDto
import com.ting.rssreader.data.model.FeedBackup
import com.ting.rssreader.data.remote.RssFetcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 单日阅读量，用于「我的」页柱状图 */
data class DailyRead(val date: java.time.LocalDate, val count: Int)

class RssRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val fetcher = RssFetcher()
    private val gson = Gson()

    fun observeFeeds(): Flow<List<FeedEntity>> = db.feedDao().observeAll()

    fun observeFeedStats(): Flow<List<FeedStat>> = db.articleDao().observeFeedStats()

    fun observeArticles(feedId: Long, unreadOnly: Boolean = false): Flow<List<ArticleEntity>> =
        db.articleDao().observeByFeed(feedId, unreadOnly)

    fun observeArticle(id: Long): Flow<ArticleEntity?> = db.articleDao().observeById(id)

    fun searchArticles(query: String): Flow<List<ArticleEntity>> =
        db.articleDao().search(query)

    fun observeStarred(): Flow<List<ArticleEntity>> =
        db.articleDao().observeStarred()

    /** 个人账户页使用的全库阅读统计 */
    fun observeOverallStats(): Flow<OverallStat> = db.articleDao().observeOverallStats()

    /** 清理已读缓存，返回被删除的文章数 */
    suspend fun clearReadCache(): Int = db.articleDao().clearReadArticles()

    /** 刷新指定订阅源：网络拉取 -> XML 解析 -> 落库（离线缓存） */
    suspend fun refreshFeed(feedId: Long): Result<Unit> {
        val feed = db.feedDao().getById(feedId) ?: return Result.failure(IllegalStateException("订阅源不存在"))
        val xml = fetcher.fetchXml(feed.url) ?: return Result.failure(Exception("网络请求失败"))
        val parsed = fetcher.parse(xml) ?: return Result.failure(Exception("RSS 解析失败"))

        db.feedDao().upsert(
            feed.copy(
                title = parsed.title,
                siteLink = parsed.siteLink,
                description = parsed.description,
                lastFetched = System.currentTimeMillis()
            )
        )
        db.articleDao().upsertAll(parsed.articles.map {
            ArticleEntity(
                feedId = feed.id,
                guid = it.guid,
                title = it.title,
                link = it.link,
                author = it.author,
                pubDate = it.pubDate,
                summary = it.summary,
                content = it.content,
                imageUrl = it.imageUrl
            )
        })
        return Result.success(Unit)
    }

    /** 添加订阅源并立即拉取一次；缺少协议头时自动补全 https:// */
    suspend fun addFeed(url: String): Result<FeedEntity> {
        val raw = url.trim()
        if (raw.isEmpty()) return Result.failure(IllegalArgumentException("链接不能为空"))
        val clean = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
        if (db.feedDao().countByUrl(clean) > 0) return Result.failure(IllegalStateException("已订阅该源"))

        val xml = fetcher.fetchXml(clean) ?: return Result.failure(Exception("网络请求失败"))
        val parsed = fetcher.parse(xml) ?: return Result.failure(Exception("RSS 解析失败"))

        val feedId = db.feedDao().upsert(
            FeedEntity(
                title = parsed.title,
                url = clean,
                siteLink = parsed.siteLink,
                description = parsed.description,
                lastFetched = System.currentTimeMillis()
            )
        )
        db.articleDao().upsertAll(parsed.articles.map {
            ArticleEntity(
                feedId = feedId,
                guid = it.guid,
                title = it.title,
                link = it.link,
                author = it.author,
                pubDate = it.pubDate,
                summary = it.summary,
                content = it.content,
                imageUrl = it.imageUrl
            )
        })
        return db.feedDao().getById(feedId)
            ?.let { Result.success(it) }
            ?: Result.failure(Exception("保存失败"))
    }

    /** 移除订阅源，同时清理其缓存文章，避免留下孤儿数据 */
    suspend fun removeFeed(feed: FeedEntity) {
        db.articleDao().deleteByFeed(feed.id)
        db.feedDao().delete(feed)
    }

    suspend fun markRead(articleId: Long) =
        db.articleDao().markRead(articleId, System.currentTimeMillis())

    suspend fun markAllRead(feedId: Long) =
        db.articleDao().markAllRead(feedId, System.currentTimeMillis())

    /** 近 [days] 天的每日阅读量，按本地时区分到自然日，返回从最早到今天的有序列表 */
    fun observeDailyReads(days: Int = 7): Flow<List<DailyRead>> {
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zone)
        val start = today.minusDays((days - 1).toLong())
        val since = start.atStartOfDay(zone).toInstant().toEpochMilli()

        return db.articleDao().observeReadTimesSince(since).map { times ->
            val counted = times.groupingBy {
                java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate()
            }.eachCount()
            (0 until days).map { offset ->
                val date = start.plusDays(offset.toLong())
                DailyRead(date, counted[date] ?: 0)
            }
        }
    }

    suspend fun toggleStar(articleId: Long, starred: Boolean) =
        db.articleDao().toggleStar(articleId, starred)

    /** 后台刷新全部源，单源失败不影响其它源 */
    suspend fun refreshAll() {
        val feeds = db.feedDao().getAll()
        feeds.forEach { refreshFeed(it.id) }
    }

    /** 首次启动写入默认订阅源 */
    suspend fun seedDefaultsIfEmpty() {
        if (db.feedDao().getAll().isEmpty()) {
            DEFAULT_FEEDS.forEach { url ->
                runCatching { addFeed(url) }
            }
        }
    }

    /** 导出当前订阅源与文章为 JSON 字符串（供备份/恢复模块交换） */
    suspend fun exportBackupJson(): String {
        val feeds = db.feedDao().getAll().map {
            FeedBackup(it.id, it.title, it.url, it.siteLink, it.description)
        }
        val articles = db.articleDao().getAll().map {
            ArticleBackup(
                it.id, it.feedId, it.guid, it.title, it.link, it.author,
                it.pubDate, it.summary, it.content, it.isRead, it.isStarred
            )
        }
        return gson.toJson(BackupDto(System.currentTimeMillis(), feeds, articles))
    }

    /** 把当前数据导出为备份 JSON 文件，供伴生备份模块读取/交换 */
    suspend fun exportBackupFile(): java.io.File {
        val dir = java.io.File(appContext.getExternalFilesDir(null), "backup").apply { mkdirs() }
        val file = java.io.File(dir, "backup.json")
        file.writeText(exportBackupJson(), Charsets.UTF_8)
        return file
    }

    /** 导出订阅列表为 OPML 文本 */
    suspend fun exportOpml(): String = Opml.format(db.feedDao().getAll())

    /** 导入 OPML：逐个订阅，返回成功条数与失败条数 */
    suspend fun importOpml(text: String): Result<Pair<Int, Int>> = runCatching {
        val entries = Opml.parse(text)
        require(entries.isNotEmpty()) { "未在文件中找到订阅源" }
        var added = 0
        var failed = 0
        entries.forEach { entry ->
            if (addFeed(entry.url).isSuccess) added++ else failed++
        }
        added to failed
    }

    /** 从备份 JSON 恢复，返回导入文章数 */
    suspend fun importBackupJson(json: String): Result<Int> = runCatching {        val dto = gson.fromJson(json, BackupDto::class.java)
        val idMap = mutableMapOf<Long, Long>()
        dto.feeds.forEach { fb ->
            val existing = db.feedDao().getByUrl(fb.url)
            val newId = existing?.id ?: db.feedDao().upsert(
                FeedEntity(
                    title = fb.title,
                    url = fb.url,
                    siteLink = fb.siteLink,
                    description = fb.description
                )
            )
            idMap[fb.id] = newId
        }
        val articles = dto.articles.map { ab ->
            ArticleEntity(
                feedId = idMap[ab.feedId] ?: ab.feedId,
                guid = ab.guid,
                title = ab.title,
                link = ab.link,
                author = ab.author,
                pubDate = ab.pubDate,
                summary = ab.summary,
                content = ab.content,
                isRead = ab.isRead,
                isStarred = ab.isStarred
            )
        }
        db.articleDao().upsertAll(articles)
        articles.size
    }

    companion object {
        private val DEFAULT_FEEDS = listOf(
            "https://www.people.com.cn/rss/politics.xml",
            "https://www.solidot.org/index.rss",
            // 图文型源，便于展示封面图效果
            "https://www.ifanr.com/feed"
        )
    }
}
