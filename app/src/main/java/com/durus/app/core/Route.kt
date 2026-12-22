package com.durus.app.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Dns
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Which of the phone's two internet addresses is used to talk to YouTube.
 *
 * YouTube sometimes refuses one address ("confirm you're not a bot"). A phone often has two, IPv6
 * (Android's first choice) and IPv4: when one is refused, the other is tried. When both are, [refused]
 * becomes true and the app says so; everything starts afresh when the phone changes network.
 */
object Route {
    private const val MEMORY_MS = 30 * 60_000L

    @Volatile var ipv4Only = false
        private set

    /** True once IPv4 was forced since the app started (then links made for IPv4 must be read with IPv4). */
    @Volatile var ipv4Used = false
        private set

    private var refusedNormal = 0L
    private var refusedIpv4 = 0L

    private val _refused = MutableStateFlow(false)
    /** YouTube refuses this network, whichever address is used. */
    val refused: StateFlow<Boolean> = _refused.asStateFlow()

    /** Only IPv4 addresses (all of them if the server has no IPv4). */
    object Ipv4Dns : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            return all.filterIsInstance<Inet4Address>().ifEmpty { all }
        }
    }

    /**
     * YouTube refused a request sent with [wasIpv4]. Returns true if the same request is worth sending
     * again, now through the other address.
     */
    @Synchronized
    fun onRefused(wasIpv4: Boolean, host: String): Boolean {
        val now = System.currentTimeMillis()
        if (wasIpv4) refusedIpv4 = now else refusedNormal = now
        if (wasIpv4 != ipv4Only) return true // already changed by another request
        val otherRefusedAt = if (wasIpv4) refusedNormal else refusedIpv4
        val twoAddresses = wasIpv4 || runCatching {
            val all = Dns.SYSTEM.lookup(host)
            all.any { it is Inet4Address } && all.any { it is Inet6Address }
        }.getOrDefault(false)
        if (!twoAddresses || now - otherRefusedAt < MEMORY_MS) {
            _refused.value = true
            return false
        }
        ipv4Only = !wasIpv4
        if (ipv4Only) ipv4Used = true
        return true
    }

    /** The other address could not be reached: use [toIpv4] again; this network has no way to YouTube. */
    @Synchronized
    fun goBack(toIpv4: Boolean) {
        val now = System.currentTimeMillis()
        if (toIpv4) refusedNormal = now else refusedIpv4 = now
        ipv4Only = toIpv4
        _refused.value = true
    }

    /** YouTube accepted a request. */
    fun onAccepted() { _refused.value = false }

    /** The phone is on another network: another address, nothing is known about it. */
    @Synchronized
    fun reset() {
        ipv4Only = false; refusedNormal = 0; refusedIpv4 = 0
        _refused.value = false
    }
}
