package com.durus.app.player2

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.durus.core.player.Classified
import com.durus.core.player.Effect
import com.durus.core.player.Event
import com.durus.core.player.FailureClass
import com.durus.core.player.PlayId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The second way (§3.5): YouTube's own player, shown when YouTube refuses to give us the streams. This holds what must be
 * shown and turns the messages of the page into events; [OfficialPlayerView] is the page itself. Main thread only.
 */
class OfficialPlayer(private val send: (Event) -> Unit) {
    /** What to show, or null. */
    private val _shown = MutableStateFlow<Effect.ShowEmbed?>(null)
    val shown: StateFlow<Effect.ShowEmbed?> = _shown.asStateFlow()

    private var epoch = 0
    /** Orders given before the page is ready are in what it starts with. */
    private var wantPlay = true
    private var startAtMs = 0L
    private var run: ((String) -> Unit)? = null

    /** The page said something since the last [open]. */
    private var alive = false

    fun open(e: Effect.ShowEmbed) {
        alive = false
        epoch = e.epoch; wantPlay = e.play; startAtMs = e.startAtMs
        _shown.value = e
        if (run != null) load()
    }

    fun close() { _shown.value = null; run?.invoke("stop()") }

    fun apply(effect: Effect.Device) {
        when (effect) {
            is Effect.PlayerPlay -> { wantPlay = true; run?.invoke("play()") }
            is Effect.PlayerPause -> { wantPlay = false; run?.invoke("pause()") }
            is Effect.PlayerSeek -> { epoch = effect.epoch; startAtMs = effect.posMs; run?.invoke("seek(${effect.posMs / 1000.0}, $epoch)") }
            is Effect.PlayerStop -> close()
            else -> Unit
        }
    }

    /** Nobody watches the page: without a screen to show it, the lesson is paused; a page that stays silent has failed. */
    suspend fun watch(id: PlayId) {
        delay(NO_SCREEN_MS)
        if (run == null) { wantPlay = false; send(Event.Want(false, id)); return }
        delay(SILENT_MS)
        if (!alive && wantPlay && run != null) failed(FailureClass.Unknown)
    }

    /** The page is there. [script] runs JavaScript in it. */
    fun attach(script: (String) -> Unit) { run = script }

    fun ready() = load()

    /** The screen was closed: the lesson is paused, its place saved. */
    fun detach() {
        run = null
        if (_shown.value != null) send(Event.Want(false, _shown.value?.playId))
    }

    private fun load() {
        val e = _shown.value ?: return
        if (!VIDEO_ID.matches(e.videoId)) return failed(FailureClass.Unknown)
        run?.invoke("load('${e.videoId}', ${startAtMs / 1000.0}, $wantPlay, $epoch)")
    }

    /** [number]: the epoch of the last order the page carried out. */
    fun onMessage(kind: String, number: Int, value: Double) {
        val id: PlayId = _shown.value?.playId ?: return
        alive = true
        when (kind) {
            "time" -> { startAtMs = (value * 1000).toLong(); send(Event.PositionTick(id, number, startAtMs)) }
            "duration" -> send(Event.PlayerReady(id, number, (value * 1000).toLong()))
            "ended" -> send(Event.PlayerEnded(id, number))
            // 100: removed or private. 101, 150: its owner refuses other sites. 2, 5, 153: our page or the web view.
            "error" -> failed(if (value.toInt() == 100) FailureClass.Gone else FailureClass.Unknown)
            // The person touched the page's own buttons.
            "playing" -> if (!wantPlay) { wantPlay = true; send(Event.Want(true, id)) }
            "paused" -> if (wantPlay) { wantPlay = false; send(Event.Want(false, id)) }
        }
    }

    fun failed(cls: FailureClass) {
        val e = _shown.value ?: return
        send(Event.PlayerError(e.playId, epoch, Classified(cls)))
    }

    companion object {
        private const val NO_SCREEN_MS = 3_000L
        private const val SILENT_MS = 12_000L

        /** YouTube asks which site shows its player: the same address as the app's name. Not confirmed on a real phone. */
        const val SITE = "https://com.durus.app"
        private val VIDEO_ID = Regex("[A-Za-z0-9_-]{11}")

        val PAGE = """
            <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width, initial-scale=1">
            <meta name="referrer" content="strict-origin-when-cross-origin">
            <style>html,body,#p{margin:0;width:100%;height:100%;background:#000;overflow:hidden}</style></head>
            <body><div id="p"></div><script>
            var player, up = false, epoch = 0, next = null;
            function say(kind, value) { Durus.say(kind, epoch, value || 0); }
            function onYouTubeIframeAPIReady() {
              player = new YT.Player('p', { width: '100%', height: '100%', host: 'https://www.youtube-nocookie.com',
                playerVars: { playsinline: 1, rel: 0, fs: 0, origin: '$SITE' },
                events: {
                  onReady: function () { up = true; if (next) { var n = next; next = null; load(n[0], n[1], n[2], n[3]); } },
                  onError: function (e) { say('error', e.data); },
                  onStateChange: function (e) {
                    if (e.data == 1) { say('duration', player.getDuration()); say('playing'); }
                    if (e.data == 2) setTimeout(function () { if (player.getPlayerState() == 2) say('paused'); }, 500); // not while it seeks
                    if (e.data == 0) say('ended');
                  } } });
            }
            function load(id, at, play, n) {
              if (!up) { next = [id, at, play, n]; return; }
              epoch = n;
              if (play) player.loadVideoById(id, at); else player.cueVideoById(id, at);
            }
            function play() { if (up) player.playVideo(); else if (next) next[2] = true; }
            function pause() { if (up) player.pauseVideo(); else if (next) next[2] = false; }
            function seek(at, n) { if (up) { epoch = n; player.seekTo(at, true); } else if (next) { next[1] = at; next[3] = n; } }
            function stop() { next = null; if (up) player.stopVideo(); }
            setInterval(function () { if (up && player.getPlayerState() == 1) say('time', player.getCurrentTime()); }, 1000);
            </script><script src="https://www.youtube.com/iframe_api" onerror="say('error', 5)"></script></body></html>
        """.trimIndent()
    }
}

/** The web page with YouTube's player. Made by the screen, only while [OfficialPlayer.shown] is not null. */
@SuppressLint("SetJavaScriptEnabled", "ViewConstructor")
class OfficialPlayerView(context: Context, private val official: OfficialPlayer) : WebView(context) {
    private val main = Handler(Looper.getMainLooper())

    private inner class Bridge {
        @JavascriptInterface
        fun say(kind: String, epoch: Int, value: Double) { main.post { official.onMessage(kind, epoch, value) } }
    }

    init {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundColor(android.graphics.Color.BLACK)
        settings.javaScriptEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        addJavascriptInterface(Bridge(), "Durus")
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String?) = official.ready()
            /** Nothing opens from here: neither YouTube's own pages nor its links. */
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.isForMainFrame
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) official.failed(FailureClass.Network)
            }
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                official.failed(FailureClass.Unknown)
                return true // the app stays open
            }
        }
        official.attach { script -> evaluateJavascript(script, null) }
        loadDataWithBaseURL(OfficialPlayer.SITE, OfficialPlayer.PAGE, "text/html", "utf-8", null)
    }

    fun release() {
        official.detach()
        stopLoading()
        destroy()
    }
}
