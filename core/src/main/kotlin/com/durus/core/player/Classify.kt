package com.durus.core.player

import com.durus.core.gate.DenyReason
import com.durus.core.gate.GateDeniedException
import java.io.FileNotFoundException
import java.io.IOException

/**
 * [fromGate]: our own gate said no, YouTube was not asked, so nobody is punished for it.
 * [retryAt]: not before that time.
 */
data class Classified(val cls: FailureClass, val fromGate: Boolean = false, val retryAt: Long? = null)

/** What is known about a failure. [playerCode] = Media3 `PlaybackException.errorCode`; [host] = of the refused request. */
data class ErrorSignal(
    val error: Throwable? = null,
    val message: String = "",
    val httpStatus: Int? = null,
    val host: String? = null,
    val playerCode: Int? = null,
    val fromFile: Boolean = false,
)

/**
 * Class names are read as well as messages, because R8 may rename the classes: keep the names of NewPipe's exceptions
 * in the R8 rules (lot B14). Order matters: "sign in" is said for robots, private videos and age limits alike.
 */
fun classify(signal: ErrorSignal): Classified {
    val chain = generateSequence(signal.error) { it.cause }.take(8).toList()
    chain.firstNotNullOfOrNull { it as? GateDeniedException }?.let { return ofGate(it) }

    val names = chain.flatMap { e -> generateSequence<Class<*>>(e.javaClass) { it.superclass }.map { it.simpleName }.toList() }.toSet()
    val text = (chain.mapNotNull { it.message } + signal.message).joinToString("\n").lowercase().replace('’', '\'')
    fun named(vararg any: String) = any.any { it in names }
    fun says(vararg any: String) = any.any { it in text }
    val status = signal.httpStatus

    val cls = when {
        named("SignInConfirmNotBotException", "ReCaptchaException") || says("not a bot", "recaptcha", "rate-limited", "isn't available, try again later") || status == 429 ->
            FailureClass.Refused
        named("PrivateContentException", "PaidContentException", "GeographicRestrictionException", "AccountTerminatedException",
            "UnsupportedContentInCountryException", "YoutubeMusicPremiumContentException") ||
            says("video is private", "private video", "video unavailable", "video is unavailable", "no longer available", "has been removed", "account has been terminated") ->
            FailureClass.Gone
        named("AgeRestrictedContentException") || says("confirm your age", "no playable stream") ->
            FailureClass.NoStream
        says("login_required") -> FailureClass.Refused
        named("FileNotFoundException") || chain.any { it is FileNotFoundException } || says("enoent") -> FailureClass.LocalMissing
        signal.fromFile && signal.playerCode in 2000..4999 -> FailureClass.LocalMissing
        named("StuckPlayerException") || signal.playerCode == 1003 -> FailureClass.Stuck
        status == 403 || status == 410 || status == 404 || status == 416 ->
            if (signal.host == null || signal.host.endsWith("googlevideo.com")) FailureClass.ExpiredLink else FailureClass.Unknown
        status == 408 || status in 500..599 -> FailureClass.Network
        signal.playerCode in 3000..5999 || named("ParserException", "DecoderInitializationException", "MediaCodecDecoderException",
            "UnrecognizedInputFormatException") -> FailureClass.Format
        // Bad status, bad content type, no permission, read out of range: the link, not the network.
        signal.playerCode in listOf(2003, 2004, 2006, 2008) -> FailureClass.ExpiredLink
        signal.playerCode == 2005 -> FailureClass.LocalMissing
        signal.playerCode in 2000..2999 || chain.any { it is IOException } || named("IOException") -> FailureClass.Network
        else -> FailureClass.Unknown
    }
    return Classified(cls)
}

private fun ofGate(e: GateDeniedException): Classified = when (e.denied.why) {
    DenyReason.Closed -> Classified(FailureClass.Refused, fromGate = true, retryAt = e.denied.retryAt)
    // Nothing is broken: wait like for the network, and start alone when there is room again.
    DenyReason.Budget, DenyReason.Superseded -> Classified(FailureClass.Network, fromGate = true, retryAt = e.denied.retryAt)
}
