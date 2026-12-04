package com.ting.rssreader.data.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HtmlCleanerTest {

    @Test
    fun `移除段落标签与属性碎片`() {
        val html = "<p style=\"text-indent: 2em;\">受访者供图 \"> 下午两点，午餐时间已过。</p>"
        val text = HtmlCleaner.stripHtml(html)
        assertTrue(text.contains("下午两点"))
        assertTrue(!text.contains("<"))
        assertTrue(!text.contains("\""))
    }

    @Test
    fun `还原常见 HTML 实体`() {
        val html = "A &amp; B&nbsp;&nbsp;C &lt;tag&gt;"
        assertEquals("A & B C <tag>", HtmlCleaner.stripHtml(html))
    }

    @Test
    fun `压缩多余空白并去掉首尾空格`() {
        val html = "  第一段\n\n  第二段  \t "
        assertEquals("第一段 第二段", HtmlCleaner.stripHtml(html))
    }

    @Test
    fun `纯文本内容保持不变`() {
        val plain = "水熊虫如何在无水条件下存活 30 年"
        assertEquals(plain, HtmlCleaner.stripHtml(plain))
    }
}
