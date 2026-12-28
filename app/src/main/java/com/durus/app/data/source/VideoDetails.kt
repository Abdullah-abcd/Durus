package com.durus.app.data.source

import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfo

/** The only place that asks YouTube for the details and links of a video. */
object VideoDetails {
    /** Set only by the trial build (app/src/essai), which is never published: answers for its made-up videos. */
    @Volatile var trial: (String) -> StreamInfo? = { null }

    val read: (String) -> StreamInfo = { videoId ->
        trial(videoId) ?: StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
    }
}
