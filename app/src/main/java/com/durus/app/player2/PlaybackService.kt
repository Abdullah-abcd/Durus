package com.durus.app.player2

import android.app.PendingIntent
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.BackgroundErrors
import com.durus.app.ui.MainActivity
import com.durus.core.player.BlockReason
import com.durus.core.player.Event
import com.durus.core.player.PlayerView
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Holds ExoPlayer and the media session, so that the lesson goes on with the screen off. It decides nothing: the state is in
 * [PlayerController], which survives this service.
 */
@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class PlaybackService : MediaSessionService() {
    private val controller get() = AppGraph.player
    private val scope = BackgroundErrors.scope(Dispatchers.Main)
    private var session: MediaSession? = null
    private var exo: ExoPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var headphones: AudioDeviceCallback? = null
    /** Media3 wanted to change the notification while we were holding it. */
    private var updateSkipped = false
    private var waitedTooLong = false

    override fun onCreate() {
        super.onCreate()
        com.durus.app.player.Playback.start()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(STEP_MS)
            .setSeekForwardIncrementMs(STEP_MS)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            // A modest first guess on mobile networks: the picture gets better in a few seconds, it does not start by stopping.
            .setBandwidthMeter(DefaultBandwidthMeter.Builder(this).apply {
                MOBILE.forEach { setInitialBitrateEstimate(it, MOBILE_START_BITRATE) }
            }.build())
            // Media3's own alarms: a cut of the network is the machine's to handle, and a long phone call is not a failure.
            .setStuckBufferingDetectionTimeoutMs(MAX_WAIT_MS.toInt())
            .setStuckSuppressedDetectionTimeoutMs(24 * 3_600_000)
            .build()
        this.exo = exo
        val player = controller.attach(exo)
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).setAction(MainActivity.ACTION_OPEN_PLAYING).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(callback)
            .setCustomLayout(seekButtons)
            .build()
        watchHeadphones()
        keepAliveWhileWorking(exo)
    }

    /**
     * Finding new links, or the step from one lesson to the next, has moments without sound. With the screen off, Media3 would
     * give up the foreground then, and Android would not let it back. So the notification stays as it is meanwhile.
     */
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (!startInForegroundRequired && holding()) { updateSkipped = true; return }
        updateSkipped = false
        super.onUpdateNotification(session, startInForegroundRequired)
    }

    private fun holding() = !waitedTooLong && work(controller.state.value, controller.busy.value) != Work.None

    private fun keepAliveWhileWorking(exo: ExoPlayer) {
        val lock = getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "durus:next")?.apply { setReferenceCounted(false) }
        wakeLock = lock
        scope.launch {
            combine(controller.state, controller.busy, ::work).distinctUntilChanged().collectLatest { work ->
                waitedTooLong = false
                // The time limit is a safety net: nothing can keep the phone awake for longer. Never while only waiting.
                if (work == Work.Now) lock?.acquire(AWAKE_MS) else if (lock?.isHeld == true) lock.release()
                if (work != Work.None) { delay(MAX_WAIT_MS); waitedTooLong = true }
                val s = session
                if (updateSkipped && s != null) onUpdateNotification(
                    s, exo.playWhenReady && (exo.playbackState == Player.STATE_READY || exo.playbackState == Player.STATE_BUFFERING),
                )
            }
        }
    }

    /**
     * Headphones plugged in or a Bluetooth headset connected: the lesson paused within 24 hours (overnight) plays again.
     * Unplugging pauses: ExoPlayer hears it and tells the machine.
     */
    private fun watchHeadphones() {
        val audio = getSystemService(AudioManager::class.java) ?: return
        var pausedAt = System.currentTimeMillis()
        scope.launch { controller.state.collect { if (it.status != PlayerView.Status.Paused) pausedAt = System.currentTimeMillis() } }
        var first = true
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
                if (first) { first = false; return } // lists what was already there: not a new connection
                if (added.none { it.type in HEADPHONES }) return
                if (controller.state.value.status == PlayerView.Status.Paused && System.currentTimeMillis() - pausedAt < 24 * 3_600_000L)
                    controller.send(Event.Want(true))
            }
        }
        audio.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        headphones = callback
    }

    // −15 s / +15 s buttons in the notification and on the lock screen.
    private val seekBack = SessionCommand("durus.SEEK_BACK", Bundle.EMPTY)
    private val seekForward = SessionCommand("durus.SEEK_FORWARD", Bundle.EMPTY)

    private val seekButtons: ImmutableList<CommandButton> by lazy {
        fun button(name: String, icon: Int, command: SessionCommand) =
            CommandButton.Builder().setDisplayName(name).setIconResId(icon).setSessionCommand(command).build()
        ImmutableList.of(button("-15 s", R.drawable.ic_replay_15, seekBack), button("+15 s", R.drawable.ic_forward_15, seekForward))
    }

    private val callback = object : MediaSession.Callback {
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult =
            MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(seekBack).add(seekForward).build(),
                )
                .setCustomLayout(seekButtons)
                .build()

        override fun onCustomCommand(
            session: MediaSession, controller: MediaSession.ControllerInfo, customCommand: SessionCommand, args: Bundle,
        ): ListenableFuture<SessionResult> {
            when (customCommand.customAction) {
                seekBack.customAction -> session.player.seekBack()
                seekForward.customAction -> session.player.seekForward()
            }
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Not stopSelf(): Media3 keeps the service in front for 10 minutes after a pause, and Android does not stop a service
        // that is in front.
        if (holding()) return
        if (exo?.playWhenReady != true || !isPlaybackOngoing) { pauseAllPlayersAndStopSelf(); AppGraph.saveNow() }
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.let { if (it.isHeld) it.release() }
        headphones?.let { getSystemService(AudioManager::class.java)?.unregisterAudioDeviceCallback(it) }
        controller.detach()
        AppGraph.saveNow()
        session?.release()
        exo?.release()
        session = null
        exo = null
        super.onDestroy()
    }

    enum class Work { None, Waiting, Now }

    companion object {
        const val STEP_MS = 15_000L
        /** After that long without network, the service may go. */
        const val MAX_WAIT_MS = 30 * 60_000L
        private const val AWAKE_MS = 3 * 60_000L
        private const val MOBILE_START_BITRATE = 500_000L
        private val MOBILE = intArrayOf(C.NETWORK_TYPE_2G, C.NETWORK_TYPE_3G, C.NETWORK_TYPE_4G)
        private val HEADPHONES = setOf(
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
        ) + (if (Build.VERSION.SDK_INT >= 31) setOf(AudioDeviceInfo.TYPE_BLE_HEADSET) else emptySet())

        /** No sound for a moment, but the lesson is meant to go on. [busy]: the app is looking for what comes next. */
        fun work(view: PlayerView, busy: Boolean): Work = when {
            busy || view.status == PlayerView.Status.Resolving && view.wantPlay || view.countdownEndsAt != null -> Work.Now
            view.status == PlayerView.Status.WaitingNetwork && view.wantPlay -> Work.Waiting
            // A removed video: the next lesson starts by itself in a moment.
            view.status == PlayerView.Status.Blocked && view.wantPlay && view.upNext != null &&
                (view.reason == BlockReason.Gone || view.reason == BlockReason.NoStream) -> Work.Now
            else -> Work.None
        }
    }
}
