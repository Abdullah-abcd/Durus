package com.durus.app.essai

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import com.durus.app.net.Http
import com.durus.app.data.source.VideoDetails
import org.json.JSONObject
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.services.youtube.ItagItem
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream

/**
 * Trial build only. YouTube refuses GitHub's addresses, so the video ids starting with "ESSAI" are
 * answered by tests/phone/faux_youtube.py. Only the answer "here are the links" is replaced: choice of
 * the streams, DASH manifest, download by ranges, player, service and screen are the app's real ones.
 * A ContentProvider, because Android creates it before anything else in the app.
 */
class FauxYoutube : ContentProvider() {
    override fun onCreate(): Boolean {
        VideoDetails.trial = { id -> if (id.startsWith("ESSAI")) details(id) else null }
        return true
    }

    private fun details(id: String): StreamInfo {
        val json = JSONObject(Http.get("$SERVER/details?v=$id"))
        val video = json.getJSONObject("video")
        val audio = json.getJSONObject("audio")
        val pass = json.getInt("jeton") // the links stop working when it changes, as YouTube's do on another network
        val url = "https://www.youtube.com/watch?v=$id"
        return StreamInfo(ServiceList.YouTube.serviceId, url, url, StreamType.VIDEO_STREAM, id, json.getString("title"), 0).apply {
            duration = json.getLong("duration")
            uploaderName = "Essai"
            uploaderUrl = "https://www.youtube.com/channel/${listedChannel()}" // a link only plays from a channel of the list
            videoOnlyStreams = listOf(
                VideoStream.Builder().setId("134").setContent(link(id, "video", pass), true).setMediaFormat(MediaFormat.MPEG_4)
                    .setIsVideoOnly(true).setResolution("360p").setItagItem(itag(134, video)).build()
            )
            audioStreams = listOf(
                AudioStream.Builder().setId("140").setContent(link(id, "audio", pass), true).setMediaFormat(MediaFormat.M4A)
                    .setAverageBitrate(128).setItagItem(itag(140, audio)).build()
            )
            videoStreams = emptyList()
        }
    }

    private fun listedChannel(): String = Regex("UC[\\w-]{22}")
        .find(context!!.assets.open("whitelist.json").bufferedReader().use { it.readText() })!!.value

    /** Same shape as YouTube's links: the path matters to YoutubeHttpDataSource. */
    private fun link(id: String, kind: String, pass: Int) = "$SERVER/videoplayback?v=$id&kind=$kind&jeton=$pass"

    private fun itag(number: Int, j: JSONObject): ItagItem = ItagItem.getItag(number).apply {
        codec = j.getString("codec")
        bitrate = j.getInt("bitrate")
        initStart = 0
        initEnd = j.getInt("initEnd")
        indexStart = j.getInt("indexStart")
        indexEnd = j.getInt("indexEnd")
        contentLength = j.getLong("size")
        approxDurationMs = j.getLong("durationMs")
        if (number == 134) { width = 640; height = 360; fps = 10 } else { sampleRate = 44100; audioChannels = 1 }
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0

    private companion object { const val SERVER = "http://10.0.2.2:8099" }
}
