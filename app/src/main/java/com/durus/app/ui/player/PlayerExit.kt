package com.durus.app.ui.player

import android.app.Activity
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.durus.app.ui.navigation.Navigator
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/**
 * Leaving the player (swipe down, arrow, back button): the picture shrinks into the small player at the
 * bottom while the page slides away. The real screens change at once underneath; what moves is a
 * picture of the video and of the page, taken just before.
 */
object PlayerExit {
    /** Where things are on screen, in pixels of the root view. */
    var video: Rect? = null
    var mini: Rect? by mutableStateOf(null)

    /** The surface showing the video, and the thumbnail used when there is no moving picture. */
    var surface: java.lang.ref.WeakReference<SurfaceView>? = null
    var thumbnail: Bitmap? = null
    var soundOnly = false

    class Shot(val from: Rect, val picture: ImageBitmap?, val page: ImageBitmap?)

    var shot: Shot? by mutableStateOf(null)
        private set
    private var busy = false

    suspend fun leave(activity: Activity?, nav: Navigator) {
        if (busy) return
        busy = true
        try {
            val from = video
            if (activity != null && from != null) {
                val (picture, page) = coroutineScope {
                    val a = async { if (soundOnly || com.durus.app.player.Playback.sessionPlayer?.videoSize?.width == 0) null else surface?.get()?.let { copy(it) } }
                    val b = async { copy(activity) }
                    a.await() to b.await()
                }
                mini = null
                shot = Shot(from, (picture ?: thumbnail)?.asImageBitmap(), page?.asImageBitmap())
            }
        } finally {
            // Only if still there (another screen may have been opened meanwhile).
            if (nav.current == com.durus.app.ui.navigation.Screen.Player) nav.back() else shot = null
            busy = false
        }
    }

    fun done() { shot = null }

    // Half size is enough for something that moves, and quicker to copy.
    private suspend fun copy(view: SurfaceView): Bitmap? {
        if (view.width < 2 || view.height < 2 || !view.holder.surface.isValid) return null
        return grab(view.width / 2, view.height / 2) { bmp, l -> PixelCopy.request(view, bmp, l, Handler(Looper.getMainLooper())) }
    }

    private suspend fun copy(activity: Activity): Bitmap? {
        val v = activity.window.decorView
        if (v.width < 2 || v.height < 2) return null
        return grab(v.width / 2, v.height / 2) { bmp, l -> PixelCopy.request(activity.window, bmp, l, Handler(Looper.getMainLooper())) }
    }

    /** Null when the picture cannot be taken, or not fast enough (the finger must not wait). */
    private suspend fun grab(w: Int, h: Int, request: (Bitmap, PixelCopy.OnPixelCopyFinishedListener) -> Unit): Bitmap? =
        withTimeoutOrNull(150) {
            val result = CompletableDeferred<Bitmap?>()
            runCatching {
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                request(bmp) { code -> result.complete(if (code == PixelCopy.SUCCESS) bmp else null) }
            }.onFailure { result.complete(null) }
            result.await()
        }
}

/** Drawn over the whole app during the 0.35 s of the change. */
@Composable
fun PlayerExitOverlay() {
    val shot = PlayerExit.shot ?: return
    val progress = remember(shot) { Animatable(0f) }
    var target by remember(shot) { mutableStateOf<Rect?>(null) }
    val background = MaterialTheme.colorScheme.background
    LaunchedEffect(shot) {
        try {
            // The small player appears under us in the next frame or two: go exactly to its picture.
            repeat(6) { if (PlayerExit.mini == null) withFrameNanos { } }
            target = PlayerExit.mini
            progress.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
        } finally {
            PlayerExit.done()
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val p = progress.value
        // The page: slides down a little and fades.
        val pageAlpha = (1f - p * 1.5f).coerceIn(0f, 1f)
        val shift = size.height * 0.18f * p
        drawRect(background, topLeft = Offset(0f, shift), size = size, alpha = pageAlpha)
        shot.page?.let { page ->
            val k = page.height / size.height
            // Only what is under the video (the video itself flies separately).
            val top = shot.from.bottom.coerceIn(0f, size.height - 2f)
            val srcTop = (top * k).roundToInt().coerceIn(0, page.height - 1)
            drawImage(
                page,
                srcOffset = IntOffset(0, srcTop), srcSize = IntSize(page.width, page.height - srcTop),
                dstOffset = IntOffset(0, (top + shift).roundToInt()),
                dstSize = IntSize(size.width.roundToInt(), (size.height - top).roundToInt()),
                alpha = pageAlpha,
            )
        }
        // The video: from its place to the small player (or fades on the spot if there is none).
        val end = target
        val r = if (end != null) lerp(shot.from, end, p) else shot.from.translate(0f, shift)
        val alpha = if (end != null) 1f else pageAlpha
        val corner = CornerRadius(6.dp.toPx() * p)
        clipPath(Path().apply { addRoundRect(RoundRect(r, corner)) }) {
            drawRect(Color.Black, topLeft = r.topLeft, size = Size(r.width, r.height), alpha = alpha)
            shot.picture?.let { img ->
                // Whole picture visible, centred (thumbnails are not always 16:9).
                val s = minOf(r.width / img.width, r.height / img.height)
                val w = img.width * s; val h = img.height * s
                drawImage(
                    img,
                    dstOffset = IntOffset((r.left + (r.width - w) / 2).roundToInt(), (r.top + (r.height - h) / 2).roundToInt()),
                    dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)), alpha = alpha,
                )
            }
        }
    }
}
