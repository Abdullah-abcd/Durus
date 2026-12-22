package com.durus.app.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Online / offline, updated live (offline = the app shows only downloaded lessons). */
object NetworkState {
    private val _online = MutableStateFlow(true)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    /** Grows each time the phone moves to another network (Wi-Fi, 4G, another Wi-Fi…). */
    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes.asStateFlow()
    private var last: Network? = null

    fun init(context: Context) {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        _online.value = cm.getNetworkCapabilities(cm.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _online.value = true
                val changed = last != null && last != network
                last = network
                if (changed) { Route.reset(); _changes.value++ }
            }
            override fun onLost(network: Network) { _online.value = false }
        })
    }
}
