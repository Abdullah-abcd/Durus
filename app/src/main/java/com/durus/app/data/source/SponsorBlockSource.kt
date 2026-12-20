package com.durus.app.data.source

import com.durus.app.core.Http
import com.durus.app.data.model.Segment
import org.json.JSONArray
import java.security.MessageDigest

/**
 * Parts of videos marked by SponsorBlock volunteers (sponsor, intro, "subscribe" reminders...).
 * Privacy: only the first 4 characters of the video id's hash are sent.
 * Data: sponsor.ajay.app, licensed CC BY-NC-SA 4.0.
 */
class SponsorBlockSource {
    private val categories = """["sponsor","selfpromo","interaction","intro","outro"]"""

    fun segments(videoId: String): List<Segment> = try {
        val prefix = MessageDigest.getInstance("SHA-256").digest(videoId.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(4)
        val body = Http.get(
            "https://sponsor.ajay.app/api/skipSegments/$prefix?categories=" +
                java.net.URLEncoder.encode(categories, "UTF-8")
        )
        val arr = JSONArray(body)
        (0 until arr.length()).map { arr.getJSONObject(it) }
            .firstOrNull { it.optString("videoID") == videoId }
            ?.getJSONArray("segments")
            ?.let { segs ->
                (0 until segs.length()).map { segs.getJSONObject(it) }.map {
                    val range = it.getJSONArray("segment")
                    Segment((range.getDouble(0) * 1000).toLong(), (range.getDouble(1) * 1000).toLong(),
                        it.optString("category"))
                }
            }.orEmpty()
    } catch (e: Exception) {
        emptyList() // 404 = no segment for this video
    }
}
