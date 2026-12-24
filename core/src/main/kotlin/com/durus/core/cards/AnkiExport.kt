package com.durus.core.cards

import com.durus.core.words.SenseState

/**
 * Cards for AnkiDroid, as plain data: `:app` gives them to `AddContentApi`.
 * That API cannot set the guid of a note and finds duplicates by the FIRST field only (`findDuplicateNotes`), so the
 * stable identifier is the first field: exporting twice updates the note instead of adding another.
 */
data class AnkiNote(
    /** Same order as [AnkiExport.FIELDS]. */
    val fields: List<String>,
    val tags: Set<String>,
    /** Files to hand over with `addMediaFromUri`, which chooses the final name and writes it in the field. */
    val imagePath: String?,
    val audioPath: String?,
) {
    val id: String get() = fields.first()
}

object AnkiExport {
    const val MODEL = "Durus 1"
    const val DECK = "Durus"
    val FIELDS = listOf("Id", "Arabic", "Lemma", "Sense", "Sentence", "Translation", "Source", "Image", "Audio")
    const val IMAGE_FIELD = 7
    const val AUDIO_FIELD = 8
    const val QUESTION = """<div dir="rtl" class="word">{{Arabic}}</div>"""
    const val ANSWER = """{{FrontSide}}<hr id="answer"><div>{{Sense}}</div><div dir="rtl">{{Sentence}}</div>""" +
        """<div>{{Translation}}</div>{{Image}}{{Audio}}<div>{{Source}}</div>"""

    /** [possible] and [missing] are the texts of the app for « sens possible » and « sens non disponible ». */
    fun notes(cards: List<Card>, possible: String, missing: String): List<AnkiNote> =
        cards.distinctBy { it.guid }.map { c ->
            val sense = listOfNotNull(c.senseFr, c.senseEn).joinToString(" · ")
            val shown = when {
                sense.isEmpty() -> missing
                c.senseState == SenseState.POSSIBLE -> "$sense ($possible)"
                else -> sense
            }
            val source = "https://youtu.be/${c.videoId}?t=${c.startMs / 1000}"
            AnkiNote(
                fields = listOf(c.guid, c.surface, c.lemma, shown, c.sentenceAr, c.sentenceTr.orEmpty(), source, "", "")
                    .map(::html),
                tags = setOf("durus"),
                imagePath = c.imagePath,
                audioPath = c.audioPath,
            )
        }

    private fun html(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
}
