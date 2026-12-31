package com.durus.core.day

import com.durus.core.plan.PlanItem
import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.progress.dayOf
import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Scorer
import com.durus.core.rank.SeriesTrack
import com.durus.core.rank.Taste
import com.durus.core.rec.Interest
import com.durus.core.util.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Composes « Le fil d'aujourd'hui » (EXPERIENCE-3 §3.2): one short lesson, one long one or a piece of it, then the words.
 * Built with the state of the moment; the same state gives the same thread. Reads the whole library: not on the main thread.
 */
class DayPlanner(
    private val library: Library,
    private val taste: Taste,
    private val plan: List<PlanItem>,
    /** Followed books, the most recently used first. */
    private val followed: List<SeriesTrack>,
    private val journal: List<JournalEntry>,
    private val cards: DayCards,
    private val ask: DayAsk,
    /** The threads of the last days: what was shown does not come back at once. */
    history: List<DayThread>,
    clock: Clock,
    zone: ZoneId,
    /** False without Internet for what is not in the phone. */
    private val playable: (RankedVideo) -> Boolean = { true },
    /** True or false when the phone knows whether the lesson has an Arabic text; null when it does not know. */
    private val hasText: (String) -> Boolean? = { null },
    private val online: Boolean = true,
) {
    private val now = clock.now()
    private val today: LocalDate = dayOf(now, zone)
    private val dayNumber = today.toEpochDay()
    private val scorer = Scorer(library, taste, clock, zone)
    private val old = history.lastOrNull { it.day == dayNumber }
    private val places = library.watched.associateBy { it.videoId }

    private val shownLately: Set<String> = history.filter { it.day < dayNumber && it.day >= dayNumber - REST_DAYS }
        .flatMap { t -> t.lessons.flatMap { listOfNotNull(it.videoId, it.group, it.videoId?.let(library::find)?.key) } }.toHashSet()

    /** The subject liked most has place 0. A chosen one comes before those that were only listened to. */
    private val likes: Map<String, Int> = Interest.bySubject(journal, today) { library.find(it)?.subjects.orEmpty() }.let { heard ->
        (ask.subjects + taste.likedSubjects + heard.filterValues { it >= 1 }.keys)
            .sortedWith(compareBy<String>({ it !in ask.subjects }, { -(heard[it] ?: 0.0) }, { it })).withIndex().associate { it.value to it.index }
    }
    private fun liked(v: RankedVideo) = v.subjects.minOfOrNull { likes[it] ?: Int.MAX_VALUE } ?: Int.MAX_VALUE

    private val heardYesterday: Set<String> = journal.filter { it.day == today.minusDays(1) && (it.type == JournalType.LISTEN || it.type == JournalType.LESSON_DONE) }
        .mapNotNullTo(HashSet()) { library.find(it.ref)?.scholar }

    private val plannedDay = plan.filter { it.todo && it.day != null }.associate { it.videoId to it.day!! }
    private fun later(v: RankedVideo) = plannedDay[v.id]?.let { it > today } == true
    private val forToday = plan.filter { it.todo && it.day != null && it.day <= today }.sortedWith(compareBy<PlanItem> { it.day }.thenBy { it.ord }.thenBy { it.id })
        .mapNotNull { library.find(it.videoId) }

    private val firstDay = journal.none { it.day < today }
    private val comesBack = journal.filter { it.day < today }.maxOfOrNull { it.day }?.let { it <= today.minusDays(AWAY_DAYS) } == true
    private val small = ask.small || (comesBack && !ask.full)

    /** The thread to show. Frozen for the day: made again only for another [ask], or when a step can no longer be played. Made offline, it is completed once. */
    fun today(): DayThread {
        if (old == null || old.steps.isEmpty()) return compose()
        val seen = old.copy(steps = old.steps.map(::seenNow), aside = old.aside.map(::seenNow))
        val lost = seen.lessons.any { s -> !s.done && s.videoId?.let(library::find).let { it == null || library.isDismissed(it) } }
        if (old.ask != ask || lost) return compose(seen)
        return if (old.offline && online) complete(seen) else seen
    }

    /** Internet is back: what was missing is added, nothing that was shown moves or leaves. A finished day stays finished. */
    private fun complete(t: DayThread): DayThread {
        if (t.minutes <= DayThread.SMALL_MINUTES || t.firstDay || t.finished) return t.copy(offline = false)
        val limit = (t.minutes * 60 * OVER).toInt()
        val lessons = t.lessons.toMutableList()
        val words = t.steps.filter { it.kind == StepKind.WORDS }
        val taken = lessons.mapNotNullTo(HashSet()) { it.videoId?.let(library::find)?.key ?: it.videoId }
        var used = t.total * 60
        fun place() = lessons.size + words.size < MOST_STEPS
        fun add(s: DayStep, v: RankedVideo) { lessons += s; taken += v.key; used += s.minutes * 60 }
        fun addPiece(v: RankedVideo) { val from = position(v); add(piece(v, from, rest(v, from), t.minutes * 60 - used, limit - used), v) }
        if (place() && lessons.none { it.kind == StepKind.LONG } && used + PIECE_SEC <= limit) long(taken)?.let(::addPiece)
        if (place() && lessons.none { it.kind == StepKind.SHORT }) {
            val most = minOf(SHORT_SEC, t.minutes * 60 / 3, limit - used)
            short(most, lessons.firstNotNullOfOrNull { it.videoId?.let(library::find) }, taken)?.let { add(whole(StepKind.SHORT, it), it) }
        }
        if (place() && t.minutes * 60 - used >= PIECE_SEC) more(taken)?.let(::addPiece)
        return t.copy(steps = lessons + words, offline = false)
    }

    private fun seenNow(s: DayStep) = if (s.nowDone(library, cards)) s.copy(done = true) else s

    // ---- composing ----

    private fun compose(before: DayThread? = null): DayThread {
        val minutes = if (small) DayThread.SMALL_MINUTES else ask.minutes.coerceAtLeast(DayThread.SMALL_MINUTES)
        val limit = (minutes * 60 * OVER).toInt()
        val kept = before?.lessons.orEmpty().filter { it.done }.toMutableList()
        val sameTaste = before != null && before.ask.subjects == ask.subjects
        val taken = kept.mapNotNullTo(HashSet()) { it.videoId?.let(library::find)?.key ?: it.videoId }
        val wordsBefore = before?.steps?.firstOrNull { it.kind == StepKind.WORDS && it.done }
        // Never more than MOST_STEPS, whatever was asked for during the day: what is done stays, the words have their place.
        val wordsPlace = if (wordsBefore != null || cards.waiting + cards.reviewed > 0) 1 else 0
        fun places() = MOST_STEPS - wordsPlace - kept.size
        val aside = before?.aside.orEmpty()
        if (minutes > DayThread.SMALL_MINUTES) aside.filter { it.done }.forEach { s ->
            val key = s.videoId?.let { library.find(it)?.key ?: it }
            if (places() > 0 && key != null && taken.add(key)) kept += s
        }

        // A short lesson finished today, before the thread was opened, is the short one of the day. Longer than the usual
        // short step, it does not push the long one out: that time is already behind.
        var spared = 0
        if (places() > 0 && kept.none { it.kind == StepKind.SHORT }) finishedToday(taken)?.let { v ->
            kept += DayStep(StepKind.SHORT, v.id, v.group, minutesOf(v.length ?: 60), done = true)
            taken += v.key
            spared = (kept.last().minutes * 60 - minutes * 60 / 3).coerceAtLeast(0)
        }
        var used = kept.sumOf { it.minutes * 60 } - spared

        val wantsLong = minutes > DayThread.SMALL_MINUTES && !firstDay
        val longAside = aside.firstOrNull { it.kind == StepKind.LONG && !it.done }
        val longBefore = before?.steps?.firstOrNull { it.kind == StepKind.LONG && !it.done } ?: longAside
        val long = if (!wantsLong || places() < 1 || kept.any { it.kind == StepKind.LONG } || used + PIECE_SEC > limit) null
            else longBefore?.takeIf { sameTaste || begunToday(it) }?.let { usable(it.videoId, taken) } ?: long(taken)
        long?.let { taken += it.key }
        // A begun piece keeps the place where it began, so that what was watched counts.
        val longFrom = if (long == null) 0 else longBefore?.takeIf { it.videoId == long.id }?.fromMs ?: position(long)
        val longRest = long?.let { rest(it, longFrom) }
        val longLeast = if (long == null) 0 else minOf(PIECE_SEC, longRest ?: PIECE_SEC)

        val steps = ArrayList<DayStep>()
        if (places() > (if (long == null) 0 else 1) && kept.none { it.kind == StepKind.SHORT }) {
            val most = minOf(if (minutes <= DayThread.SMALL_MINUTES || firstDay) SMALL_SHORT_SEC else minOf(SHORT_SEC, minutes * 60 / 3), limit - used - longLeast - wordsLeast())
            val shorts = before?.steps.orEmpty().filter { it.kind == StepKind.SHORT && !it.done && sameTaste }
            // The one that was begun, even before « Petit jour ».
            val again = (shorts + aside.filter { it.kind == StepKind.SHORT && !it.done && begunToday(it) }).sortedBy { !begunToday(it) }
                .firstNotNullOfOrNull { s -> usable(s.videoId, taken)?.takeIf { (it.length ?: Int.MAX_VALUE) <= most } }
            (again ?: short(most, long, taken))?.let { v ->
                steps += whole(StepKind.SHORT, v)
                taken += v.key
            } ?: if (long == null && kept.isEmpty() && most >= 60) opening(most, taken)?.let { v -> // nothing that short is left
                val from = position(v)
                steps += DayStep(StepKind.SHORT, v.id, v.group, minutesOf(most), from, from + most * 1000L)
                taken += v.key
            } else Unit
        }
        if (long == null && kept.isEmpty() && steps.isEmpty()) lastResort(taken)?.let { v ->
            val from = before?.steps?.firstOrNull { it.videoId == v.id && !it.done }?.fromMs ?: position(v)
            val most = minutes * 60 - wordsLeast()
            val rest = rest(v, from)
            steps += when {
                minOf(rest ?: most, most) >= PIECE_SEC -> piece(v, from, rest, most, most)
                rest != null && rest <= most -> DayStep(StepKind.SHORT, v.id, v.group, minutesOf(rest), from)
                else -> DayStep(StepKind.SHORT, v.id, v.group, minutesOf(most), from, from + most * 1000L)
            }
            taken += v.key
        }
        used += steps.sumOf { it.minutes * 60 }

        val words = wordsBefore ?: if (kept.size + steps.size + (if (long == null) 0 else 1) >= MOST_STEPS) null else words(minutes, limit - used - longLeast)
        used += (words?.minutes ?: 0) * 60

        if (long != null) {
            // Back from « Petit jour »: what was promised, no more.
            val same = longAside?.takeIf { it === longBefore && it.videoId == long.id && before?.ask?.minutes == ask.minutes && it.minutes * 60 <= limit - used }
            (same ?: piece(long, longFrom, longRest, minutes * 60 - used, limit - used)).let { steps += it; used += it.minutes * 60 }
        }
        kept += steps.filter { it.kind == StepKind.LONG }
        val out = (kept.filter { it.kind == StepKind.SHORT } + steps.filter { it.kind == StepKind.SHORT } + kept.filter { it.kind == StepKind.LONG }).toMutableList()

        // Time is left (short lessons only, more time asked), or all is done and another subject was asked for.
        val askedMore = before != null && before.ask != ask && !small && (out + listOfNotNull(words)).all { it.nowDone(library, cards) }
        val room = minutes * 60 - used
        if (minutes > DayThread.SMALL_MINUTES && (!firstDay || askedMore) && (askedMore || room >= PIECE_SEC) && out.size + (if (words == null) 0 else 1) < MOST_STEPS) {
            more(taken)?.let { v ->
                val from = position(v)
                val free = maxOf(room, PIECE_SEC)
                out += piece(v, from, rest(v, from), free, maxOf(limit - used, PIECE_SEC))
                taken += v.key
            }
        }
        words?.let { out += it }
        val bonus = if (minutes == DayThread.SMALL_MINUTES && !small && !firstDay && dayNumber % BONUS_EVERY == 0L) long(taken)?.id else null
        // What has no place now stays behind: what was begun, and all that « Petit jour » takes away.
        val left = (before?.lessons.orEmpty().filter { !it.done } + aside).distinctBy { it.videoId }
            .filter { s -> out.none { it.videoId == s.videoId } && (s.done || begunToday(s) || (sameTaste && minutes <= DayThread.SMALL_MINUTES)) }
        return DayThread(dayNumber, ask, small, comesBack, firstDay, out.map(::seenNow), bonus, offline = !online, aside = left)
    }

    private fun position(v: RankedVideo): Long = places[v.id]?.takeIf { !it.done && it.positionMs > Library.STARTED_MS }?.positionMs ?: 0
    /** What is left of it, in seconds; null: its length is not known. */
    private fun rest(v: RankedVideo, fromMs: Long): Int? = v.length?.let { (it - (fromMs / 1000).toInt()).coerceAtLeast(60) }
    private fun begunToday(s: DayStep) = (places[s.videoId]?.positionMs ?: 0) > s.fromMs + Library.STARTED_MS
    private fun usable(id: String?, taken: Set<String>) = id?.let(library::find)?.takeIf { it.key !in taken && !library.isDone(it) && !library.isDismissed(it) }
    private fun minutesOf(sec: Int) = (sec / 60.0).roundToInt().coerceAtLeast(1)
    private fun whole(kind: StepKind, v: RankedVideo) = DayStep(kind, v.id, v.group, minutesOf(v.length ?: 60))

    /** The whole lesson when what is left of it fits; else as much as fits, by 5 minutes, 10 at least. */
    private fun piece(v: RankedVideo, fromMs: Long, rest: Int?, free: Int, most: Int): DayStep {
        if (rest != null && rest <= maxOf(PIECE_SEC, minOf(most, free + SPARE_SEC))) return DayStep(StepKind.LONG, v.id, v.group, minutesOf(rest), fromMs)
        var min = maxOf(10, (free / 300.0).roundToInt() * 5)
        while (min > 10 && min * 60 > most) min -= 5
        return DayStep(StepKind.LONG, v.id, v.group, min, fromMs, fromMs + min * 60_000L)
    }

    private fun wordsLeast() = if (cards.waiting + cards.reviewed > 0) 60 else 0

    private fun words(minutes: Int, room: Int): DayStep? {
        val all = cards.waiting + cards.reviewed
        val most = when {
            minutes <= DayThread.SMALL_MINUTES || firstDay -> FEW_CARDS
            comesBack -> BACK_CARDS
            else -> minutes * 60 / 3 / DayCards.SECONDS
        }
        // Whole minutes: the number promised must stay under the limit too.
        val n = minOf(all, most, (room / 60) * 60 / DayCards.SECONDS)
        return if (n <= 0) null else DayStep(StepKind.WORDS, minutes = DayCards.minutes(n), cards = n).let { it.copy(done = it.nowDone(library, cards)) }
    }

    private fun finishedToday(taken: Set<String>): RankedVideo? = journal.asSequence()
        .filter { it.day == today && it.type == JournalType.LESSON_DONE }.mapNotNull { library.find(it.ref) }
        .firstOrNull { v -> v.key !in taken && v.length.let { it != null && it <= SHORT_SEC } }

    // ---- choosing ----

    private val free: List<RankedVideo> by lazy {
        (library.fresh.filterNot(::middleOfBook) + forToday.filter { !library.isDone(it) && !library.isDismissed(it) }).filter(playable).distinctBy { it.key }
    }
    /** Lesson 7 of a book that is not followed starts nowhere. */
    private fun middleOfBook(v: RankedVideo) = v.book != null && (v.lesson ?: 1) > 1
    private fun textOk(v: RankedVideo) = hasText(v.id) != false
    private fun open(v: RankedVideo, taken: Set<String>) = v.key !in taken && !library.isDone(v) && !library.isDismissed(v) && !later(v)

    /** Rules are given up one after the other, only when nothing is left: the day is never empty while a lesson is. */
    private fun <T> relaxed(vararg pools: () -> T?): T? = pools.firstNotNullOfOrNull { it() }

    private fun long(taken: Set<String>): RankedVideo? {
        library.watched.filter { !it.done && it.positionMs > Library.STARTED_MS && now - it.updatedAt < REST_DAYS * 86_400_000L }.maxByOrNull { it.updatedAt }
            ?.let { library.find(it.videoId) }
            ?.takeIf { v -> open(v, taken) && playable(v) && textOk(v) && v.length.let { it != null && it - position(v) / 1000 > PIECE_SEC } }?.let { return it }
        followed.firstNotNullOfOrNull { t -> t.firstTodo(library)?.takeIf { open(it, taken) && playable(it) && textOk(it) } }?.let { return it }
        forToday.firstOrNull { open(it, taken) && playable(it) && textOk(it) && (it.length ?: 0) >= PIECE_SEC }?.let { return it }
        val big = dayNumber % 2 == 0L
        val pool = free.filter { it.key !in taken && (it.length ?: 0) >= PIECE_SEC }
        fun best(accept: (RankedVideo) -> Boolean) = first(pool.filter(accept), longOrder)
        return relaxed(
            { best { textOk(it) && it.key !in shownLately && (it.length!! > BIG_SEC) == big } },
            { best { textOk(it) && it.key !in shownLately } },
            { best { it.key !in shownLately } }, { best { true } },
        )
    }

    private val longOrder = compareBy<RankedVideo> { liked(it) }.thenBy { it.scholar in heardYesterday }.thenBy { taste.ease(it.id) }

    private fun short(most: Int, long: RankedVideo?, taken: Set<String>): RankedVideo? {
        val planned = forToday.mapTo(HashSet()) { it.key }
        val order = compareBy<RankedVideo> { it.key !in planned }.thenBy { long != null && it.sharesSubject(long) }.then(longOrder)
            .thenBy { it.visual.rank }.thenBy { most > SMALL_SHORT_SEC && it.length!! < TINY_SEC }.thenBy { hasText(it.id) != true }
        val pool = free.filter { v -> v.key !in taken && v.length.let { it != null && it in LEAST_SEC..most } }
        fun best(accept: (RankedVideo) -> Boolean) = first(pool.filter(accept), order)
        return relaxed({ best { textOk(it) && it.key !in shownLately } }, { best { textOk(it) } }, { best { true } })
    }

    /** No short lesson is left: the beginning of another one. */
    private fun opening(most: Int, taken: Set<String>): RankedVideo? =
        first(free.filter { it.key !in taken && (it.length ?: 0) > most }, compareBy<RankedVideo> { !textOk(it) }.thenBy { it.key in shownLately }.then(longOrder))

    /** The rules above leave nothing: any lesson that can be played, the one begun last first. It may be planned for later, or from the middle of a book. */
    private fun lastResort(taken: Set<String>): RankedVideo? = library.videos
        .filter { it.key !in taken && playable(it) && !library.isDone(it) && !library.isDismissed(it) }
        .minWithOrNull(compareBy<RankedVideo> { later(it) }.thenBy { !textOk(it) }.thenByDescending { places[it.id]?.updatedAt ?: 0L }.thenBy { it.lesson ?: 0 }.thenBy { it.key in shownLately }.then(longOrder).thenBy { it.id })

    /** One more step: the subject asked for, and lessons long enough first. */
    private fun more(taken: Set<String>): RankedVideo? {
        val pool = free.filter { it.key !in taken && (it.length ?: 0) >= LEAST_SEC }
        return first(pool, compareBy<RankedVideo> { !textOk(it) }.thenBy { it.key in shownLately }.thenBy { liked(it) }.thenBy { it.length!! < PIECE_SEC }.then(longOrder))
    }

    private fun first(pool: List<RankedVideo>, order: Comparator<RankedVideo>): RankedVideo? {
        if (pool.isEmpty()) return null
        val top = pool.minWith(order)
        // The general score only separates what the rules of the day leave equal.
        return scorer.sort(pool.filter { order.compare(it, top) == 0 }, limit = 1).first()
    }

    companion object {
        /** The total may be 15 % over the time that was asked. */
        const val OVER = 1.15
        const val MOST_STEPS = 4
        const val REST_DAYS = 7L
        const val AWAY_DAYS = 3L
        private const val PIECE_SEC = 600
        private const val BIG_SEC = 20 * 60
        private const val SHORT_SEC = 600
        private const val SMALL_SHORT_SEC = 240
        private const val LEAST_SEC = 30
        private const val TINY_SEC = 120
        private const val SPARE_SEC = 120
        private const val FEW_CARDS = 5
        private const val BACK_CARDS = 10
        private const val BONUS_EVERY = 3L
    }
}
