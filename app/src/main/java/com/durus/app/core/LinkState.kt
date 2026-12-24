package com.durus.app.core

/**
 * Is there really internet? Android says "connected" for a hotel Wi-Fi that answers nothing, and loses
 * the network for a second when passing from Wi-Fi to 4G. Pure logic: see [NetworkState].
 */
class LinkState(online: Boolean) {
    enum class Link { NONE, /** Connected, but Android could not reach the internet with it. */ UNVERIFIED, VERIFIED }

    var link = if (online) Link.UNVERIFIED else Link.NONE
        private set
    /** What the screens show. */
    var online = online
        private set
    /** False from the moment the link is lost or doubtful, before [online] says so. */
    private var good = false

    /** True: the internet just came back. False: nothing new, or [mustCheck]. */
    fun onLink(now: Link): Boolean {
        link = now
        if (now != Link.VERIFIED) { good = false; return false }
        return markGood()
    }

    val mustCheck: Boolean get() = !good

    /** After a few seconds without a sure link. [answers]: we tried ourselves and it works. True: it came back. */
    fun afterGrace(answers: Boolean): Boolean {
        if (good) return false
        if (link != Link.NONE && answers) return markGood()
        online = false
        return false
    }

    private fun markGood(): Boolean {
        val back = !good
        good = true; online = true
        return back
    }
}
