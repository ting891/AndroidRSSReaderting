package com.ting.rssreader.data.format

import android.util.Xml
import com.ting.rssreader.data.local.FeedEntity
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

/**
 * OPML 订阅列表格式的读写，用于把订阅源批量迁移到/迁出其它阅读器。
 * 导出只写必要字段；导入兼容 type="rss" 的 outline 节点。
 */
object Opml {

    data class Entry(val title: String, val url: String, val siteLink: String)

    fun format(feeds: List<FeedEntity>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<opml version=\"2.0\">\n")
        append("  <head>\n    <title>RSS 阅读器订阅列表</title>\n  </head>\n")
        append("  <body>\n")
        feeds.forEach { feed ->
            append("    <outline type=\"rss\" text=\"")
            append(escape(feed.title))
            append("\" title=\"")
            append(escape(feed.title))
            append("\" xmlUrl=\"")
            append(escape(feed.url))
            append("\"")
            if (feed.siteLink.isNotBlank()) {
                append(" htmlUrl=\"")
                append(escape(feed.siteLink))
                append("\"")
            }
            append("/>\n")
        }
        append("  </body>\n")
        append("</opml>\n")
    }

    fun parse(xml: String): List<Entry> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))
        val result = mutableListOf<Entry>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "outline") {
                val url = attribute(parser, "xmlUrl")
                if (!url.isNullOrBlank()) {
                    result += Entry(
                        title = attribute(parser, "title") ?: attribute(parser, "text") ?: url,
                        url = url,
                        siteLink = attribute(parser, "htmlUrl") ?: ""
                    )
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun attribute(parser: XmlPullParser, name: String): String? =
        parser.getAttributeValue(null, name)?.trim()?.takeIf { it.isNotEmpty() }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}
