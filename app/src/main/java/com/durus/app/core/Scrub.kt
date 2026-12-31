package com.durus.app.core

/** The net under every automatic report (stack traces carry messages): no web address, IP address nor file path. */
object Scrub {
    private val url = Regex("[a-zA-Z][a-zA-Z0-9+.-]*://[^\\s\"'<>]+")
    private val path = Regex("(?<![\\w.])/(?:data|storage|sdcard|mnt|system|proc|apex|vendor)/[^\\s:\"'()]*")
    private val ipv4 = Regex("(?<!\\d)(?:\\d{1,3}\\.){3}\\d{1,3}(?!\\d)")
    /** With a digit, and shortened (« :: ») or with five colons or more: a time of day (12:30:45) has two, « C::d » none. */
    private val ipv6 = Regex("(?<![\\w:])(?=[a-fA-F:]*[0-9])(?=[0-9a-fA-F:]*::|(?:[0-9a-fA-F]{1,4}:){5})[0-9a-fA-F]{0,4}(?::[0-9a-fA-F]{0,4}){2,7}(?:%\\w+)?(?!\\w)")

    /* IPv4 goes first: « ::ffff:1.2.3.4 » would be cut in two by the IPv6 rule. A full stop may follow an address. */
    fun clean(text: String): String = text.replace(url, "<url>").replace(path, "<path>").replace(ipv4, "<ip>").replace(ipv6, "<ip>")
}
