package com.durus.app.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import com.durus.app.data.repo.LibraryRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** The small window: the video goes on over WhatsApp or any other app (Android's picture-in-picture). */
object Pip {
    /** The app is now drawn in the small window: only the video must be shown. */
    val active = MutableStateFlow(false)

    /**
     * Is there a moving picture on this screen worth keeping? Also while it waits for data or for the next
     * lesson ([going]: the user did not pause): leaving at that second must not lose the video.
     */
    fun wanted(state: Playback.UiState, allowed: Boolean, audioOnly: Boolean, onPlayer: Boolean, onClips: Boolean, going: Boolean = false): Boolean {
        val waiting = going && (state.buffering || state.loading || state.waitingNetwork)
        if (!allowed || audioOnly || !(state.isPlaying || waiting) || state.error != null) return false
        if (going && state.loading) return if (state.context?.key == LibraryRepository.SHORTS) onClips else onPlayer
        val clip = state.playing?.key == LibraryRepository.SHORTS
        return if (clip) onClips else onPlayer && state.playing?.current != null &&
            state.playing.current?.videoId == state.context?.current?.videoId
    }

    /** Android refuses windows longer than 2.39 : 1. */
    fun ratio(width: Int, height: Int): Pair<Int, Int> = when {
        width <= 0 || height <= 0 -> 16 to 9
        width > height * 2.39 -> 239 to 100
        height > width * 2.39 -> 100 to 239
        else -> width to height
    }

    fun supported(activity: Activity) = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private fun params(wanted: Boolean, size: Pair<Int, Int>): PictureInPictureParams {
        val (w, h) = ratio(size.first, size.second)
        return PictureInPictureParams.Builder().setAspectRatio(Rational(w, h)).apply {
            if (Build.VERSION.SDK_INT >= 31) setAutoEnterEnabled(wanted)
        }.build()
    }

    /** Tells Android in advance (Android 12 and later: it then opens the window by itself). */
    fun prepare(activity: Activity, wanted: Boolean, size: Pair<Int, Int>) {
        if (supported(activity)) runCatching { activity.setPictureInPictureParams(params(wanted, size)) }
    }

    /** Before Android 12, the app opens the window itself when the user leaves it. */
    fun enter(activity: Activity, size: Pair<Int, Int>) {
        if (Build.VERSION.SDK_INT < 31 && supported(activity)) runCatching { activity.enterPictureInPictureMode(params(true, size)) }
    }
}
