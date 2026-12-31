@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.content.Context
import android.net.ConnectivityManager
import android.net.Uri
import androidx.media3.datasource.DefaultDataSource
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.durus.app.core.AppGraph
import com.durus.app.core.orReport
import com.durus.app.data.settings.SettingsStore
import com.durus.core.cards.Card
import com.durus.core.util.outcome
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** « Garder le son des cartes »: in Wi-Fi unless the person says otherwise. */
enum class SoundsBy(val code: String) {
    WIFI("wifi"), ANY("any"),
    /** Only what the phone already holds. */
    NEVER("never");
    companion object { fun of(code: String?) = entries.firstOrNull { it.code == code } ?: WIFI }
}

class SoundChoice(private val store: SettingsStore) {
    val by: Flow<SoundsBy> = store.texts(KEY).map(SoundsBy::of).distinctUntilChanged()
    suspend fun set(by: SoundsBy) = store.putText(KEY, by.code)
    companion object { const val KEY = "ui2_card_sounds" }
}

/** Follows the cards: a new one has its sound made, a deleted one takes its sound away. */
class SoundFollower(
    private val sounds: KeptSounds, private val cards: Flow<List<Card>>, private val by: Flow<SoundsBy>,
    /** The choice, now and at each change, at once: what was asked for with another one stops, running or waiting. */
    private val only: suspend (SoundsBy) -> Unit,
    /** Asks Android for a moment with this network. [new]: for a sound that was never asked for. */
    private val ask: suspend (by: SoundsBy, new: Boolean) -> Unit,
    private val settleMs: Long = 1_500, private val cleanMs: Long = 30_000,
) {
    fun start(scope: CoroutineScope) = scope.launch {
        launch { by.distinctUntilChanged().collect { outcome("card_sounds") { only(it) }.orReport() } }
        combine(cards.distinctUntilChanged { a, b -> places(a) == places(b) }, by.distinctUntilChanged(), ::Pair).collectLatest { (all, by) ->
            delay(settleMs)
            outcome("card_sounds") {
                sounds.keep(all, ask = false)
                if (sounds.state.value.waiting > 0 && by != SoundsBy.NEVER) ask(by, sounds.hasNew(all))
                // « Annuler » must find the sound again.
                delay(cleanMs)
                sounds.clean(all)
            }.orReport()
        }
    }

    private fun places(all: List<Card>) = all.map { listOf(it.guid, it.state, it.face, it.videoId, it.startMs, it.endMs) }
}

/** One moment of work on the internet. It stops at once, even in the middle of a request, when the choice no longer [fits] the network. */
internal suspend fun KeptSounds.keepAs(by: Flow<SoundsBy>, fits: (SoundsBy) -> Boolean, cards: suspend () -> List<Card>): KeptSounds.End {
    if (by.first() == SoundsBy.NEVER) return KeptSounds.End.DONE
    return coroutineScope {
        val work = async { keep(cards(), ask = true) { fits(by.first()) } }
        val watch = launch { by.first { !fits(it) }; work.cancel() }
        try {
            work.await()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (by.first() == SoundsBy.NEVER) KeptSounds.End.DONE else KeptSounds.End.LATER
        } finally {
            watch.cancel()
        }
    }
}

/** The sounds of the cards of this phone. */
object AppSounds {
    val choice by lazy { SoundChoice(AppGraph.settingsStore) }
    /** Nothing until the real cards are read: no card must not be taken for « all deleted ». */
    private val cards: Flow<List<Card>> = flow { emitAll(CardKit.app.desk.filterNotNull().first().deck.map { it.cards }) }

    val kept: KeptSounds by lazy {
        KeptSounds(
            File(AppGraph.app.noBackupFilesDir, "card_sounds"),
            inPhone = { id ->
                val saved = AppGraph.downloads.local(id)?.audioUri?.let { SourceBytes(DefaultDataSource.Factory(AppGraph.app), Uri.parse(it)) }
                listOfNotNull(saved) + cachedSounds(parts().cache.value, id)
            },
            online = object : LessonSounds {
                override suspend fun find(videoId: String) = youtube().find(videoId)
                override fun why(error: Throwable) = made?.why(error) ?: LessonSounds.Answer.NotNow
            },
        )
    }

    /** Made on the main thread, as its class asks. */
    private suspend fun parts() = withContext(Dispatchers.Main.immediate) { AppGraph.playerParts }
    @Volatile private var made: YoutubeSounds? = null
    private suspend fun youtube(): YoutubeSounds = made ?: parts().let { YoutubeSounds(it.engine, AppGraph.gate, it.permissions::authorize, it.engine::forget, ::listed) }.also { made = it }

    /** The published catalogue is open, and one of the two lists is there to say what is allowed. */
    private suspend fun listed(): Boolean = AppGraph.published.value.let { p -> p != null && (p.source != null || AppGraph.catalog.channels.first().isNotEmpty()) }

    private val follower by lazy {
        SoundFollower(kept, cards, choice.by, { SoundWorker.only(AppGraph.app, it) }, { by, new -> SoundWorker.start(AppGraph.app, by, new) }).start(AppGraph.io)
    }
    /** Once, when the cards are first needed. */
    fun follow() { follower }

    private fun fits(by: SoundsBy) = when (by) {
        SoundsBy.ANY -> true
        SoundsBy.WIFI -> !AppGraph.app.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered
        SoundsBy.NEVER -> false
    }

    internal suspend fun work(): KeptSounds.End {
        // Android may have opened the app for this work alone: nothing is allowed before the catalogue is read.
        withTimeoutOrNull(CATALOGUE_MS) { AppGraph.published.filterNotNull().first() } ?: return KeptSounds.End.LATER
        return kept.keepAs(choice.by, ::fits) { cards.first() }
    }
    private const val CATALOGUE_MS = 30_000L
}

/** Android gives it a moment when the network that was chosen is there. */
class SoundWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = if (outcome("card_sounds") { AppSounds.work() }.orReport() == KeptSounds.End.DONE) Result.success() else Result.retry()

    companion object {
        /** One name for each network: a work never lives on under another choice. */
        fun name(by: SoundsBy) = "card_sounds_${by.code}"

        /** « Jamais », or another network: what was asked for otherwise stops, now. */
        fun only(context: Context, by: SoundsBy) {
            val work = WorkManager.getInstance(context)
            SoundsBy.entries.filter { it != by || it == SoundsBy.NEVER }.forEach { work.cancelUniqueWork(name(it)) }
        }

        suspend fun start(context: Context, by: SoundsBy, new: Boolean) {
            val work = WorkManager.getInstance(context)
            val request = OneTimeWorkRequestBuilder<SoundWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(if (by == SoundsBy.ANY) NetworkType.CONNECTED else NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build())
                // Waits longer and longer; during a pause it wakes up, asks for nothing, and sleeps again.
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            work.enqueueUniqueWork(name(by), policy(work.getWorkInfosForUniqueWorkFlow(name(by)).first().map { it.state }, new), request)
        }

        /**
         * A work that runs has already read the cards: another one comes after it, never lost if it is just ending. One that waits will
         * read them; a new sound does not stay behind the long wait of an old failure.
         */
        internal fun policy(now: List<WorkInfo.State>, new: Boolean): ExistingWorkPolicy {
            val waits = WorkInfo.State.ENQUEUED in now || WorkInfo.State.BLOCKED in now
            return when {
                WorkInfo.State.RUNNING in now -> if (waits) ExistingWorkPolicy.KEEP else ExistingWorkPolicy.APPEND_OR_REPLACE
                waits && new -> ExistingWorkPolicy.REPLACE
                else -> ExistingWorkPolicy.KEEP
            }
        }
    }
}
