package com.durus.app.player.core

/** Why a video stopped or could not start. Each kind has its own way back. */
enum class Failure {
    /** No answer, cut, too slow: the same thing will work once the network is back. */
    NETWORK,
    /** The link is refused (they expire after a few hours, or when the phone changes network): ask for new ones. */
    LINK,
    /** This phone cannot read this format: try a simpler one. */
    FORMAT,
    /** YouTube refuses this network ("are you a bot?"): insisting makes it worse. */
    REFUSED,
    /** Removed, private, not available here: nothing will help. */
    GONE,
    /** The downloaded file is missing or broken: play it from the internet. */
    FILE,
    UNKNOWN,
}

/**
 * What to do after each failure of ONE playback. Pure logic, no clock, no Android: the player layer
 * gives the facts and carries out the answer.
 */
class Recovery {
    sealed interface Step {
        /** Load again in [delayMs]. [quiet]: nothing to show yet, it normally works within seconds. */
        data class Retry(val delayMs: Long, val quiet: Boolean) : Step
        /** Nothing to do before the network is back ([other]: before the phone is on ANOTHER network). */
        data class WaitNetwork(val other: Boolean) : Step
        data object GiveUp : Step
    }

    /** What the engine is asked for: 0 = best quality, 1 = the same with new links, 2 = safe mode. */
    var engineAttempt = 0
        private set
    /** The saved file was tried and does not work. */
    var skipFile = false
        private set
    private var networkTries = 0
    private var otherTries = 0
    private var healthyMs = 0L

    fun reset() {
        engineAttempt = 0; skipFile = false; networkTries = 0; otherTries = 0; healthyMs = 0
    }

    /** [ms] more of real playback. After [HEALTHY_MS] in a row, past failures are forgotten. */
    fun onPlayed(ms: Long) {
        if (networkTries == 0 && otherTries == 0) return
        healthyMs += ms
        if (healthyMs < HEALTHY_MS) return
        networkTries = 0; otherTries = 0; healthyMs = 0
        // Safe mode stays for the source already playing; the next load starts from normal again.
        engineAttempt = 0
    }

    /** The network is back: the waits start again from the shortest. */
    fun onNetworkBack() { networkTries = 0; otherTries = 0; healthyMs = 0; engineAttempt = maxOf(engineAttempt, 1) }

    /** The user asked for the video again, or the player is stuck: never reuse the same links. */
    fun wantFreshLinks() { engineAttempt = maxOf(engineAttempt, 1) }

    fun next(failure: Failure, online: Boolean): Step {
        healthyMs = 0
        return when (failure) {
            Failure.REFUSED -> Step.WaitNetwork(other = true)
            Failure.GONE -> Step.GiveUp
            Failure.NETWORK -> when {
                !online || networkTries >= DELAYS.size -> Step.WaitNetwork(other = false)
                else -> {
                    val delay = DELAYS[networkTries++]
                    engineAttempt = maxOf(engineAttempt, 1)
                    Step.Retry(delay, quiet = networkTries <= QUIET_TRIES)
                }
            }
            Failure.FILE -> if (skipFile) hard() else { skipFile = true; Step.Retry(0, quiet = true) }
            Failure.LINK, Failure.FORMAT, Failure.UNKNOWN -> hard()
        }
    }

    private fun hard(): Step {
        if (otherTries >= 2) return Step.GiveUp
        otherTries++
        engineAttempt = otherTries
        return Step.Retry(if (otherTries == 1) 0 else 1_000, quiet = true)
    }

    companion object {
        const val HEALTHY_MS = 30_000L
        /** Longer and longer: a network that hesitates gets time, a dead one costs almost no battery. */
        val DELAYS = longArrayOf(1_000, 2_000, 4_000, 8_000, 15_000, 30_000, 60_000)
        private const val QUIET_TRIES = 4
    }
}

/** The kind of failure behind a Media3 error code (see PlaybackException) and an HTTP answer. */
object Failures {
    fun ofPlayer(code: Int, httpStatus: Int?, fromFile: Boolean): Failure = when {
        fromFile && code in 2000..4999 -> Failure.FILE
        httpStatus != null -> when (httpStatus) {
            429 -> Failure.REFUSED
            408, in 500..599 -> Failure.NETWORK
            else -> Failure.LINK
        }
        code == 2005 || code == 2006 || code == 2003 || code == 2004 || code == 2008 -> Failure.LINK
        code in 2000..2999 || code == 1002 || code == 1003 -> Failure.NETWORK
        code in 3000..5999 -> Failure.FORMAT
        else -> Failure.UNKNOWN
    }

    /** While asking YouTube for the links. */
    fun ofRequest(e: Throwable): Failure {
        val chain = generateSequence(e) { it.cause?.takeIf { c -> c !== it } }.take(8).toList()
        fun has(vararg names: String) = chain.any { x -> generateSequence<Class<*>>(x.javaClass) { it.superclass }.any { it.simpleName in names } }
        return when {
            has("SignInConfirmNotBotException", "ReCaptchaException") -> Failure.REFUSED
            has("PrivateContentException", "PaidContentException", "GeographicRestrictionException", "AccountTerminatedException",
                "AgeRestrictedContentException", "UnsupportedContentInCountryException", "YoutubeMusicPremiumContentException") -> Failure.GONE
            chain.any { it is java.io.IOException } -> Failure.NETWORK
            else -> Failure.UNKNOWN
        }
    }
}

/** One number per playback: an answer or an error of an older one is recognised and ignored. */
class PlaybackIds {
    /** What the user asked for last. */
    var requested = 0L
        private set
    /** What is really in the player (0 = nothing). */
    var held = 0L
        private set

    fun request(): Long = ++requested
    fun isCurrent(id: Long) = id == requested
    fun hold(id: Long) { held = id }
    fun playerEmptied() { held = 0 }

    /** An error coming from the player concerns the video asked for only if the player holds that one. */
    val playerErrorCounts: Boolean get() = held != 0L && held == requested
}
