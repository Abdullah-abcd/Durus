package com.durus.app.ui2.data

import com.durus.app.ui2.cards.CardOptions
import com.durus.app.data.settings.SettingsStore
import com.durus.core.hijri.EventAnswer
import com.durus.core.hijri.HijriShift
import com.durus.core.rec.Chain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** « Taille du texte », on top of the size chosen in Android. */
@Serializable
enum class TextChoice(val scale: Float) { NORMAL(1f), LARGE(1.2f), HUGE(1.45f) }

/** The moment of the day of the person, and the hour of its reminder. */
@Serializable
enum class Moment(val hour: Int, val minute: Int) { MORNING(7, 0), NOON(13, 0), EVENING(20, 30) }

/** Where in Explorer: the lesson touched, and the subject of its draw (null = all). */
@Serializable
data class DrawPlace(val video: String, val subject: String? = null)

/** What the new screens remember of the person and that `user.db` does not hold. A new field needs a default value. */
@Serializable
data class Choices(
    val welcomed: Boolean = false,
    /** « − 1 jour » / « + 1 jour »; null = « Calcul ». */
    val hijri: HijriShift? = null,
    /** Subjects chosen by the person; what they watch adds to it. */
    val subjects: Set<String> = emptySet(),
    /** « Qu'est-ce qui t'intéresse ? » is asked once. */
    val subjectsAsked: Boolean = false,
    /** 1 to 3 as in the catalogue; null = never said. */
    val level: Int? = null,
    val text: TextChoice = TextChoice.NORMAL,
    val moment: Moment = Moment.EVENING,
    val reminder: Boolean = false,
    /** Day (since 1970) of the last opening: the card of the event only comes at the first one. */
    val visit: Long? = null,
    val answers: List<EventAnswer> = emptyList(),
    /** Day where « Plus tard » was touched for the words. */
    val wordsLater: Long? = null,
    /** Lessons finished in a row through the recommendations. */
    val chain: Int = 0,
    /** The lesson of the player comes from the draw, or was reached from one that does: « Revenir au tirage ». */
    val draw: DrawPlace? = null,
) {
    fun answered(answer: EventAnswer) = copy(answers = (answers + answer).takeLast(MAX_ANSWERS))
    val chained get() = Chain(chain)
}

private const val MAX_ANSWERS = 60

/** One text in the [SettingsStore]: saved and exported with the other settings. */
class ChoiceStore(private val store: SettingsStore) {
    val choices: Flow<Choices> = store.texts(NAME).map(::read).distinctUntilChanged()

    suspend fun change(how: (Choices) -> Choices) = store.changeText(NAME) { json.encodeToString(Choices.serializer(), how(read(it))) }

    /** « Mots nouveaux par jour », the same number for the screen of the cards and for the path of the day. */
    val newPerDay: Flow<Int> = store.texts(CardOptions.NEW_PER_DAY).map(CardOptions::perDay).distinctUntilChanged()
    suspend fun setNewPerDay(count: Int) = store.putText(CardOptions.NEW_PER_DAY, count.toString())

    private fun read(text: String?): Choices = parse(text)

    companion object {
        const val NAME = "ui2_choices"

        /** A copy brought back: what was chosen here stays, the rest is completed. */
        fun merge(here: String, copy: String): String {
            val a = parse(here); val b = parse(copy)
            return json.encodeToString(
                Choices.serializer(), a.copy(
                    subjects = a.subjects + b.subjects, subjectsAsked = a.subjectsAsked || b.subjectsAsked, level = a.level ?: b.level,
                    text = if (a.text == TextChoice.NORMAL) b.text else a.text, moment = if (a.reminder) a.moment else b.moment, reminder = a.reminder || b.reminder,
                    answers = (b.answers + a.answers).distinct().sortedBy { it.epochDay }.takeLast(MAX_ANSWERS),
                ),
            )
        }

        private fun parse(text: String?): Choices = try {
            if (text == null) Choices() else json.decodeFromString(Choices.serializer(), text)
        } catch (_: SerializationException) {
            Choices() // written by another version
        }
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    }
}
