package com.durus.app.ui.channel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Channel
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page

class ChannelViewModel(val channel: Channel) : ViewModel() {
    data class State(
        val avatar: String? = null,
        val videos: List<QueueItem> = emptyList(),
        val videosNext: Page? = null,
        val playlists: List<PlaylistRef> = emptyList(),
        val playlistsNext: Page? = null,
        val loading: Boolean = true,
        val error: Boolean = false,
    )

    private val source = AppGraph.newPipe
    private val _state = MutableStateFlow(State(avatar = channel.avatar))
    val state: StateFlow<State> = _state.asStateFlow()
    val favorites = AppGraph.library.favorites
    val progress = AppGraph.library.progress
    val favoriteKey = Favorite.channel(channel).key

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = false) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val header = source.channelHeader(channel.url)
                    AppGraph.catalog.rememberHeader(channel, header)
                    _state.update { it.copy(avatar = header.avatar ?: it.avatar) }
                    val v = source.channelVideos(channel, null)
                    _state.update { it.copy(videos = v.items, videosNext = v.next) }
                    val p = source.channelPlaylists(channel, null)
                    _state.update { it.copy(playlists = p.items, playlistsNext = p.next, loading = false) }
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = it.videos.isEmpty()) }
            }
        }
    }

    fun moreVideos() = loadMore(_state.value.videosNext) { page ->
        val v = source.channelVideos(channel, page)
        _state.update { it.copy(videos = it.videos + v.items, videosNext = v.next) }
    }

    /** Every video of the channel (all pages), for "download all". */
    val preparingDownload = MutableStateFlow(false)

    fun allVideos(onReady: (List<com.durus.app.data.model.QueueItem>) -> Unit) {
        if (preparingDownload.value) return
        preparingDownload.value = true
        viewModelScope.launch {
            val all = withContext(Dispatchers.IO) {
                val list = _state.value.videos.toMutableList()
                var page = _state.value.videosNext
                while (page != null) {
                    val r = runCatching { source.channelVideos(channel, page) }.getOrNull() ?: break
                    list += r.items
                    page = r.next
                }
                list.distinctBy { it.videoId }
            }
            preparingDownload.value = false
            onReady(all)
        }
    }

    fun morePlaylists() = loadMore(_state.value.playlistsNext) { page ->
        val p = source.channelPlaylists(channel, page)
        _state.update { it.copy(playlists = it.playlists + p.items, playlistsNext = p.next) }
    }

    private fun loadMore(page: Page?, block: (Page) -> Unit) {
        if (page == null || _state.value.loading) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { block(page) } }
            _state.update { it.copy(loading = false) }
        }
    }

    fun toggleFavorite() =
        AppGraph.library.toggleFavorite(Favorite.channel(channel.copy(avatar = _state.value.avatar)))
}
