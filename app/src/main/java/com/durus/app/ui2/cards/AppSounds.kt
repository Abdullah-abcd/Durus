@file:androidx.annotation.OptIn(markerClass = [androidx.media3.common.util.UnstableApi::class])

package com.durus.app.ui2.cards

import android.content.Context
import android.net.Uri
import androidx.media3.datasource.DefaultDataSource
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.durus.app.core.AppGraph
import com.durus.app.core.orReport
import com.durus.app.data.settings.SettingsStore
import com.durus.core.cards.Card
import com.durus.core.util.outcome
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
    /** Asks Android for a moment with this network. [again]: the network that is wanted has just changed. */
    private val ask: (by: SoundsBy, again: Boolean) -> Unit,
    private val settleMs: Long = 1_500, private val cleanMs: Long = 30_000,
) {
    private var last: SoundsBy? = null

    fun start(scope: CoroutineScope) = scope.launch {
        combine(cards.distinctUntilChanged { a, b -> places(a) == places(b) }, by.distinctUntilChanged(), ::Pair).collectLatest { (all, by) ->
            delay(settleMs)
            outcome("card_sounds") {
                sounds.keep(all, ask = false)
                if (sounds.state.value.waiting > 0 && by != SoundsBy.NEVER) ask(by, last != null && last != by)
                last = by
                // « Annuler » must find the sound again.
                delay(cleanMs)
                sounds.clean(all)
            }.orReport()
        }
    }

    private fun places(all: List<Card>) = all.map { listOf(it.guid, it.state, it.face, it.videoId, it.startMs, it.endMs) }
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
    private suspend fun youtube(): YoutubeSounds = made ?: parts().let { YoutubeSounds(it.engine, AppGraph.gate, it.permissions::authorize, it.engine::forget) }.also { made = it }

    private val follower by lazy { SoundFollower(kept, cards, choice.by, { by, again -> SoundWorker.start(AppGraph.app, by, again) }).start(AppGraph.io) }
    /** Once, when the cards are first needed. */
    fun follow() { follower }

    internal suspend fun work(): KeptSounds.End {
        if (choice.by.first() == SoundsBy.NEVER) return KeptSounds.End.DONE
        return kept.keep(cards.first(), ask = true)
    }
}

/** Android gives it a moment when the network that was chosen is there. */
class SoundWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = if (outcome("card_sounds") { AppSounds.work() }.orReport() == KeptSounds.End.DONE) Result.success() else Result.retry()

    companion object {
        const val NAME = "card_sounds"

        fun start(context: Context, by: SoundsBy, again: Boolean) {
            val request = OneTimeWorkRequestBuilder<SoundWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(if (by == SoundsBy.ANY) NetworkType.CONNECTED else NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build())
                // Waits longer and longer; during a pause it wakes up, asks for nothing, and sleeps again.
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, if (again) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, request)
        }
    }
}
