package com.durus.app.ui2.cards

import com.durus.core.rec.OpenedFrom
import com.durus.app.ui2.data.Ui2Graph
import android.net.Uri
import androidx.compose.runtime.staticCompositionLocalOf
import com.durus.app.core.AppGraph
import com.durus.app.core.NetworkState
import com.durus.app.core.orReport
import com.durus.app.data.catalogdb.RoomLexicon
import com.durus.app.data.model.QueueContext
import com.durus.app.data.model.QueueItem
import com.durus.app.data.translate.TitleTranslator
import com.durus.app.data.userdb.schema.SubTrackRow
import com.durus.app.net.Http
import com.durus.app.net.YoutubeCalls
import com.durus.app.player.Captions
import com.durus.app.player.Playback
import com.durus.app.player2.LocalFile
import com.durus.core.cards.Card
import com.durus.core.util.Clock
import com.durus.core.util.outcome
import com.durus.core.words.Cue
import com.durus.core.words.Lexicon
import com.durus.core.words.WordFinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** What the screens Mots and Cartes and the sheet « Garder » need. The tests give their own through [LocalCardKit]. */
class CardKit(
    /** Null until `user.db` is open. */
    val desk: Flow<CardDesk?>,
    val options: CardOptions,
    val text: LessonText,
    val words: suspend () -> WordFinder,
    val online: StateFlow<Boolean>,
    val newSound: (CoroutineScope) -> CardSound,
    /** What must be written even if the screen is left at once. */
    val writes: CoroutineScope,
    /** Name in Arabic of the scholar of a lesson, for a card without a picture. */
    val scholarAr: suspend (videoId: String) -> String? = { null },
    /** « Voir dans la leçon »: the lesson plays from this sentence. The screen opens the player. */
    val openLesson: (Card) -> Unit = {},
    val clock: Clock = Clock.System,
    /** The sounds of « Sans regarder », for one time. */
    val newEyesFree: () -> EyesFreeSounds = { error("no sound here") },
    /** Goes only forward. */
    val ticks: Clock = Clock { android.os.SystemClock.elapsedRealtime() },
) {
    companion object {
        val app: CardKit by lazy {
            val empty = Lexicon { emptyList() }
            fun catalogue() = AppGraph.published.value?.db
            CardKit(
                desk = AppGraph.userData.map { data ->
                    // The person's cards are open: from now on each one has its sound.
                    data?.also { AppSounds.follow() }?.let { CardDesk(it.db.user(), rankOf = { lemma -> outcome("card_rank") { catalogue()?.catalog()?.lemma(lemma)?.rank }.orReport() }) }
                },
                options = CardOptions({ AppGraph.settingsStore.text(it) }, { name, value -> AppGraph.settingsStore.putText(name, value) }),
                text = SubtitledLesson(YoutubeText, read = { id, cues -> if (cues == null) Ui2Graph.shares.without(id) else Ui2Graph.shares.learn(id, cues.map { it.text }) }),
                words = { WordFinder(catalogue()?.let(::RoomLexicon) ?: empty) },
                online = NetworkState.online,
                newSound = { scope ->
                    val parts = AppGraph.playerParts
                    CardSound(
                        scope, listOf(AppSounds.kept, SavedLesson(::savedFile), LessonOnline),
                        LessonVoice(
                            AppGraph.app, parts.engine, AppGraph.gate, parts.clipSources, parts.permissions::authorize, parts.engine::forget,
                            beforeSound = { if (Playback.state.value.isPlaying) Playback.player?.pause() },
                        ),
                        PhoneVoice(AppGraph.app),
                    )
                },
                writes = AppGraph.io,
                scholarAr = { id ->
                    outcome("card_scholar") {
                        catalogue()?.catalog()?.let { c -> c.video(id)?.let { c.channel(it.channelId)?.scholarId }?.let { c.scholar(it)?.nameAr } }
                    }.orReport()
                },
                openLesson = ::openInPlayer,
                newEyesFree = {
                    val parts = AppGraph.playerParts
                    val silence = { if (Playback.state.value.isPlaying) Playback.player?.pause() ?: Unit }
                    PhoneSounds(
                        AppGraph.app, listOf(AppSounds.kept, SavedLesson(::savedFile), LessonOnline),
                        LessonVoice(AppGraph.app, parts.engine, AppGraph.gate, parts.clipSources, parts.permissions::authorize, parts.engine::forget, beforeSound = silence, alone = false, kept = 3),
                        beforeSound = silence,
                    )
                },
            )
        }

        private suspend fun savedFile(videoId: String): LocalFile? = withContext(Dispatchers.IO) {
            AppGraph.downloads.local(videoId)?.let { LocalFile(it.audioUri!!, it.durationSec * 1000) }
        }

        /** A lesson starts where it was left (rule of the player); it then goes to the sentence, once it plays. */
        private fun openInPlayer(card: Card) {
            AppGraph.playerParts.scope.launch {
                val video = withContext(Dispatchers.IO) { outcome("card_lesson") { AppGraph.published.value?.db?.catalog()?.video(card.videoId) }.orReport() }
                Ui2Graph.learner.open(QueueContext.single(QueueItem(card.videoId, video?.title.orEmpty(), "", (video?.durationS ?: 0).toLong(), video?.channelId.orEmpty())), OpenedFrom.ELSEWHERE)
                val plays = withTimeoutOrNull(30_000) { Playback.state.first { it.isPlaying && it.playing?.current?.videoId == card.videoId } }
                if (plays != null) AppGraph.player.seekTo(card.startMs)
            }
        }
    }
}

val LocalCardKit = staticCompositionLocalOf { CardKit.app }

/** The subtitles as the player finds them. */
private object YoutubeText : SubtitledLesson.Source {
    override fun saved(videoId: String): List<Cue>? = AppGraph.downloads.local(videoId)?.subsUri?.let { uri ->
        cues(AppGraph.app.contentResolver.openInputStream(Uri.parse(uri))!!.bufferedReader().use { it.readText() })
    }

    override fun tracks(videoId: String): List<SubtitledLesson.Source.Track> {
        val all = AppGraph.subtitles.tracks(videoId)
        val original = AppGraph.subtitles.original(all)
        return all.map { t -> SubtitledLesson.Source.Track(t.lang, t.auto, t === original) { cues(YoutubeCalls.aux { Http.get(t.vtt()) }) } }
    }

    override fun translate(text: String, lang: String): String? = TitleTranslator.translateLines(listOf(text), lang)?.singleOrNull()

    override suspend fun seen(videoId: String, tracks: List<SubtitledLesson.Source.Track>) {
        val user = AppGraph.userData.value?.db?.user() ?: return
        outcome("sub_track") { tracks.forEach { user.putSubTrack(SubTrackRow(videoId, it.lang, it.auto, System.currentTimeMillis())) } }.orReport()
    }

    override fun online() = NetworkState.online.value

    private fun cues(vtt: String) = Captions.parseVtt(vtt).map { Cue(it.start, it.end, it.text.replace('\n', ' ')) }
}
