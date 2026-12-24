@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.player2

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.durus.core.player.Event
import com.durus.core.player.Phase

/**
 * ExoPlayer as the notification, the headset and the screens see it: they watch the real player, but every order goes through
 * the machine. Only the 2× of a long press goes straight to the player: it is not kept.
 */
class MachinePlayer(private val exo: ExoPlayer, private val controller: PlayerController) : ForwardingPlayer(exo) {
    private val extra = intArrayOf(
        Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
        Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
    )

    override fun getAvailableCommands(): Player.Commands = super.getAvailableCommands().buildUpon().addAll(*extra).build()
    override fun isCommandAvailable(command: Int): Boolean = command in extra || super.isCommandAvailable(command)

    override fun play() = controller.send(Event.Want(true))
    override fun pause() = controller.send(Event.Want(false))
    override fun setPlayWhenReady(playWhenReady: Boolean) = controller.send(Event.Want(playWhenReady))
    override fun stop() = pause()
    /** "Play" on an empty player calls this first; the machine prepares when it has to. */
    override fun prepare() = Unit

    override fun seekTo(positionMs: Long) = controller.send(Event.SeekTo(positionMs))
    override fun seekTo(mediaItemIndex: Int, positionMs: Long) = seekTo(maxOf(positionMs, 0))
    override fun seekToDefaultPosition() = seekTo(0)
    override fun seekToDefaultPosition(mediaItemIndex: Int) = seekTo(0)
    override fun seekBack() = seekTo((currentPosition - seekBackIncrement).coerceAtLeast(0))
    override fun seekForward() = seekTo(currentPosition + seekForwardIncrement)

    override fun hasNextMediaItem(): Boolean = controller.steps.hasNext()
    override fun hasPreviousMediaItem(): Boolean = true
    override fun seekToNext() = controller.steps.next()
    override fun seekToNextMediaItem() = controller.steps.next()
    override fun seekToPrevious() = controller.steps.previous()
    override fun seekToPreviousMediaItem() = controller.steps.previous()

    // Nothing in ExoPlayer (restored after Android closed the app): the place comes from the state.
    override fun getCurrentPosition(): Long = known()?.posMs ?: super.getCurrentPosition()
    override fun getContentPosition(): Long = known()?.posMs ?: super.getContentPosition()
    override fun getDuration(): Long = known()?.durMs?.takeIf { it > 0 } ?: super.getDuration()

    private fun known() = if (exo.mediaItemCount > 0 || controller.playerState.value.phase == Phase.Idle) null else controller.position.value
}

/** What "next" and "previous" mean for the list on screen (the notification and the headset follow it). */
interface Steps {
    fun hasNext(): Boolean
    fun next()
    fun previous()
}
