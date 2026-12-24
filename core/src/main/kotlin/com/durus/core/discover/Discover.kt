package com.durus.core.discover

import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.progress.dayOf
import com.durus.core.rank.Library
import com.durus.core.rank.RankedVideo
import com.durus.core.rank.Scorer
import com.durus.core.rank.Taste
import com.durus.core.rank.Visual
import com.durus.core.rec.completes
import com.durus.core.rec.goesFurther
import com.durus.core.rec.neighbours
import com.durus.core.util.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random
import kotlinx.serialization.Serializable

/** The line « pourquoi » of a card. */
enum class Why {
    /** « Tu suis la Croyance » : [DrawCard.subject]. */
    LIKED_SUBJECT,

    /** A subject next to the one they like most. */
    NEAR_SUBJECT,

    /** Goes on from, or completes, the last finished lesson. */
    AFTER_LESSON,

    /** « Au hasard » */
    RANDOM,

    /** « Un savant que tu n'as pas encore écouté » */
    NEW_SCHOLAR,
}

/** [subject]: the one the card was drawn for, null when the lesson has no known subject. */
data class DrawCard(val video: RankedVideo, val why: Why, val subject: String?)

@Serializable
data class DrawnVideo(val id: String, val why: Why, val subject: String? = null, val group: String? = null)

/** A draw as it is kept on the phone. [day] = days since 1970; [subject] null = « Tout ». */
@Serializable
data class DrawRecord(val day: Long, val number: Int, val subject: String? = null, val videos: List<DrawnVideo>)

data class Draw(
    /** From 1, for this day and this subject. */
    val number: Int,
    val subject: String?,
    /** 6; fewer when the reserve is too small, or when some were dismissed since; empty = nothing left here. */
    val cards: List<DrawCard>,
    /** From the third draw of the day on: propose the plan first. The next draw is never refused. */
    val planFirst: Boolean,
    /** To add to the history at once. Null when it was already there, or when it must not be kept (offline). */
    val toSave: DrawRecord?,
)

/**
 * « Découvrir » (EXPERIENCE-2 §2.3). Built with the state of the moment; the draws already made are in the history given
 * to each call, so leaving and coming back shows the same cards whatever happened in between.
 *
 * [subjects]: ids of the subjects of the bar. [seed]: one number per phone, chosen at the first start.
 */
class Discover(
    private val library: Library,
    private val taste: Taste,
    private val subjects: List<String>,
    private val near: Map<String, List<String>>,
    private val journal: List<JournalEntry>,
    gestures: List<Gesture>,
    private val seed: Long,
    clock: Clock,
    zone: ZoneId,
) {
    private val today: LocalDate = dayOf(clock.now(), zone)
    private val day = today.toEpochDay()
    private val scorer = Scorer(library, taste, clock, zone)
    private val scores = HashMap<String, Double>()
    private val interest = Gestures.interest(journal, gestures, library, today).filterKeys(subjects::contains)
    private val quieter = Gestures.quieter(gestures, today) { library.find(it)?.subjects.orEmpty() }

    /** Strongest first. */
    private val liked = interest.entries.filter { it.value > 0 }
        .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key }).map { it.key }
    private val heard = HashSet<String>()
    private val heardLately = HashSet<String>()

    init {
        library.watched.forEach { w -> library.find(w.videoId)?.takeIf(library::isSeen)?.scholar?.let { heard += it } }
        for (e in journal) {
            if (e.type != JournalType.LISTEN && e.type != JournalType.LESSON_DONE) continue
            val scholar = library.find(e.ref)?.scholar ?: continue
            heard += scholar
            if (e.day.plusDays(REST_DAYS) > today) heardLately += scholar
        }
    }

    /** The draw on screen: the last one of today, or the first one if there is none yet. [only]: see [next]. */
    fun current(history: List<DrawRecord>, subject: String? = null, only: ((RankedVideo) -> Boolean)? = null): Draw {
        val last = history.filter { it.day == day && it.subject == subject }.maxByOrNull { it.number }
            ?: return make(history, 1, subject, only)
        val cards = last.videos.mapNotNull { d ->
            library.find(d.id)?.takeIf { !library.isDismissed(it) && only?.invoke(it) != false }?.let { DrawCard(it, d.why, d.subject) }
        }
        return Draw(last.number, subject, cards, hint(last.number, subject), null)
    }

    /**
     * « Nouveau tirage ». [only]: without Internet, true for what can be played; such a draw is not kept, so that the real
     * one comes back with the network.
     */
    fun next(history: List<DrawRecord>, subject: String? = null, only: ((RankedVideo) -> Boolean)? = null): Draw =
        make(history, (history.filter { it.day == day && it.subject == subject }.maxOfOrNull { it.number } ?: 0) + 1, subject, only)

    /** What is still useful of the history. */
    fun prune(history: List<DrawRecord>): List<DrawRecord> = history.filter { it.day > day - REST_DAYS }

    /** Inside one subject there is no limit at all: the hint is about chance only. */
    private fun hint(number: Int, subject: String?) = subject == null && number >= PLAN_FROM

    private fun make(history: List<DrawRecord>, number: Int, subject: String?, only: ((RankedVideo) -> Boolean)?): Draw {
        val shown = HashSet<String>()
        prune(history).forEach { r ->
            r.videos.forEach { d ->
                shown += d.id
                d.group?.let { shown += it }
                library.find(d.id)?.let { shown += it.key }
            }
        }
        val reserve = library.fresh.filter {
            it.visual != Visual.FIXED_TEXT && it.key !in shown && it.id !in shown &&
                (subject == null || subject in it.subjects) && only?.invoke(it) != false
        }
        val random = Random(mix(seed, day, number.toLong(), (subject ?: "").hashCode().toLong()))
        val cards = Table(reserve, subject, random).deal()
        val record = DrawRecord(day, number, subject, cards.map { DrawnVideo(it.video.id, it.why, it.subject, it.video.group) })
        return Draw(number, subject, cards, hint(number, subject), record.takeIf { only == null && cards.isNotEmpty() })
    }

    private fun scoreOf(v: RankedVideo) = scores.getOrPut(v.id) { scorer.score(v) }

    private val bestFirst: Comparator<RankedVideo> =
        compareBy<RankedVideo> { taste.ease(it.id) }.thenByDescending { scoreOf(it) }.thenByDescending { it.date ?: Long.MIN_VALUE }.thenBy { it.id }

    /** What the cards already on the table still allow. Each rule only counts what is spent, so an early card never lies. */
    private class Spent(cards: List<DrawCard>, private val oneSubject: Boolean) {
        private val scholars = cards.mapTo(HashSet()) { scholarOf(it.video) }
        private val keys = cards.mapTo(HashSet()) { it.video.key }
        private val known = cards.mapNotNullTo(HashSet()) { it.subject }
        private val unknown = cards.any { it.subject == null }
        private val notNew = cards.size - known.size
        private val notFilmed = cards.count { it.video.visual != Visual.SCHOLAR }
        private val used = IntArray(4).also { u -> cards.forEach { u[size(it.video)]++ } }

        /** [rule]: 0 = every rule; then lengths, picture, number of subjects and distinct scholars are given up in turn. */
        fun allows(v: RankedVideo, subject: String?, rule: Int): Boolean {
            if (v.key in keys || (subject == null && unknown)) return false
            if (rule < 4 && (v.scholar == null || v.scholar in scholars)) return false
            if (rule < 3 && !oneSubject && notNew + (if (subject == null || subject in known) 1 else 0) > SIZE - MIN_SUBJECTS) return false
            if (rule < 2 && notFilmed + (if (v.visual != Visual.SCHOLAR) 1 else 0) > SIZE - MIN_FILMED) return false
            return rule >= 1 || fits(size(v))
        }

        /** Two short, two medium, one long, one free: at most one card is over. */
        private fun fits(added: Int): Boolean {
            var over = 0
            for (i in 0..3) over += (used[i] + (if (i == added) 1 else 0) - ROOM[i]).coerceAtLeast(0)
            return over <= 1
        }

        private fun size(v: RankedVideo): Int {
            val s = v.length ?: return 3
            return if (s <= SHORT_SEC) 0 else if (s <= MEDIUM_SEC) 1 else 2
        }
    }

    /** One draw. */
    private inner class Table(private val reserve: List<RankedVideo>, private val chosen: String?, private val random: Random) {
        private val bySubject = HashMap<String, HashMap<String, MutableList<RankedVideo>>>()
        private val places: List<Place>
        private var tries = 0
        private var deadEnds = 0

        init {
            val known = subjects.toHashSet()
            if (chosen != null) known += chosen
            for (v in reserve) {
                val scholar = scholarOf(v)
                for (s in v.subjects) if (s in known) bySubject.getOrPut(s) { HashMap() }.getOrPut(scholar) { ArrayList() } += v
            }
            places = places()
        }

        fun deal(): List<DrawCard> {
            // In the order of the screen. Places 1 to 3 are looked for first, because chance must avoid their subjects.
            val out = arrayOfNulls<DrawCard>(SIZE)
            if (!place(0, out, 0)) {
                out.fill(null)
                // Not every rule can be kept with this reserve: each place then gives up as few of them as possible.
                for (p in places) {
                    val spent = Spent(out.filterNotNull(), chosen != null)
                    out[p.at] = (0..LAST_RULE).firstNotNullOfOrNull { rule -> options(p, out, spent, rule).firstOrNull() }
                }
            }
            return out.filterNotNull()
        }

        /** Tries the places one after the other and comes back when stuck; a dead end reads the whole reserve, so few are allowed. */
        private fun place(n: Int, out: Array<DrawCard?>, rule: Int): Boolean {
            if (n == places.size) return true
            val p = places[n]
            val spent = Spent(out.filterNotNull(), chosen != null)
            var stuck = true
            for (card in options(p, out, spent, rule).take(BRANCHES)) {
                stuck = false
                if (++tries > MAX_TRIES || deadEnds > MAX_DEAD_ENDS) return false
                out[p.at] = card
                if (place(n + 1, out, rule)) return true
                out[p.at] = null
            }
            if (stuck) deadEnds++
            return false
        }

        /** What place [p] may hold, its own rule first, then chance. */
        private fun options(p: Place, out: Array<DrawCard?>, spent: Spent, rule: Int): Sequence<DrawCard> =
            p.own(spent, rule) + chance(p, out, spent, rule)

        private inner class Place(val at: Int, val own: (Spent, Int) -> Sequence<DrawCard>)

        private fun places(): List<Place> {
            val none = { _: Spent, _: Int -> emptySequence<DrawCard>() }
            if (interest.isEmpty()) return (0 until SIZE).map { Place(it, none) } // the very first day: chance only
            val first = chosen ?: liked.first()
            val second = chosen ?: liked.getOrNull(1)
            val beside = if (second != null) listOf(second) else near[first].orEmpty().filter { it in subjects && it != first }
            val firstWhy = if (first in interest) Why.LIKED_SUBJECT else Why.RANDOM
            return listOf(
                Place(0) { s, r -> best(listOf(first), firstWhy, s, r) },
                Place(1) { s, r -> best(beside, if (second != null) firstWhy else Why.NEAR_SUBJECT, s, r) },
                Place(2) { s, r -> afterLesson(s, r) },
                Place(5) { s, r -> neverHeard(s, r) },
                Place(3, none),
                Place(4, none),
            )
        }

        /** The best lesson of a subject, by a scholar who was not heard these last 7 days. */
        private fun best(from: List<String>, why: Why, spent: Spent, rule: Int): Sequence<DrawCard> = from.asSequence().flatMap { s ->
            top(bySubject[s].orEmpty().filterKeys { it !in heardLately }.values.asSequence().flatten().filter { spent.allows(it, s, rule) }, BRANCHES)
                .map { DrawCard(it, why, s) }
        }

        private fun afterLesson(spent: Spent, rule: Int): Sequence<DrawCard> {
            val last = lastLesson ?: return emptySequence()
            val around = neighbours(last, near)
            val fit = reserve.asSequence().filter { it.subjects.any { s -> s in last.subjects || s in around } }
                .filter { goesFurther(it, last) || completes(it, last, around) }
                .filter { spent.allows(it, subjectOf(it, last, around), rule) }
            return top(fit, BRANCHES).asSequence().map { DrawCard(it, Why.AFTER_LESSON, subjectOf(it, last, around)) }
        }

        private fun subjectOf(v: RankedVideo, last: RankedVideo, around: Set<String>): String? = chosen
            ?: v.subjects.firstOrNull { it in subjects && it in last.subjects }
            ?: v.subjects.firstOrNull { it in subjects && it in around }
            ?: v.subjects.firstOrNull { it in subjects }

        /** A scholar never heard, in the subject they watch least; subjects watched as little are taken by chance. */
        private fun neverHeard(spent: Spent, rule: Int): Sequence<DrawCard> {
            val order = if (chosen != null) listOf(chosen) else subjects.shuffled(random).sortedBy { interest[it] ?: 0.0 }
            return order.asSequence().flatMap { s ->
                draw(s, spent, rule) { it !in heard && !it.startsWith(CHANNEL) }.map { DrawCard(it, Why.NEW_SCHOLAR, s) }
            }
        }

        /** A subject with equal chances (half for the quieter ones), then a scholar with equal chances, then one of the 20 best. */
        private fun chance(p: Place, out: Array<DrawCard?>, spent: Spent, rule: Int): Sequence<DrawCard> = sequence {
            if (chosen != null) {
                yieldAll(draw(chosen, spent, rule).map { DrawCard(it, Why.RANDOM, chosen) })
                return@sequence
            }
            val taken = listOf(0, 1, 2).filter { it != p.at }.mapNotNullTo(HashSet()) { out[it]?.subject }
            val order = weighted(subjects.filter { it !in taken })
            val rest = subjects.filter { it in taken }.shuffled(random)
            for (s in order + rest) yieldAll(draw(s, spent, rule).map { DrawCard(it, Why.RANDOM, s) })
            if (p.at == 3 || p.at == 4) {
                val unknown = reserve.filter { v -> v.subjects.none { it in subjects } && spent.allows(v, null, rule) }.groupBy(::scholarOf)
                for (scholar in unknown.keys.sorted().shuffled(random)) {
                    yieldAll(top(unknown.getValue(scholar).asSequence(), TOP).shuffled(random).map { DrawCard(it, Why.RANDOM, null) })
                }
            }
        }

        private fun draw(subject: String, spent: Spent, rule: Int, accept: (String) -> Boolean = { true }): Sequence<RankedVideo> {
            val scholars = bySubject[subject] ?: return emptySequence()
            return scholars.keys.filter(accept).sorted().shuffled(random).asSequence().flatMap { scholar ->
                // Among the lessons that fit the table: a scholar whose best ones are all long can still give a short one.
                // Two per scholar are enough to come back to; the rest would only repeat the same dead end.
                top(scholars.getValue(scholar).asSequence().filter { spent.allows(it, subject, rule) }, TOP).shuffled(random).take(2)
            }
        }

        private fun weighted(from: List<String>): List<String> {
            val left = from.toMutableList()
            val out = ArrayList<String>()
            while (left.isNotEmpty()) {
                var at = random.nextDouble() * left.sumOf(::weight)
                val pick = left.firstOrNull { s -> at -= weight(s); at < 0 } ?: left.last()
                left -= pick
                out += pick
            }
            return out
        }

        private fun weight(subject: String) = if (subject in quieter) 0.5 else 1.0

        /** The [n] best, best first, in one pass over a list that may hold the whole catalogue. */
        private fun top(videos: Sequence<RankedVideo>, n: Int): List<RankedVideo> {
            val kept = java.util.PriorityQueue(n + 1, bestFirst.reversed())
            for (v in videos) {
                if (kept.size < n) kept += v else if (bestFirst.compare(v, kept.peek()) < 0) { kept.poll(); kept += v }
            }
            return kept.sortedWith(bestFirst)
        }
    }

    private val lastLesson: RankedVideo? by lazy {
        journal.filter { it.type == JournalType.LESSON_DONE }.sortedWith(compareBy({ it.day }, { it.at })).asReversed()
            .firstNotNullOfOrNull { library.find(it.ref) }
    }

    companion object {
        const val SIZE = 6
        const val PLAN_FROM = 3
        const val MIN_SUBJECTS = 4
        const val MIN_FILMED = 4
        private const val SHORT_SEC = 10 * 60
        private const val MEDIUM_SEC = 30 * 60
        private const val REST_DAYS = 7L
        private const val TOP = 20
        private const val BRANCHES = 8
        private const val MAX_TRIES = 200
        private const val MAX_DEAD_ENDS = 4
        private const val LAST_RULE = 4

        /** Short, medium, long, unknown length. */
        private val ROOM = intArrayOf(2, 2, 1, 0)
        private const val CHANNEL = "channel:"

        /** Nobody can say that two unknown scholars are two different people: such a card needs the last rule. */
        private fun scholarOf(v: RankedVideo) = v.scholar ?: (CHANNEL + v.channel)

        /** SplitMix64: neighbouring days and numbers give unrelated draws. */
        private fun mix(vararg parts: Long): Long = parts.fold(0L) { h, p ->
            var z = h * 31 + p - 0x61c8864680b583ebL
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            z xor (z ushr 31)
        }
    }
}
