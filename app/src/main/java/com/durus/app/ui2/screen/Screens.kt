package com.durus.app.ui2.screen

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.durus.app.R
import com.durus.app.ui2.component.EmptyState
import com.durus.app.ui2.design.DurusIcons
import com.durus.app.ui2.nav.Route
import com.durus.app.ui2.nav.part

/** Route → screen. The compiler refuses a [Route] that has no screen here. */
@Composable
fun ScreenOf(route: Route) = when (route) {
    Route.Today -> TodayScreen()
    Route.Explore -> ExploreScreen()
    Route.Words -> WordsScreen()
    Route.Thread -> ThreadScreen()
    Route.Paths -> PathsScreen()
    is Route.Path -> PathScreen(route.id)
    Route.Welcome -> WelcomeScreen()
    is Route.Subject -> SubjectScreen(route.id)
    is Route.Scholar -> ScholarScreen(route.id)
    is Route.Biography -> BiographyScreen(route.scholarId)
    is Route.Sources -> SourcesScreen(route.scholarId, route.point)
    is Route.Book -> BookScreen(route.id, route.channel)
    is Route.Shelf -> ShelfScreen(route.kind)
    is Route.Channel -> ChannelScreen(route.id)
    is Route.Compilation -> CompilationScreen(route.id)
    is Route.Shorts -> ShortsScreen(route.startId)
    Route.Quran -> QuranScreen()
    is Route.Reciter -> ReciterScreen(route.key)
    is Route.Surah -> SurahScreen(route.number)
    is Route.Cards -> CardsScreen(route.videoId)
    Route.Settings -> SettingsScreen()
}

/** Until the screen is made (steps B9b and after). */
internal fun LazyListScope.stillEmpty() = part("empty") { EmptyState(DurusIcons.Layers, stringResource(R.string.ui2_soon)) }
