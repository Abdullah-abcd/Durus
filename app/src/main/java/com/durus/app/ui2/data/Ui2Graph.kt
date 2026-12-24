package com.durus.app.ui2.data

import com.durus.app.update.Updater
import androidx.compose.runtime.staticCompositionLocalOf
import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.player.Playback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The [Learner] of the app, made when the new interface opens for the first time. */
object Ui2Graph {
    val choices by lazy { ChoiceStore(AppGraph.settingsStore) }

    val userDb get() = AppGraph.userData.map { it?.db }

    val updates by lazy {
        AppUpdates(
            AppGraph.io, Updater.installRequested, { Updater.canInstall(AppGraph.app) }, { Updater.openInstallPermission(AppGraph.app) },
            { u, progress -> Updater.downloadAndInstall(AppGraph.app, u, progress) }, { Updater.prefetch(AppGraph.app, it) },
        )
    }

    val learner by lazy {
        Learner.real(
            AppGraph.io, AppGraph.userData, AppGraph.published, choices, AppGraph.downloads.downloads, NetworkState.online,
            object : Outside {
                override fun play(list: QueueContext) { AppGraph.playerParts.scope.launch(Dispatchers.Main.immediate) { Playback.play(list) } }
                override fun playAt(list: QueueContext, atMs: Long) { AppGraph.playerParts.scope.launch(Dispatchers.Main.immediate) { Playback.play(list, atMs = atMs) } }
                override fun download(item: QueueItem) = AppGraph.downloads.enqueue(listOf(item), { null })
                override fun erase(id: String) = AppGraph.downloads.delete(id)
                override suspend fun fetchCatalogue() { AppGraph.updateCatalogue() }
            },
            AppGraph.library,
        )
    }
}

/** Null: nothing is read (a test of the navigation alone). The screens then show that they wait. */
val LocalLearner = staticCompositionLocalOf<Learner?> { null }
