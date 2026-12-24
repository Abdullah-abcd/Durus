package com.durus.app.ui2.data

import com.durus.app.core.orReport
import com.durus.app.data.settings.SettingsStore
import com.durus.core.day.DayAsk
import com.durus.core.day.DayCards
import com.durus.core.day.DayPlanner
import com.durus.core.day.DayThread
import com.durus.core.progress.JournalType
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** [thread] null: no lesson can be offered now (« Le fil a besoin d'Internet une fois », or no catalogue yet). */
class DayNow(val thread: DayThread?, val cards: DayCards, val learning: Learning, val shares: Shares)

/** « Le fil d'aujourd'hui » as the screens read it, and what the person may choose about it. Kept in the settings. */
class DayThreads(private val store: SettingsStore, private val learning: Flow<Learning?>, private val shares: Flow<Shares>) {
    /** Days since 1970 of the touches that hold for one day only. */
    @Serializable
    data class Choice(val minutes: Int? = null, val small: Long? = null, val full: Long? = null) {
        fun ask(day: Long, subjects: Set<String>) = DayAsk(minutes ?: DayAsk().minutes, subjects, small == day, full == day)
    }

    val choice: Flow<Choice> = store.texts(CHOICE).map(::choice).distinctUntilChanged()

    /** « Temps par jour »: 5, 15, 30 or 60. What is done today stays done. */
    suspend fun setMinutes(minutes: Int) = change { it.copy(minutes = minutes.coerceIn(5, 60)) }
    /** « Petit jour · 5 min », and back: « Le fil complet ». For today only. */
    suspend fun setSmall(day: Long, small: Boolean) = change { it.copy(small = day.takeIf { small }, full = day.takeIf { !small }) }
    private suspend fun change(how: (Choice) -> Choice) = store.changeText(CHOICE) { JSON.encodeToString(Choice.serializer(), how(choice(it))) }

    /** Made at the first look of the day, then frozen. Null while the phone reads. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val now: Flow<DayNow?> = combine(learning, choice, shares, ::Triple).mapLatest { (l, c, s) -> l?.let { today(it, c, s) } }.distinctUntilChanged { a, b -> a === b }

    private suspend fun today(l: Learning, c: Choice, s: Shares): DayNow {
        val history = history(store.text(THREADS))
        val reviewed = l.entries.filter { it.type == JournalType.CARD_REVIEW && it.day == l.today }.distinctBy { it.ref }.size
        val cards = DayCards(l.waitingCards, reviewed)
        if (!l.shelf.here) return DayNow(null, cards, l, s)
        val thread = DayPlanner(
            l.library, l.taste, l.plan, l.followed, l.entries, cards, c.ask(l.today.toEpochDay(), l.choices.subjects), history, l.clock, l.zone,
            playable = { l.online || l.isSaved(it.id) }, hasText = s::hasText,
        ).today()
        // Without a lesson it is not a day: it is made again as soon as there is Internet.
        if (thread.lessons.isEmpty()) return DayNow(null, cards, l, s)
        if (history.none { it == thread }) outcome("day_thread") {
            store.changeText(THREADS) { JSON.encodeToString(LIST, (history(it).filter { t -> t.day != thread.day } + thread).sortedBy { t -> t.day }.takeLast(DayPlanner.REST_DAYS.toInt() + 1)) }
        }.orReport()
        return DayNow(thread, cards, l, s)
    }

    companion object {
        const val CHOICE = "ui2_day"
        const val THREADS = "ui2_day_threads"
        private val LIST = ListSerializer(DayThread.serializer())
        private val JSON = Json { ignoreUnknownKeys = true; coerceInputValues = true }
        /** Written by another version, or damaged: starts again empty. */
        private fun history(text: String?): List<DayThread> = text?.let { outcome("day_threads") { JSON.decodeFromString(LIST, it) }.orNull() }.orEmpty()
        private fun choice(text: String?): Choice = text?.let { outcome("day_choice") { JSON.decodeFromString(Choice.serializer(), it) }.orNull() } ?: Choice()
    }
}
