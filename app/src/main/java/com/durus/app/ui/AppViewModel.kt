package com.durus.app.ui

import android.app.Application
import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.R
import com.durus.app.data.Channel
import com.durus.app.data.Feed
import com.durus.app.data.PlaylistRef
import com.durus.app.data.QueueContext
import com.durus.app.data.QueueItem
import com.durus.app.data.Store
import com.durus.app.data.Video
import com.durus.app.data.Whitelist
import com.durus.app.player.Playback
import com.durus.app.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page

class AppViewModel(private val app: Application) : AndroidViewModel(app) {

    // ---- navigation ----
    sealed interface Screen {
        data object Home : Screen
        data class ChannelPage(val channel: Channel) : Screen
        data class PlaylistPage(val ref: PlaylistRef) : Screen
        data class ScholarPage(val name: String) : Screen
        data object Player : Screen
    }

    val backStack = mutableStateListOf<Screen>(Screen.Home)

    fun open(screen: Screen) {
        if (backStack.lastOrNull() == screen) return
        if (screen == Screen.Player) backStack.remove(Screen.Player)
        backStack.add(screen)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    // ---- home ----
    val channels = MutableStateFlow<List<Channel>>(emptyList())
    val latest = MutableStateFlow<List<Video>>(emptyList())
    /** One row per scholar on the home screen (channels dedicated to him + their latest videos). */
    data class HomeRow(val title: String, val channels: List<Channel>, val videos: List<Video>, val haram: Boolean)

    val rows = MutableStateFlow<List<HomeRow>>(emptyList())
    val refreshProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val continueList = MutableStateFlow<List<QueueContext>>(emptyList())
    val progress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val refreshing = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)

    // ---- updates ----
    val update = MutableStateFlow<Updater.Update?>(null)
    val updating = MutableStateFlow(false)

    init {
        Playback.onContextSaved = { reloadContinue() }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val list = Whitelist.load(app).map { ch ->
                    Store.resolvedChannel(ch.url)?.let { ch.copy(id = it.id, avatar = it.avatar) } ?: ch
                }
                channels.value = list
                reloadVideos()
                reloadContinueNow()
            }
            refresh(auto = true)
        }
        viewModelScope.launch { update.value = Updater.check() }
    }

    fun refresh(auto: Boolean = false) {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            try {
                withContext(Dispatchers.IO) { Whitelist.refresh(app) }
                val list = withContext(Dispatchers.IO) { Whitelist.load(app) }
                channels.value = list.map { ch ->
                    Store.resolvedChannel(ch.url)?.let { ch.copy(id = it.id, avatar = it.avatar) } ?: ch
                }
                val (resolved, added) = Feed.refresh(list) { done, total ->
                    refreshProgress.value = done to total
                    // First launch: show channels as they arrive instead of waiting for all of them.
                    if (done % 100 == 0) viewModelScope.launch(Dispatchers.IO) { reloadVideos() }
                }
                refreshProgress.value = null
                channels.value = resolved
                withContext(Dispatchers.IO) { reloadVideos() }
                if (added > 0) message.value = app.getString(R.string.new_videos, added)
                else if (!auto) message.value = app.getString(R.string.up_to_date)
                if (!auto) update.value = Updater.check()
            } catch (e: Exception) {
                if (!auto) message.value = app.getString(R.string.error_loading)
            } finally {
                refreshing.value = false
                refreshProgress.value = null
            }
        }
    }

    private fun reloadVideos() {
        val chs = channels.value.filter { it.id != null }
        // Quran recitations of the Haram imams have their own rows, not in "Latest lessons".
        latest.value = Store.latestVideos(40, chs.filter { !it.isHaramImam }.map { it.id!! })
        val several = app.getString(R.string.several_scholars)
        rows.value = chs.groupBy { it.scholarGroup ?: several }
            .map { (name, list) ->
                HomeRow(name, list, Store.latestVideos(20, list.map { it.id!! }), list.all { it.isHaramImam })
            }
            .filter { it.videos.isNotEmpty() }
            .sortedWith(
                compareBy<HomeRow> { it.haram }
                    .thenByDescending { it.videos.firstOrNull()?.publishedAt ?: 0L }
            )
        progress.value = Store.allProgress()
    }

    /** Channels dedicated to a scholar first, then channels where he also appears. */
    fun channelsOf(scholar: String): List<Channel> {
        val all = channels.value
        val dedicated = all.filter { it.scholarGroup == scholar }
        val appears = all.filter { it.scholarGroup != scholar && scholar in it.scholars }
        return if (dedicated.isEmpty() && appears.isEmpty()) {
            all.filter { it.scholarGroup == null } // the "several scholars" row
        } else dedicated + appears
    }

    fun openRow(row: HomeRow) {
        if (row.channels.size == 1) open(Screen.ChannelPage(row.channels[0]))
        else open(Screen.ScholarPage(row.title))
    }

    private fun reloadContinueNow() {
        continueList.value = Store.continueWatching()
        progress.value = Store.allProgress()
    }

    fun reloadContinue() {
        viewModelScope.launch(Dispatchers.IO) { reloadContinueNow() }
    }

    // ---- channel page ----
    data class ChannelState(
        val url: String? = null,
        val videos: List<QueueItem> = emptyList(),
        val videosNext: Page? = null,
        val playlists: List<PlaylistRef> = emptyList(),
        val playlistsNext: Page? = null,
        val loading: Boolean = false,
        val error: Boolean = false,
    )

    val channelState = MutableStateFlow(ChannelState())
    private var channelJob: Job? = null

    fun loadChannel(channel: Channel) {
        if (channelState.value.url == channel.url && !channelState.value.error) return
        channelJob?.cancel()
        channelState.value = ChannelState(url = channel.url, loading = true)
        channelJob = viewModelScope.launch {
            try {
                val v = Feed.channelVideos(channel, null)
                channelState.update { it.copy(videos = v.items, videosNext = v.next) }
                val p = Feed.channelPlaylists(channel, null)
                channelState.update { it.copy(playlists = p.items, playlistsNext = p.next, loading = false) }
            } catch (e: Exception) {
                channelState.update { it.copy(loading = false, error = true) }
            }
        }
    }

    fun moreChannelVideos(channel: Channel) {
        val next = channelState.value.videosNext ?: return
        if (channelState.value.loading) return
        channelState.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val v = Feed.channelVideos(channel, next)
                channelState.update { it.copy(videos = it.videos + v.items, videosNext = v.next, loading = false) }
            } catch (e: Exception) {
                channelState.update { it.copy(loading = false) }
            }
        }
    }

    fun moreChannelPlaylists(channel: Channel) {
        val next = channelState.value.playlistsNext ?: return
        if (channelState.value.loading) return
        channelState.update { it.copy(loading = true) }
        viewModelScope.launch {
            try {
                val p = Feed.channelPlaylists(channel, next)
                channelState.update { it.copy(playlists = it.playlists + p.items, playlistsNext = p.next, loading = false) }
            } catch (e: Exception) {
                channelState.update { it.copy(loading = false) }
            }
        }
    }

    // ---- playlist page ----
    data class PlaylistState(
        val url: String? = null,
        val name: String = "",
        val items: List<QueueItem> = emptyList(),
        val loading: Boolean = false,
        val error: Boolean = false,
        val saved: QueueContext? = null,
    )

    val playlistState = MutableStateFlow(PlaylistState())
    private var playlistJob: Job? = null

    fun loadPlaylist(ref: PlaylistRef) {
        if (playlistState.value.url == ref.url && !playlistState.value.error) {
            refreshSavedPlaylist(ref)
            return
        }
        playlistJob?.cancel()
        playlistState.value = PlaylistState(url = ref.url, name = ref.name, loading = true)
        refreshSavedPlaylist(ref)
        playlistJob = viewModelScope.launch {
            try {
                val data = Feed.playlist(ref.url) { partial ->
                    playlistState.update { it.copy(name = partial.name, items = partial.items) }
                }
                playlistState.update { it.copy(name = data.name, items = data.items, loading = false) }
            } catch (e: Exception) {
                playlistState.update { it.copy(loading = false, error = it.items.isEmpty()) }
            }
        }
    }

    private fun refreshSavedPlaylist(ref: PlaylistRef) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = Store.context(playlistKey(ref.url))?.takeIf { !it.finished }
            playlistState.update { it.copy(saved = saved) }
        }
    }

    fun playlistKey(url: String) = "pl:$url"

    // ---- playing ----
    fun playVideo(video: Video) {
        val item = QueueItem(video.id, video.title, video.channelName, video.durationSec)
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { Store.context("v:${video.id}") }
            Playback.play(saved?.copy(finished = false) ?: QueueContext.single(item), 0, null)
            open(Screen.Player)
        }
    }

    fun playList(key: String, title: String, items: List<QueueItem>, index: Int) {
        if (items.isEmpty()) return
        Playback.play(QueueContext(key, title, items), index, null)
        open(Screen.Player)
    }

    fun resume(ctx: QueueContext) {
        Playback.play(ctx, ctx.index, ctx.positionMs)
        open(Screen.Player)
    }

    fun removeFromContinue(ctx: QueueContext) {
        viewModelScope.launch(Dispatchers.IO) {
            Store.removeContext(ctx.key)
            reloadContinueNow()
        }
    }

    // ---- update ----
    fun installUpdate(context: Context) {
        val u = update.value ?: return
        if (!Updater.canInstall(context)) {
            message.value = app.getString(R.string.allow_install)
            Updater.openInstallPermission(context)
            return
        }
        viewModelScope.launch {
            updating.value = true
            try {
                Updater.downloadAndInstall(context, u)
            } catch (e: Exception) {
                message.value = app.getString(R.string.error_loading)
            } finally {
                updating.value = false
            }
        }
    }
}
