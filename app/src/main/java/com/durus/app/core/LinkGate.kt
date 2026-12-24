package com.durus.app.core

/** Links that come from outside (WhatsApp, YouTube "share"). */
object LinkGate {
    /**
     * Android gives the same link again when the screen is made again (dark mode, language, back from the
     * recent apps): it was already opened, it must not replace what is playing now.
     */
    fun isNew(screenRestored: Boolean, fromRecents: Boolean) = !screenRestored && !fromRecents

    enum class Answer { PLAY, NOT_IN_DURUS, UNKNOWN }

    /**
     * Only the channels of the list are played. [channelId] empty: we could not find out. [published]: a lesson of the published
     * catalogue plays, even when the list of the app does not have its channel yet (the player says the same).
     */
    fun check(channelId: String?, allowed: Set<String>, published: Boolean = false): Answer = when {
        published -> Answer.PLAY
        channelId.isNullOrEmpty() || allowed.isEmpty() -> Answer.UNKNOWN
        channelId in allowed -> Answer.PLAY
        else -> Answer.NOT_IN_DURUS
    }
}
