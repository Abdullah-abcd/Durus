package com.durus.app.data.userdb

import com.durus.app.data.userdb.schema.*
import com.durus.core.cards.Card
import com.durus.core.cards.CardState
import com.durus.core.cards.Memory
import com.durus.core.cards.Rating
import com.durus.core.cards.ReviewLog
import com.durus.core.cards.ReviewOrigin
import com.durus.core.cards.SentenceFault
import com.durus.core.plan.PlanItem
import com.durus.core.plan.PlanRule
import com.durus.core.plan.PlanState
import com.durus.core.progress.JournalEntry
import com.durus.core.progress.JournalType
import com.durus.core.rank.Watched
import com.durus.core.words.SenseState
import java.time.DayOfWeek
import java.time.LocalDate

/* From the lines of `user.db` to the types of `:core`, and back. */

fun ProgressRow.toWatched(ref: VideoRefRow? = null) = Watched(videoId, positionMs, done, updatedAt, ref?.dupGroup)

/** Null for a type written by a newer version of the app. */
fun JournalRow.toEntry(): JournalEntry? = JournalType.of(type)?.let { JournalEntry(LocalDate.parse(day), it, ref, seconds, at) }

fun JournalEntry.toRow() = JournalRow(day.toString(), type.code, ref, seconds, at)

fun PlanRow.toItem() = PlanItem(
    videoId, day?.let(LocalDate::parse), ord,
    when (state) { "todo" -> PlanState.TODO; "done" -> PlanState.DONE; else -> PlanState.REMOVED }, slips, ruleId, createdAt, id,
)

/** [old]: the line it comes from, for what `PlanItem` does not hold. */
fun PlanItem.toRow(now: Long, old: PlanRow? = null) = PlanRow(
    id, videoId, old?.ctxKey, day?.toString(), ord, state.name.lowercase(), slips, ruleId, createdAt,
    if (state == PlanState.DONE) old?.doneAt ?: now else null,
)

/** `changePlan` with the functions of `Planner`, which only know [PlanItem]. */
fun UserDao.changePlanItems(now: Long, change: (List<PlanItem>) -> List<PlanItem>) = changePlan { rows ->
    val old = rows.associateBy { it.id }
    change(rows.map { it.toItem() }).map { it.toRow(now, old[it.id]) }
}

fun PlanRuleRow.toRule() = PlanRule(id, DayOfWeek.entries.filter { daysMask shr it.ordinal and 1 == 1 }.toSet(), LocalDate.parse(fromDay), perDay, active)

fun PlanRule.toRow(ctxKey: String) = PlanRuleRow(id, ctxKey, days.fold(0) { m, d -> m or (1 shl d.ordinal) }, perDay, fromDay.toString(), active)

fun CardRow.toCard() = Card(
    guid, lemma, surface, senseEn, senseFr,
    SenseState.entries.firstOrNull { it.name.lowercase() == senseState } ?: SenseState.MISSING,
    sentenceAr, sentenceTr, videoId, startMs, endMs, imagePath, audioPath,
    CardState.entries.firstOrNull { it.name.lowercase() == state } ?: CardState.SUSPENDED,
    if (stability != null && difficulty != null) Memory(stability, difficulty) else null, dueAt, lastReviewAt, reps, lapses, createdAt,
    SentenceFault.entries.firstOrNull { it.name.lowercase() == fault },
)

/** [id]: the one of the line it comes from, 0 for a new card. */
fun Card.toRow(id: Long = 0) = CardRow(
    id, guid, lemma, surface, senseEn, senseFr, senseState.name.lowercase(), sentenceAr, sentenceTr, videoId, startMs, endMs, imagePath,
    audioPath, state.name.lowercase(), memory?.stability, memory?.difficulty, dueAt, lastReviewAt, reps, lapses, createdAt, fault?.name?.lowercase(),
)

fun ReviewLogRow.toLog(guid: String): ReviewLog? = Rating.entries.firstOrNull { it.value == rating }?.let {
    ReviewLog(guid, at, it, elapsedDays, scheduledDays, if (sBefore != null && dBefore != null) Memory(sBefore, dBefore) else null, ReviewOrigin.entries.firstOrNull { o -> o.name.lowercase() == origin })
}

fun ReviewLog.toRow(cardId: Long) = ReviewLogRow(0, cardId, at, rating.value, elapsedDays, scheduledDays, before?.stability, before?.difficulty, origin?.name?.lowercase())
