package com.durus.app.ui.home

import com.durus.app.update.UpdateSearch
import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.update.Updater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(private val app: Application) : AndroidViewModel(app) {
    private val catalog = AppGraph.catalog
    private val library = AppGraph.library

    val rows = catalog.rows
    val latest = catalog.latest
    val channels = catalog.channels
    val refreshProgress = catalog.refreshProgress
    val continueWatching = library.continueWatching
    val favorites = library.favorites
    val progress = library.progress

    val refreshing = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val update = MutableStateFlow<Updater.Update?>(null)
    val updating = MutableStateFlow(false)
    val updateProgress = MutableStateFlow(0f)

    init {
        refresh(auto = true)
        // Again after a network that was not ready.
        viewModelScope.launch { UpdateSearch.find()?.let { update.value = it } }
        // Tapping the update notification: check and install right away.
        viewModelScope.launch {
            Updater.installRequested.collect { requested ->
                if (requested) {
                    Updater.installRequested.value = false
                    update.value = Updater.check() ?: update.value
                    installUpdate(getApplication())
                }
            }
        }
    }

    fun refresh(auto: Boolean = false) {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            // Check the app update first: no need to wait for all channels.
            launch { Updater.check()?.let { update.value = it } }
            try {
                val added = catalog.refresh(auto)
                if (added > 0) message.value = app.getString(R.string.new_videos, added)
                else if (!auto) message.value = app.getString(R.string.up_to_date)
            } catch (e: Exception) {
                if (!auto) message.value = app.getString(R.string.error_loading)
            } finally {
                refreshing.value = false
            }
        }
    }

    /** Downloads the update in the background as soon as it is known. */
    fun prefetchUpdate(context: Context) {
        val u = update.value ?: return
        viewModelScope.launch { Updater.prefetch(context.applicationContext, u) }
    }

    fun removeFromContinue(key: String) = library.removeFromContinue(key)

    fun installUpdate(context: Context) {
        val u = update.value ?: return
        // Two taps (banner, then notification) must not start two installs.
        if (updating.value) return
        if (!Updater.canInstall(context)) {
            message.value = app.getString(R.string.allow_install)
            Updater.openInstallPermission(context)
            return
        }
        // Feedback at once: the bar starts at 0 and fills with the download.
        updateProgress.value = 0f
        updating.value = true
        viewModelScope.launch {
            try {
                // Full bar and "Durus will close and reopen" during the swap; cancelled, refused or left:
                // it returns and the button comes back.
                Updater.downloadAndInstall(context, u) { updateProgress.value = it }
            } catch (e: Exception) {
                message.value = app.getString(R.string.error_loading)
            } finally {
                updating.value = false
            }
        }
    }
}
