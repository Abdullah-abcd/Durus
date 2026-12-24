package com.durus.app.ui2.cards

import com.durus.core.cards.CardShow
import com.durus.core.cards.SessionRules

/**
 * What the person chose for all the cards. Kept in the settings of the rebuild (`AppGraph.settingsStore`), under these names; the
 * screen Réglages writes [NEW_PER_DAY] (5, 10 or 15) for « Mots nouveaux par jour ».
 */
class CardOptions(private val read: suspend (String) -> String?, private val write: suspend (String, String?) -> Unit) {
    data class Values(val show: CardShow = CardShow(), val slow: Boolean = false, val newPerDay: Int = SessionRules().newPerDay, val loopKnown: Boolean = false)

    suspend fun values() = Values(
        show(read(SHOW)), read(SLOW) == "1",
        perDay(read(NEW_PER_DAY)),
        read(LOOP_KNOWN) == "1",
    )

    suspend fun save(show: CardShow) = write(SHOW, listOf(show.image, show.sound, show.sentence, show.autoPlay).joinToString("") { if (it) "1" else "0" })
    suspend fun saveSlow(on: Boolean) = write(SLOW, if (on) "1" else null)
    /** « Écoute, puis répète pendant le silence. » was read. */
    suspend fun loopKnown() = write(LOOP_KNOWN, "1")

    /** « Sans regarder »: the three phrases of the first time were heard. */
    suspend fun knowsEyesFree(): Boolean = read(EYES_FREE_KNOWN) == "1"
    suspend fun eyesFreeKnown() = write(EYES_FREE_KNOWN, "1")

    companion object {
        const val SHOW = "card_show"
        const val SLOW = "card_slow"
        const val NEW_PER_DAY = "cards_new_per_day"
        const val LOOP_KNOWN = "card_loop_known"
        const val EYES_FREE_KNOWN = "card_eyes_free_known"

        fun perDay(text: String?): Int = text?.toIntOrNull()?.takeIf { it in SessionRules.NEW_PER_DAY_CHOICES } ?: SessionRules().newPerDay

        /** Anything unexpected: everything on, as at the start. */
        internal fun show(text: String?): CardShow {
            val on = text?.takeIf { it.length == 4 && it.all { c -> c == '0' || c == '1' } }?.map { it == '1' } ?: return CardShow()
            return if (!on[1] && !on[2]) CardShow() else CardShow(on[0], on[1], on[2], on[3])
        }
    }
}
