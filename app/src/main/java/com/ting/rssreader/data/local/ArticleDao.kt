package com.ting.rssreader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {

    /** feedId = 0 表示全部；unreadOnly = true 时只返回未读 */
    @Query(
        "SELECT * FROM articles WHERE (:feedId = 0 OR feedId = :feedId) " +
            "AND (:unreadOnly = 0 OR isRead = 0) ORDER BY pubDate DESC, id DESC"
    )
    fun observeByFeed(feedId: Long, unreadOnly: Boolean): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id")
    fun observeById(id: Long): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE title LIKE '%' || :q || '%' OR summary LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%' ORDER BY pubDate DESC")
    fun search(q: String): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isStarred = 1 ORDER BY pubDate DESC")
    fun observeStarred(): Flow<List<ArticleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<ArticleEntity>)

    @Query("UPDATE articles SET isRead = 1, readAt = :at WHERE id = :id")
    suspend fun markRead(id: Long, at: Long)

    /** feedId = 0 表示全部订阅源 */
    @Query("UPDATE articles SET isRead = 1, readAt = :at WHERE (:feedId = 0 OR feedId = :feedId) AND isRead = 0")
    suspend fun markAllRead(feedId: Long, at: Long)

    /** 近 N 天产生过阅读行为的时间戳，交给上层按本地时区分组统计 */
    @Query("SELECT readAt FROM articles WHERE isRead = 1 AND readAt >= :since ORDER BY readAt")
    fun observeReadTimesSince(since: Long): Flow<List<Long>>

    @Query("UPDATE articles SET isStarred = :starred WHERE id = :id")
    suspend fun toggleStar(id: Long, starred: Boolean)

    @Query("SELECT COUNT(*) FROM articles WHERE feedId = :feedId AND isRead = 0")
    suspend fun unreadCount(feedId: Long): Int

    /** 各订阅源的已缓存文章数与未读数，随数据变化自动更新 */
    @Query(
        "SELECT feedId AS feedId, COUNT(*) AS total, " +
            "SUM(CASE WHEN isRead = 0 THEN 1 ELSE 0 END) AS unread " +
            "FROM articles GROUP BY feedId"
    )
    fun observeFeedStats(): Flow<List<FeedStat>>

    /** 全库阅读统计：总文章数 / 已读数 / 收藏数，随数据变化自动更新 */
    @Query(
        "SELECT COUNT(*) AS total, " +
            "COALESCE(SUM(CASE WHEN isRead = 1 THEN 1 ELSE 0 END), 0) AS readCount, " +
            "COALESCE(SUM(CASE WHEN isStarred = 1 THEN 1 ELSE 0 END), 0) AS starredCount " +
            "FROM articles"
    )
    fun observeOverallStats(): Flow<OverallStat>

    /** 清理已读且未收藏的缓存文章，返回删除条数 */
    @Query("DELETE FROM articles WHERE isRead = 1 AND isStarred = 0")
    suspend fun clearReadArticles(): Int

    @Query("SELECT * FROM articles")
    suspend fun getAll(): List<ArticleEntity>

    @Query("DELETE FROM articles WHERE feedId = :feedId")
    suspend fun deleteByFeed(feedId: Long)
}
