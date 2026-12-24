package com.durus.app.player2

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.util.Rational
import com.durus.app.core.orReport
import com.durus.core.util.outcome
import kotlinx.coroutines.flow.MutableStateFlow

/** The small window over the other apps (§3.4). */
object Pip {
    /** The player screen then shows the picture alone. */
    val showing = MutableStateFlow(false)
    /** The new interface: its player is open over the tabs (the old one has a screen for that). */
    val playerOpen = MutableStateFlow(false)

    /** Android refuses, by a crash, a window longer than 2.39 : 1. Unknown size: 16 : 9. */
    fun ratio(width: Int, height: Int): Pair<Int, Int> = when {
        width <= 0 || height <= 0 -> 16 to 9
        width * 100L > height * 239L -> 239 to 100
        height * 100L > width * 239L -> 100 to 239
        else -> width to height
    }

    fun supported(activity: Activity) = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** [auto]: leaving the app now opens the window by itself (Android 12 and later). */
    fun update(activity: Activity, size: Pair<Int, Int>, auto: Boolean) {
        if (supported(activity)) outcome("pip") { activity.setPictureInPictureParams(params(size, auto)) }.orReport()
    }

    /** Before Android 12, called when the person leaves the app. */
    fun enter(activity: Activity, size: Pair<Int, Int>) {
        if (Build.VERSION.SDK_INT < 31 && supported(activity))
            outcome("pip") { activity.enterPictureInPictureMode(params(size, true)) }.orReport()
    }

    /** The button of the player: at once, whatever the version. */
    fun open(activity: Activity, size: Pair<Int, Int>) {
        if (supported(activity)) outcome("pip") { activity.enterPictureInPictureMode(params(size, true)) }.orReport()
    }

    private fun params(size: Pair<Int, Int>, auto: Boolean): PictureInPictureParams {
        val (w, h) = ratio(size.first, size.second)
        return PictureInPictureParams.Builder().setAspectRatio(Rational(w, h))
            .apply { if (Build.VERSION.SDK_INT >= 31) setAutoEnterEnabled(auto).setSeamlessResizeEnabled(true) }.build()
    }
}
