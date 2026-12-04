package com.ting.rssreader.data.format

import com.ting.rssreader.data.local.FeedEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpmlTest {

    private fun feed(id: Long, title: String, url: String, site: String = "") =
        FeedEntity(id = id, title = title, url = url, siteLink = site, description = "")

    @Test
    fun `导出的 OPML 包含基本结构与所有订阅源`() {
        val opml = Opml.format(
            listOf(
                feed(1, "时政频道", "https://www.people.com.cn/rss/politics.xml", "http://politics.people.cn"),
                feed(2, "奇客Solidot", "https://www.solidot.org/index.rss")
            )
        )
        assertTrue(opml.startsWith("<?xml"))
        assertTrue(opml.contains("<opml version=\"2.0\">"))
        assertTrue(opml.contains("xmlUrl=\"https://www.people.com.cn/rss/politics.xml\""))
        assertTrue(opml.contains("xmlUrl=\"https://www.solidot.org/index.rss\""))
        assertTrue(opml.trimEnd().endsWith("</opml>"))
    }

    @Test
    fun `标题中的特殊字符被转义`() {
        val opml = Opml.format(listOf(feed(3, "A & B \"科技\"", "https://example.com/rss")))
        assertTrue(opml.contains("text=\"A &amp; B &quot;科技&quot;\""))
        assertTrue(!opml.contains("text=\"A & B"))
    }

    @Test
    fun `没有站点链接时不输出 htmlUrl`() {
        val opml = Opml.format(listOf(feed(4, "示例", "https://example.com/rss")))
        assertTrue(!opml.contains("htmlUrl"))
        assertEquals(1, Regex("<outline").findAll(opml).count())
    }
}
