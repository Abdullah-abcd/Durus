package com.durus.app.ui.playlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.core.AppGraph
import com.durus.app.data.model.Favorite
import com.durus.app.data.model.PlaylistRef
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaylistViewModel(val ref: PlaylistRef, private val channelName: String) : ViewModel() {
    data class State(
        val name: String = "",
        val items: List<QueueItem> = emptyList(),
        val loading: Boolean = true,
        val error: Boolean = false,
    )

    val key = "pl:${ref.url}"
    private val _state = MutableStateFlow(State(name = ref.name))
    val state: StateFlow<State> = _state.asStateFlow()
    val favorites = AppGraph.library.favorites
    val progress = AppGraph.library.progress

    /** Where the user stopped in this playlist, if anywhere (refreshes as they watch). */
    val saved = MutableStateFlow<QueueContext?>(null)

    init {
        load()
        viewModelScope.launch {
            AppGraph.library.continueWatching.collect {
                saved.value = withContext(Dispatchers.IO) { AppGraph.library.context(key)?.takeIf { c -> !c.finished } }
            }
        }
    }

    fun load() {
        _state.update { it.copy(loading = true, error = false) }
        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.IO) {
                    AppGraph.newPipe.playlist(ref.url) { partial ->
                        _state.update { it.copy(name = partial.name, items = partial.items) }
                    }
                }
                _state.update { it.copy(name = data.name, items = data.items, loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = it.items.isEmpty()) }
            }
        }
    }

    fun toggleFavorite() =
        AppGraph.library.toggleFavorite(Favorite.playlist(ref.copy(name = _state.value.name.ifBlank { ref.name }), channelName))
}
