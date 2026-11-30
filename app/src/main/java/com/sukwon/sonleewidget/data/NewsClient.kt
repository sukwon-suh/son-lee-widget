package com.sukwon.sonleewidget.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.net.URLEncoder
import java.io.StringReader

/** Google News RSS(한국어)에서 헤드라인과 링크를 읽는다. */
object NewsClient {

    fun fetch(query: String, limit: Int): List<NewsItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://news.google.com/rss/search?q=$encoded&hl=ko&gl=KR&ceid=KR:ko"
        return parse(Http.get(url), limit)
    }

    private fun parse(xml: String, limit: Int): List<NewsItem> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val items = mutableListOf<NewsItem>()
        var inItem = false
        var title: String? = null
        var link: String? = null

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> {
                        inItem = true
                        title = null
                        link = null
                    }
                    "title" -> if (inItem) title = readText(parser)
                    "link" -> if (inItem) {
                        val href = parser.getAttributeValue(null, "href")
                        val text = readText(parser)
                        link = href ?: text
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name == "item") {
                    inItem = false
                    val t = title
                    if (!t.isNullOrBlank()) items.add(NewsItem(cleanTitle(t), link.orEmpty()))
                    if (items.size >= limit) break
                }
            }
            event = parser.next()
        }
        return items
    }

    private fun readText(parser: XmlPullParser): String {
        val sb = StringBuilder()
        var depth = 1
        while (depth != 0) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.TEXT -> sb.append(parser.text)
            }
        }
        return sb.toString().trim()
    }

    /** "헤드라인 - 언론사" 에서 언론사 꼬리를 떼어 낸다. */
    private fun cleanTitle(raw: String): String {
        val idx = raw.lastIndexOf(" - ")
        if (idx > 5) {
            val tail = raw.substring(idx + 3)
            if (!tail.contains(' ') && tail.length <= 16) return raw.substring(0, idx).trim()
        }
        return raw.trim()
    }
}
