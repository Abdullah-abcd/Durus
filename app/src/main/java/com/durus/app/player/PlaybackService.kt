package com.durus.app.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.durus.app.R
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.durus.app.ui.MainActivity
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Keeps the lesson playing with the screen off, with controls on the lock screen and in notifications. */
@androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(15_000)
            .setSeekForwardIncrementMs(15_000)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            // Media3's own alarms, on by default since 1.9: a cut of the network is ours to wait for, and a
            // long phone call is not a failure (a repair would start the lesson again during the call).
            .setStuckBufferingDetectionTimeoutMs(Playback.MAX_WAIT_MS.toInt())
            .setStuckSuppressedDetectionTimeoutMs(24 * 3_600_000)
            .build()
        val player = Playback.attach(exo)
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).setAction(MainActivity.ACTION_OPEN_PLAYING).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        watchHeadphones(exo)
        keepAliveWhileBusy(exo)
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(callback)
            .setCustomLayout(seekButtons)
            .build()
    }

    private val scope = com.durus.app.core.BackgroundErrors.scope(kotlinx.coroutines.Dispatchers.Main)
    private var wakeLock: PowerManager.WakeLock? = null
    /** Media3 wanted to change the notification while we were holding it. */
    private var updateSkipped = false

    /**
     * A repair, or the step from one lesson to the next, has moments without sound. With the screen off,
     * Media3 would give up the foreground then, and Android would not let it back. So the notification
     * stays as it is meanwhile, and the processor stays awake for the work itself (never while only
     * waiting for the network).
     */
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        if (!startInForegroundRequired && holding()) { updateSkipped = true; return }
        updateSkipped = false
        super.onUpdateNotification(session, startInForegroundRequired)
    }

    private var waitedTooLong = false
    private fun holding() = Playback.state.value.let { it.busy || (it.waitingNetwork && !waitedTooLong) }

    private fun keepAliveWhileBusy(exo: ExoPlayer) {
        val lock = getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "durus:next")?.apply { setReferenceCounted(false) }
        wakeLock = lock
        scope.launch {
            Playback.state.map { it.busy to it.waitingNetwork }.distinctUntilChanged().collectLatest { (busy, waiting) ->
                waitedTooLong = false
                // The time limit is a safety net: nothing can keep the phone awake for longer.
                if (busy) lock?.acquire(3 * 60_000L) else if (lock?.isHeld == true) lock.release()
                if (waiting && !busy) { delay(Playback.MAX_WAIT_MS); waitedTooLong = true }
                val s = session
                if (!holding() && updateSkipped && s != null) onUpdateNotification(s,
                    exo.playWhenReady && (exo.playbackState == Player.STATE_READY || exo.playbackState == Player.STATE_BUFFERING))
            }
        }
    }

    /**
     * Headphones plugged in or a Bluetooth headset connected: the last lesson paused (within 24 hours,
     * e.g. overnight) plays again. Unplugging pauses (Android's "becoming noisy").
     */
    private fun watchHeadphones(exo: ExoPlayer) {
        val audio = getSystemService(android.media.AudioManager::class.java) ?: return
        var pausedAt = 0L
        exo.addListener(object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { if (!isPlaying) pausedAt = System.currentTimeMillis() }
        })
        val kinds = setOf(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET,
            android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES, android.media.AudioDeviceInfo.TYPE_USB_HEADSET) +
            (if (android.os.Build.VERSION.SDK_INT >= 31) setOf(android.media.AudioDeviceInfo.TYPE_BLE_HEADSET) else emptySet())
        var first = true
        headphones = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out android.media.AudioDeviceInfo>) {
                // The first call lists what was already there: not a new connection.
                if (first) { first = false; return }
                if (added.none { it.type in kinds }) return
                val ready = exo.mediaItemCount > 0 && exo.playbackState != androidx.media3.common.Player.STATE_ENDED
                if (ready && !exo.isPlaying && System.currentTimeMillis() - pausedAt < 24 * 3_600_000L) {
                    Playback.playOrRecover()
                }
            }
        }
        audio.registerAudioDeviceCallback(headphones, android.os.Handler(android.os.Looper.getMainLooper()))
    }
    private var headphones: android.media.AudioDeviceCallback? = null

    // -15 s / +15 s buttons in the notification and on the lock screen.
    private val seekBack = SessionCommand("durus.SEEK_BACK", Bundle.EMPTY)
    private val seekForward = SessionCommand("durus.SEEK_FORWARD", Bundle.EMPTY)

    private val seekButtons: ImmutableList<CommandButton> by lazy {
        ImmutableList.of(
            CommandButton.Builder()
                .setDisplayName("-15 s")
                .setIconResId(R.drawable.ic_replay_15)
                .setSessionCommand(seekBack)
                .build(),
            CommandButton.Builder()
                .setDisplayName("+15 s")
                .setIconResId(R.drawable.ic_forward_15)
                .setSessionCommand(seekForward)
                .build(),
        )
    }

    private val callback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                .add(seekBack).add(seekForward).build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(commands)
                .setCustomLayout(seekButtons)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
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
        val p = session?.player
        if (p == null || !p.playWhenReady || p.playbackState == Player.STATE_IDLE || !isPlaybackOngoing) {
            // Not stopSelf(): Media3 keeps the service in front for 10 minutes after a pause, and Android
            // does not stop a service that is in front.
            pauseAllPlayersAndStopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        wakeLock?.let { if (it.isHeld) it.release() }
        headphones?.let { getSystemService(android.media.AudioManager::class.java)?.unregisterAudioDeviceCallback(it) }
        Playback.detach()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
