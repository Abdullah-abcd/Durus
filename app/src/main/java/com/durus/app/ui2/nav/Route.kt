package com.durus.app.ui2.nav

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.durus.app.R
import com.durus.app.ui2.design.DurusIcons
import kotlinx.serialization.Serializable

/** The five tabs, always in this order. « Mon fil » has no tab: Aujourd'hui leads to it. */
enum class Tab(val label: Int, val icon: ImageVector, val root: Route) {
    TODAY(R.string.ui2_today, DurusIcons.Today, Route.Today),
    PATHS(R.string.ui2_paths_title, DurusIcons.Path, Route.Paths),
    SHORTS(R.string.ui2_tab_shorts, DurusIcons.Short, Route.Shorts()),
    WORDS(R.string.ui2_words, DurusIcons.Words, Route.Words),
    EXPLORE(R.string.ui2_explore, DurusIcons.Explore, Route.Explore),
}

enum class ShelfKind { BOOKS, SCHOLARS, COMPILATIONS }

/**
 * Every screen. Kept with the state of the app when Android closes it: only small data (identifiers), and a new field always
 * with a default value. The player is not here: it is a layer over everything ([ShellState.openPlayer]).
 */
@Serializable
sealed interface Route : NavKey {
    /** No tabs, no mini-player: the screen has the whole phone. Not so for the first screen of a tab ([ShellState.fullScreen]). */
    val fullScreen: Boolean get() = false
    /** Black in both themes: the icons of Android are light. */
    val onBlack: Boolean get() = false

    @Serializable data object Today : Route
    @Serializable data object Explore : Route
    @Serializable data object Words : Route
    @Serializable data object Thread : Route
    /** « Sentiers », and one of them. */
    @Serializable data object Paths : Route
    @Serializable data class Path(val id: String) : Route

    @Serializable data object Welcome : Route { override val fullScreen get() = true }
    @Serializable data class Subject(val id: String) : Route
    @Serializable data class Scholar(val id: String) : Route
    /** His biography, text alone. */
    @Serializable data class Biography(val scholarId: String) : Route
    /** « Toutes les sources ». */
    /** [point]: only the proofs of that point of his page. */
    @Serializable data class Sources(val scholarId: String, val point: Int? = null) : Route
    /** [channel]: the explanation of that channel; null, the one followed or the best. */
    @Serializable data class Book(val id: String, val channel: String? = null) : Route
    /** All the books, scholars or compilations. */
    @Serializable data class Shelf(val kind: ShelfKind) : Route
    @Serializable data class Channel(val id: String) : Route
    @Serializable data class Compilation(val id: String) : Route
    @Serializable data class Shorts(val startId: String? = null) : Route { override val fullScreen get() = true; override val onBlack get() = true }
    @Serializable data object Quran : Route
    /** The surahs of one reciter. [key]: his name as the white list writes it. */
    @Serializable data class Reciter(val key: String) : Route
    /** Who recites surah [number] (1 to 114). */
    @Serializable data class Surah(val number: Int) : Route
    /** The cards: those of one lesson, or those to see again. */
    @Serializable data class Cards(val videoId: String? = null) : Route { override val fullScreen get() = true }
    @Serializable data object Settings : Route
}
