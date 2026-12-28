package com.durus.app.ui.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.durus.app.data.model.Channel
import com.durus.app.data.model.PlaylistRef

sealed interface Screen {
    data object Home : Screen
    data class ChannelPage(val channel: Channel) : Screen
    data class PlaylistPage(val ref: PlaylistRef, val channelName: String, val highlight: String? = null) : Screen
    data class ScholarPage(val name: String) : Screen
    data object Player : Screen
    data object Settings : Screen
    data object Search : Screen
    data object Scholars : Screen
    data object MyList : Screen
    data class TopicPage(val topic: com.durus.app.data.model.Topic) : Screen
    data object Clips : Screen
    data object Inbox : Screen
    data class BookPage(val book: com.durus.app.data.islamic.Book) : Screen
    data class SeriesPage(val level: com.durus.app.data.hub.Level, val subject: String? = null) : Screen
    data class LibraryPage(val kind: com.durus.app.ui.mylist.LibraryKind) : Screen
    data object ScholarPrefs : Screen
    data object ForYou : Screen
    data object Quran : Screen
    data class ReciterPage(val name: String) : Screen
    data class HubPage(val hub: com.durus.app.data.hub.Hub) : Screen
    data class HubSection(val hub: com.durus.app.data.hub.Hub, val index: Int) : Screen

    companion object {
        /** Bottom bar tabs. */
        val tabs = listOf(Home, ForYou, Clips, Quran, MyList)
    }
}

/** The back stack. The only place that knows which screen is shown. */
class Navigator : ViewModel() {
    val backStack = mutableStateListOf<Screen>(Screen.Home)
    val current: Screen get() = backStack.last()
    val canGoBack: Boolean get() = backStack.size > 1

    fun open(screen: Screen) {
        if (current == screen) return
        if (screen == Screen.Player) backStack.remove(Screen.Player)
        backStack.add(screen)
    }

    /** What to say of the link that was just opened (a text of the app). The new interface shows it in its own message; the old one never reads it. */
    var linkWords by mutableStateOf<Int?>(null)
    /** One more for each link touched: the same answer twice is said twice. */
    var linkTurn by mutableStateOf(0)
    var saysLinkWords = false
    val links by lazy { LinkDesk(viewModelScope, this) }

    /** The bottom-bar tab the user is in. */
    val tab: Screen get() = backStack.first()

    fun selectTab(screen: Screen) {
        backStack.clear()
        backStack.add(screen)
    }

    fun back() {
        if (canGoBack) backStack.removeAt(backStack.lastIndex)
    }
}

/** Tapping the tab you are already on: that page goes back to its top. */
object TabReselect {
    val events = kotlinx.coroutines.flow.MutableSharedFlow<Screen>(extraBufferCapacity = 1)
}

/** The navigator, for small components deep in lists (e.g. the scholar door in a menu). */
val LocalNav = androidx.compose.runtime.staticCompositionLocalOf<Navigator?> { null }
