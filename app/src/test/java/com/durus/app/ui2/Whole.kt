package com.durus.app.ui2

import android.content.Context
import com.durus.app.core.BackgroundErrors
import com.durus.app.data.UserData
import com.durus.app.data.UserDataStart
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.db.ContextDao
import com.durus.app.data.db.Database
import com.durus.app.data.db.FavoriteDao
import com.durus.app.data.db.ProgressDao
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.data.settings.SettingsStore
import com.durus.app.player.Playback
import com.durus.core.player.PlayerView
import com.durus.app.ui2.data.ChoiceStore
import com.durus.app.ui2.data.Learner
import com.durus.app.ui2.data.Learning
import com.durus.app.ui2.data.Load
import com.durus.app.ui2.data.MarksStore
import com.durus.app.ui2.data.Outside
import com.durus.app.ui2.data.PersonHands
import com.durus.app.ui2.data.PublishedLessons
import com.durus.app.ui2.data.Study
import com.durus.app.ui2.data.personOf
import com.durus.core.util.Clock
import com.durus.core.util.Failure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Everything the new screens stand on, wired as in the app: the old database, `user.db`, the settings, the published catalogue, the
 * [Learner] and the [Study]. Only the film is false: [playback].
 */
class Whole(context: Context, val titles: com.durus.app.ui2.data.Titles = com.durus.app.ui2.data.Titles(MutableStateFlow("fr"))) : AutoCloseable {
    val errors = CopyOnWriteArrayList<Failure>()
    val scope: CoroutineScope = BackgroundErrors.scope(Dispatchers.IO)
    val clock = Clock { World.at(World.today) }
    private val sql = Database(context).sql
    val old = FavoriteDao(sql)
    val library = LibraryRepository(ProgressDao(sql), ContextDao(sql), old, scope)
    val settings = SettingsStore(androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) { File(context.filesDir, "whole.preferences_pb") }) { "fr" }
    val data: UserData = io { UserDataStart(context, scope, clock, settings, { true }, { null }, { errors += it }).open(library)!! }
    val catalogue: CatalogDb = io { World.publish(context) }
    val playback = MutableStateFlow(Playback.UiState())
    val played = CopyOnWriteArrayList<QueueContext>()
    private val outside = object : Outside {
        override fun play(list: QueueContext) { played += list; playback.value = Playback.UiState(list, list, isPlaying = true) }
        override fun download(item: QueueItem) = Unit
        override suspend fun fetchCatalogue() = Unit
    }
    val choices = ChoiceStore(settings)
    val learner = Learner(
        scope, MutableStateFlow(data.db), MutableStateFlow(catalogue), { emptyList() }, choices, MutableStateFlow(emptyList()), MutableStateFlow(true), outside, clock, { World.zone }, { throw it }, library::changePlan, titles,
    )
    val marks = MarksStore(settings, clock) { errors += it }
    val study = Study(
        scope, MutableStateFlow(PublishedLessons(catalogue, 1, { clock.now() / 1000 })), personOf(data.db, World.zone), marks, titles,
        hands = PersonHands({ learner }, { data.db.user() }, { library }, { null }), clock = clock, zone = { World.zone }, language = { "fr" }, onError = { errors += it },
    )
    val film = playback.map { it to PlayerView() }

    fun <T> io(block: suspend CoroutineScope.() -> T): T = runBlocking(Dispatchers.IO, block)
    /** What Aujourd'hui, Mon fil and the player see. */
    fun day(ok: (Learning) -> Boolean): Learning = io { withTimeout(15_000) { learner.now.first { it != null && it.shelf.here && ok(it) }!! } }
    /** What Explorer and its pages see. */
    fun explore(ok: (com.durus.app.ui2.data.Crossed) -> Boolean) = io { withTimeout(15_000) { (study.world.first { it is Load.Ready && ok(it.world) } as Load.Ready).world } }
    /** Heard to its end. */
    fun end() { playback.value = playback.value.copy(isPlaying = false, ended = true); learner.finished() }
    /** The progress as the player writes it. */
    fun watch(id: String, seconds: Int, done: Boolean = false) {
        val item = QueueItem(id, id, "", World.videos.first { it.id == id }.durationS!!.toLong(), "c1")
        library.save(com.durus.core.player.Sample(id, seconds * 1000L, item.durationSec * 1000, if (done) com.durus.core.player.SaveCause.Done else com.durus.core.player.SaveCause.Tick, 10_000, clock.now()), QueueContext.single(item))
        io { library.flush() }
    }
    override fun close() { scope.cancel(); data.db.close(); catalogue.close(); sql.close() }
}
