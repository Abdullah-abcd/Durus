package com.durus.app.ui2.data

import com.durus.app.data.settings.SettingsStore
import com.durus.app.data.userdb.schema.PlanRow
import com.durus.app.data.userdb.schema.ProgressRow
import com.durus.app.data.userdb.schema.SavedRow
import com.durus.app.data.userdb.UserDb
import com.durus.app.data.userdb.toEntry
import com.durus.core.discover.DrawRecord
import com.durus.core.discover.Gesture
import com.durus.core.discover.GestureKind
import com.durus.core.discover.SubjectVisit
import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.progress.dayOf
import com.durus.core.rank.Library
import com.durus.core.rank.VideoRef
import com.durus.core.rank.Watched
import com.durus.core.util.Clock
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** What the person did, as the lists need it. Rounded: a lesson that plays must not work out the lists again every second. */
data class Habits(
    val watched: List<Watched> = emptyList(),
    /** Part listened, 0 to 1. */
    val part: Map<String, Float> = emptyMap(),
    val journal: List<JournalEntry> = emptyList(),
    /** Kept, planned or liked, not done: not to be drawn. */
    val kept: Map<String, LocalDate?> = emptyMap(),
    val planned: Set<String> = emptySet(),
    /** Follows: "scholar:S001", "book:<channel>:tawhid"… */
    val saved: Map<String, SavedRow> = emptyMap(),
    val downloaded: Set<String> = emptySet(),
    /** « ✕ » of another screen. */
    val hidden: Set<String> = emptySet(),
) {
    fun follows(kind: String, ref: String) = SavedRow.keyOf(kind, ref) in saved
    /** The bookmark: « Garder » puts a lesson in the plan without a day. A liked one is not there. */
    fun isSaved(id: String) = id in planned
    fun isDone(id: String) = watched.any { it.videoId == id && it.done }
}

private data class Doing(val watched: List<Watched>, val part: Map<String, Float>, val journal: List<JournalEntry>)

fun personOf(db: UserDb, zone: ZoneId): Flow<Habits> {
    val user = db.user()
    val doing = combine(user.progress(), user.allVideoRefs(), user.journal()) { rows, refs, journal ->
        val groups = refs.associate { it.videoId to it.dupGroup }
        // The order of `progress` changes at each second played: by name, two readings that say the same are the same.
        val sorted = rows.sortedBy { it.videoId }
        Doing(
            sorted.map { Watched(it.videoId, rounded(it), it.done, it.startedAt, groups[it.videoId]) },
            sorted.filter { it.durationMs > 0 }.associate { it.videoId to (it.positionMs * STEPS / it.durationMs).toInt().coerceIn(0, STEPS) / STEPS.toFloat() },
            journal.mapNotNull { it.toEntry() }.map { if (it.type == JournalType.LISTEN) it.copy(seconds = it.seconds / 60 * 60, at = 0) else it },
        )
    }.distinctUntilChanged()
    val chosen = combine(user.plan(), user.saved(), user.downloads(), user.signals()) { plan, saved, downloads, signals ->
        Habits(
            kept = plan.filter { it.state == "todo" }.associate { it.videoId to it.keptOn(zone) } + saved.filter { it.kind == "video" }.associate { it.ref to dayOf(it.addedAt, zone) },
            planned = plan.filter { it.state == "todo" }.mapTo(HashSet()) { it.videoId },
            saved = saved.associateBy { it.key }, downloaded = downloads.filter { it.state == "done" }.mapTo(HashSet()) { it.videoId },
            hidden = signals.filter { it.kind == "hidden" }.mapTo(HashSet()) { it.videoId },
        )
    }.distinctUntilChanged()
    return combine(doing, chosen) { d, c -> c.copy(watched = d.watched, part = d.part, journal = d.journal) }
}

private const val STEPS = 20

/** The minute that makes a lesson « seen » is exact; then by twentieths of the lesson. */
private fun rounded(p: ProgressRow): Long =
    if (p.positionMs <= Library.STARTED_MS) 0 else if (p.durationMs <= 0) Library.STARTED_MS + 1
    else maxOf(Library.STARTED_MS + 1, p.positionMs * STEPS / p.durationMs * p.durationMs / STEPS)

/** A line made by a weekly rule is not a gesture. */
private fun PlanRow.keptOn(zone: ZoneId): LocalDate? = if (ruleId == null) dayOf(createdAt, zone) else null

// ---- the draws, the visits, the « ✕ »: a few lines in the settings ------------------------------------------------------

/** [day] = days since 1970. */
@Serializable
data class Dismissed(val id: String, val group: String? = null, val day: Long)

data class Marks(
    val seed: Long, val firstOpenSec: Long, val draws: List<DrawRecord> = emptyList(), val visits: List<SubjectVisit> = emptyList(), val dismissed: List<Dismissed> = emptyList(),
) {
    /** « Garder » and « ✕ », for the draw. */
    fun gestures(person: Habits): List<Gesture> =
        person.kept.mapNotNull { (id, day) -> day?.let { Gesture(id, GestureKind.KEEP, it) } } + dismissed.map { Gesture(it.id, GestureKind.DISMISS, LocalDate.ofEpochDay(it.day)) }

    fun library(videos: List<com.durus.core.rank.RankedVideo>, person: Habits) = Library(
        videos, person.watched, person.kept.keys.map { VideoRef(it) }, dismissed.map { VideoRef(it.id, it.group) } + person.hidden.map { VideoRef(it) },
    )
}

/** What Explorer remembers on this phone. Each change is written at once. A damaged text starts again empty: nothing else is lost. */
class MarksStore(private val settings: SettingsStore, private val clock: Clock, private val onError: (com.durus.core.util.Failure) -> Unit = {}) {
    private val one = Mutex()
    private val now = MutableStateFlow<Marks?>(null)
    val marks: Flow<Marks> = now.filterNotNull().onStart { load() }

    suspend fun load(): Marks = one.withLock { loaded() }

    private suspend fun loaded(): Marks = now.value ?: run {
        val seed = settings.text(SEED)?.toLongOrNull() ?: kotlin.random.Random.nextLong().also { settings.putText(SEED, it.toString()) }
        val first = settings.text(FIRST)?.toLongOrNull() ?: (clock.now() / 1000).also { settings.putText(FIRST, it.toString()) }
        Marks(seed, first, read(DRAWS, DrawRecord.serializer()), read(VISITS, SubjectVisit.serializer()), read(DISMISSED, Dismissed.serializer()))
    }.also { now.value = it }

    private suspend fun <T> read(name: String, type: KSerializer<T>): List<T> {
        val text = settings.text(name) ?: return emptyList()
        return when (val list = outcome("explore_marks") { JSON.decodeFromString(ListSerializer(type), text) }) {
            is Outcome.Ok -> list.value
            is Outcome.Fail -> { onError(list.cause); emptyList() }
        }
    }

    private suspend fun <T> change(name: String, type: KSerializer<T>, list: (Marks) -> List<T>, put: (Marks, List<T>) -> Marks, change: (List<T>) -> List<T>) = one.withLock {
        val before = loaded()
        val after = change(list(before))
        if (after == list(before)) return@withLock
        now.value = put(before, after)
        settings.putText(name, JSON.encodeToString(ListSerializer(type), after))
    }

    /** [prune]: forgets the old draws. */
    suspend fun addDraw(record: DrawRecord, prune: (List<DrawRecord>) -> List<DrawRecord>) =
        change(DRAWS, DrawRecord.serializer(), Marks::draws, { m, l -> m.copy(draws = l) }) { all -> prune(all.filterNot { it.day == record.day && it.number == record.number && it.subject == record.subject }) + record }

    suspend fun visit(visit: SubjectVisit) =
        change(VISITS, SubjectVisit.serializer(), Marks::visits, { m, l -> m.copy(visits = l) }) { all -> all.filterNot { it.subject == visit.subject } + visit }

    suspend fun dismiss(video: Dismissed) =
        change(DISMISSED, Dismissed.serializer(), Marks::dismissed, { m, l -> m.copy(dismissed = l) }) { all -> all.filterNot { it.id == video.id } + video }

    suspend fun undismiss(id: String) =
        change(DISMISSED, Dismissed.serializer(), Marks::dismissed, { m, l -> m.copy(dismissed = l) }) { all -> all.filterNot { it.id == id } }

    private companion object {
        const val SEED = "ui2_seed"; const val FIRST = "ui2_first_open"; const val DRAWS = "ui2_draws"; const val VISITS = "ui2_visits"; const val DISMISSED = "ui2_dismissed"
        val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false; explicitNulls = false }
    }
}
