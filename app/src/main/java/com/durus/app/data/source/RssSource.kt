package com.durus.app.data.source

import android.util.Xml
import com.durus.app.net.Http
import com.durus.app.net.YoutubeCalls
import com.durus.app.data.model.Video
import org.xmlpull.v1.XmlPullParser
import java.time.OffsetDateTime

/** YouTube's public RSS feed per channel: the 15 latest videos, fast and light. */
class RssSource {
    fun latest(channelId: String, channelName: String): List<Video> =
        parse(YoutubeCalls.oldCatalogue { Http.get("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId") }, channelId, channelName)

    fun parse(xml: String, channelId: String, channelName: String): List<Video> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xml.reader())
        val out = ArrayList<Video>()
        var inEntry = false
        var id: String? = null
        var title: String? = null
        var published = 0L
        var short = false
        var tag: String? = null
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name
                    if (tag == "entry") {
                        inEntry = true; id = null; title = null; published = 0L; short = false
                    }
                    // Shorts are linked as youtube.com/shorts/<id> in the feed.
                    if (inEntry && tag == "link" && parser.getAttributeValue(null, "href")?.contains("/shorts/") == true) {
                        short = true
                    }
                }
                XmlPullParser.TEXT -> if (inEntry) {
                    val text = parser.text.trim()
                    if (text.isNotEmpty()) when (tag) {
                        "yt:videoId" -> id = text
                        "title" -> if (title == null) title = text
                        "published" -> published = runCatching {
                            OffsetDateTime.parse(text).toInstant().toEpochMilli()
                        }.getOrDefault(0L)
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "entry") {
                        inEntry = false
                        id?.let { out += Video(it, title ?: "", channelId, channelName, published, isShort = short) }
                    }
                    tag = null
                }
            }
        }
        return out
    }
}
