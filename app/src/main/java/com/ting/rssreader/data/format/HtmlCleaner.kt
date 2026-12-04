package com.ting.rssreader.data.format

/**
 * RSS 正文清洗：源站常把 HTML 片段塞进 description（甚至用 CDATA 包裹），
 * 直接展示会露出标签与属性碎片，这里统一转成可阅读的纯文本。
 */
object HtmlCleaner {

    fun stripHtml(html: String): String {
        // 反复移除 HTML 标签（含属性），再清掉未配对的尖括号
        var s = Regex("<[^>]*>").replace(html, " ")
        s = s.replace(Regex("[<>]"), " ")
        val escaped = s
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
        // 中文正文使用全角引号，残留的半角双引号多为标签属性碎片，予以清除
        return escaped
            .replace("\"", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /** 取正文中第一张图片的地址，用于列表/详情的封面图 */
    fun firstImageUrl(html: String): String {
        val match = Regex("<img[^>]+src=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE)
            .find(html) ?: return ""
        return match.groupValues[1].trim()
    }
}
