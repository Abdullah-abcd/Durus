package com.durus.app.player2

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.durus.core.player.NetState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The network as the player needs it: does it really reach internet, and is it paid for. Changes count after 3 s (§3.4). */
class NetWatch(context: Context, private val scope: CoroutineScope, private val tell: (NetState) -> Unit) {
    /** [turn] grows with each other network: moving from Wi-Fi to 4G is news even when both work. */
    private data class Now(val net: NetState, val turn: Int = 0)

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val now = MutableStateFlow(Now(read(connectivity.getNetworkCapabilities(connectivity.activeNetwork))))
    private var network: Network? = null

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            val other = this@NetWatch.network != null && this@NetWatch.network != network
            this@NetWatch.network = network
            now.value = Now(read(caps), now.value.turn + if (other) 1 else 0)
        }
        override fun onLost(network: Network) { now.value = now.value.copy(net = now.value.net.copy(validated = false)) }
    }

    fun start() {
        tell(now.value.net)
        connectivity.registerDefaultNetworkCallback(callback)
        scope.launch { settled(now).drop(1).map { it.net }.collect { tell(it) } }
    }

    private fun read(caps: NetworkCapabilities?) = NetState(
        validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
        metered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true,
    )

    companion object {
        const val SETTLE_MS = 3_000L

        @OptIn(FlowPreview::class)
        fun <T> settled(changes: kotlinx.coroutines.flow.Flow<T>) = changes.debounce(SETTLE_MS).distinctUntilChanged()
    }
}
