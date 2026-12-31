package com.durus.app.data.userdb

import com.durus.app.data.userdb.schema.*
import kotlinx.serialization.Serializable

/** What the person did, outside any database: read from the old app or from an export file. */
@Serializable
data class UserBundle(
    val videos: List<VideoRefRow> = emptyList(),
    val progress: List<ProgressRow> = emptyList(),
    val journal: List<JournalRow> = emptyList(),
    val lists: List<ListCtxRow> = emptyList(),
    val items: List<ListItemRow> = emptyList(),
    val plan: List<PlanRow> = emptyList(),
    val rules: List<PlanRuleRow> = emptyList(),
    val saved: List<SavedRow> = emptyList(),
    val cards: List<CardRow> = emptyList(),
    /** [ReviewLogRow.cardId] is the id of a card of [cards], not of the database it goes into. */
    val reviews: List<ReviewLogRow> = emptyList(),
    val words: List<WordKnownRow> = emptyList(),
    val signals: List<SignalRow> = emptyList(),
) {
    val rows: Int
        get() = progress.size + journal.size + lists.size + plan.size + rules.size + saved.size + cards.size + reviews.size + words.size + signals.size
}

/**
 * Adds a bundle to `user.db` without ever taking anything away (§4.6): furthest place, finished wins, journal by maximum,
 * cards by `guid`, the newest version of a list. Merging the same bundle twice changes nothing.
 */
internal class UserMerger(private val db: UserDb) {
    /** Call it inside a transaction. */
    fun merge(b: UserBundle) {
        val user = db.user()
        val dao = db.progressDao()
        user.snap(b.videos)

        dao.putMerged(
            b.progress.groupBy { it.videoId }.values.mapNotNull { same ->
                val old = dao.get(same.first().videoId)
                (same + listOfNotNull(old)).reduce(ProgressRule::merge).takeIf { it != old }
            },
        )
        for (line in b.journal) {
            dao.journalLine(line.day, line.type, line.ref, line.at)
            dao.journalAtLeast(line.day, line.type, line.ref, line.seconds)
        }

        val items = b.items.groupBy { it.ctxKey }
        for (list in b.lists) {
            val old = user.list(list.ctxKey)
            if (old != null && old.updatedAt >= list.updatedAt) continue
            // The place in the list counts from 0 whatever the numbers of the file.
            val sorted = items[list.ctxKey].orEmpty().sortedBy { it.pos }
            val index = sorted.indexOfFirst { it.pos >= list.idx }.let { if (it < 0) sorted.lastIndex else it }.coerceAtLeast(0)
            user.putItems(list.ctxKey, sorted.map { it.videoId })
            user.putList(list.copy(idx = index))
        }

        mergePlan(b, user)
        user.saveAll(b.saved)

        val cardIds = HashMap<Long, Long>()
        for (card in b.cards) {
            val old = user.card(card.guid, card.lemma)
            cardIds[card.id] = old?.id ?: user.insertCard(card.copy(id = 0))
            // The copy that was reviewed last knows best when the word comes back.
            if (old != null && card.isNewerThan(old)) {
                user.putCard(card.copy(id = old.id, guid = old.guid, lemma = old.lemma, imagePath = card.imagePath ?: old.imagePath, audioPath = card.audioPath ?: old.audioPath, fault = card.fault ?: old.fault))
            }
        }
        for (r in b.reviews) {
            val id = cardIds[r.cardId] ?: continue
            if (!user.hasReview(id, r.at)) user.insertReview(r.copy(id = 0, cardId = id))
        }
        for (w in b.words) if ((user.word(w.lemma)?.at ?: Long.MIN_VALUE) < w.at) user.putWord(w)
        user.addSignals(b.signals)
    }

    private fun mergePlan(b: UserBundle, user: UserDao) {
        val ruleIds = HashMap<Long, Long>()
        val rules = user.rulesNow().toMutableList()
        for (r in b.rules) {
            val same = rules.firstOrNull { it.ctxKey == r.ctxKey }
            ruleIds[r.id] = same?.id ?: user.insertRule(r.copy(id = 0)).also { rules += r.copy(id = it) }
        }
        val there = user.planNow()
        val todo = there.filter { it.state == "todo" }.mapTo(HashSet()) { it.videoId }
        val known = there.mapTo(HashSet()) { it.videoId to it.createdAt }
        for (p in b.plan) {
            // The same line, perhaps done or removed since: what the person did last on this phone stays.
            if (!known.add(p.videoId to p.createdAt)) continue
            if (p.state == "todo" && !todo.add(p.videoId)) continue
            user.insertPlan(p.copy(id = 0, ruleId = p.ruleId?.let(ruleIds::get)))
        }
    }

    private fun CardRow.isNewerThan(old: CardRow): Boolean {
        val (mine, theirs) = (lastReviewAt ?: 0) to (old.lastReviewAt ?: 0)
        return mine > theirs || mine == theirs && old.state == "new" && state != "new"
    }
}
