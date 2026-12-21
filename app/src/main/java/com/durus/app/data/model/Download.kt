package com.durus.app.data.model

/** A lesson saved on the phone (sound + picture + subtitles) to listen without internet. */
data class Download(
    val videoId: String,
    val title: String,
    val channelId: String,
    val channelName: String,
    val scholar: String?,
    val durationSec: Long,
    val publishedAt: Long,
    /** content:// addresses of the saved files. */
    val audioUri: String? = null,
    val thumbUri: String? = null,
    val subsUri: String? = null,
    val bytesDone: Long = 0,
    val bytesTotal: Long = 0,
    val status: Status = Status.QUEUED,
    val addedAt: Long = System.currentTimeMillis(),
    val failures: Int = 0,
    /** Where it was downloaded from as a whole ("ch:<id>" channel, "pl:<url>" playlist), to keep it organised. */
    val collection: String? = null,
    val collectionTitle: String? = null,
    /** Place in that channel or playlist (0 = first, as on YouTube). */
    val position: Int = 0,
) {
    enum class Status { QUEUED, DOWNLOADING, DONE, FAILED }

    val progress: Float get() = if (bytesTotal > 0) (bytesDone.toFloat() / bytesTotal).coerceIn(0f, 1f) else 0f
    val thumbnail: String get() = thumbUri ?: thumbnailFor(videoId)

    fun toQueueItem() = QueueItem(videoId, title, channelName, durationSec, channelId, publishedAt)
}
