package com.durus.app.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Online / offline, updated live (offline = the app shows only downloaded lessons). */
object NetworkState {
    private val _online = MutableStateFlow(true)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    /** Grows each time the phone moves to another network (Wi-Fi, 4G, another Wi-Fi…). */
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()

    /** Grows each time internet works again: after a cut (even on the same network) or on another network. */
    private val _returns = MutableStateFlow(0)
    val returns: StateFlow<Int> = _returns.asStateFlow()

    private var last: Network? = null
    private var manager: ConnectivityManager? = null

    /** No internet right now. The phone is asked too: [online] only says so a few seconds later. */
    fun cut(): Boolean = !online.value || manager.let { it != null && it.activeNetwork == null }
    private var state = LinkState(true)
    private lateinit var scope: CoroutineScope
    private var check: Job? = null

    fun init(context: Context, io: CoroutineScope) {
        scope = io
        val cm = context.getSystemService(ConnectivityManager::class.java)
        manager = cm
        state = LinkState(cm.getNetworkCapabilities(cm.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true)
        _online.value = state.online
        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = synchronized(this@NetworkState) {
                val changed = last != null && last != network
                last = network
                if (changed) { Route.reset(); _changes.update { it + 1 } }
                // Whether it really works comes just after, in onCapabilitiesChanged.
                on(LinkState.Link.UNVERIFIED)
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = synchronized(this@NetworkState) {
                val link = if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) LinkState.Link.VERIFIED
                    else LinkState.Link.UNVERIFIED
                // Called for every change of signal: only what matters goes further.
                if (link != state.link || state.mustCheck) on(link)
            }

            override fun onLost(network: Network) = synchronized(this@NetworkState) { on(LinkState.Link.NONE) }
        })
    }

    /** A server of ours or YouTube answered: whatever Android thinks, there is internet. */
    fun reached() {
        if (!state.mustCheck) return
        synchronized(this) { if (state.afterGrace(answers = true)) _returns.update { it + 1 }; _online.value = state.online }
    }

    /** Always called with the lock held. */
    private fun on(link: LinkState.Link) {
        if (state.onLink(link)) _returns.update { it + 1 }
        if (!state.mustCheck) { check?.cancel(); check = null; _online.value = state.online; return }
        if (check?.isActive == true) return // it reads the newest state when it ends
        // A cut of a second is not shown. Already offline: no hurry, no useless requests.
        val wait = if (_online.value) 3_000L else 15_000L
        check = scope.launch {
            delay(wait)
            val answers = state.link == LinkState.Link.UNVERIFIED && com.durus.app.net.Http.internetAnswers()
            synchronized(this@NetworkState) {
                if (state.afterGrace(answers)) _returns.update { it + 1 }
                _online.value = state.online
                check = null
            }
        }
    }
}
