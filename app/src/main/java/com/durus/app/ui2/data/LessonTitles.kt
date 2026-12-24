package com.durus.app.ui2.data

import androidx.compose.runtime.Immutable
import com.durus.app.core.AppGraph
import com.durus.app.core.orReport
import com.durus.app.data.translate.TitleTranslator
import com.durus.app.ui2.Ui2Switch
import com.durus.core.catalog.ExtractId
import com.durus.core.util.outcome
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** What a lesson is called where it comes from: by its channel, and in French by the catalogue. */
@Immutable
data class RawTitle(val original: String, val french: String? = null)

/** What is written on the screen. [arabic]: the original, under a translation. */
@Immutable
data class ShownTitle(val title: String, val arabic: String? = null)

/**
 * The one rule for the title of a lesson, everywhere in the new interface: screens, player, notification, share.
 * In the language chosen for the titles: the French of the catalogue, else the automatic translation, else, and until it comes, what
 * the channel wrote. Never changes: [Titles.book] gives a new one when a translation arrives.
 */
class TitleBook(language: String?, private val translated: Map<String, String> = emptyMap(), private val ask: (String) -> Unit = {}) {
    /** fr, en, or null: as the channel wrote them. */
    val language: String? = language?.takeIf { it == "fr" || it == "en" }

    fun of(raw: RawTitle): ShownTitle {
        if (language == null || raw.original.isBlank() && raw.french.isNullOrBlank()) return ShownTitle(neat(raw.original))
        val known = raw.french?.takeIf { language == "fr" && it.isNotBlank() }
        val title = known ?: automatic(raw.original)
        return ShownTitle(neat(title), raw.original.takeIf { it != title && isArabic(it) })
    }

    /** « 12. » in front stays, and is not translated: the same requests as the present screens. */
    private fun automatic(original: String): String {
        val number = NUMBER.find(original)?.value.orEmpty()
        val core = original.removePrefix(number)
        val found = translated[core]?.takeIf { it.isNotBlank() }
        if (found == null && core.isNotBlank()) ask(core)
        return number + (found ?: core)
    }

    /** The same answers: only a new try separates them. */
    fun same(other: TitleBook) = language == other.language && translated === other.translated

    private companion object {
        val NUMBER = Regex("^\\d+\\. "); val GAPS = Regex("[_ ]{2,}|_")
        /** The same words, only easier to read: no « _ » for a space, no quote mark alone at the end or the start of a line. */
        fun neat(title: String): String {
            val t = if ('_' in title) title.replace(GAPS, " ").trim() else title
            return if ('«' in t || '»' in t) t.replace("« ", "«\u00A0").replace(" »", "\u00A0»") else t
        }
    }
}

/** The language chosen for the titles, and the translations as they arrive. [ask] costs nothing for a title already asked. */
class Titles(
    private val language: StateFlow<String?> = MutableStateFlow(null), private val translations: StateFlow<Map<String, String>> = MutableStateFlow(emptyMap()),
    private val ask: (String) -> Unit = {}, /** Changes when the titles that failed may be asked again. */ private val again: Flow<Int> = flowOf(0),
) {
    val book: Flow<TitleBook> = combine(language, translations, again) { l, t, _ -> TitleBook(l, t, ask) }
    val now: TitleBook get() = TitleBook(language.value, translations.value, ask)
}

/** For what is outside the screens and only holds the original title: the notification, the lock screen, the car. */
object AppTitles {
    val titles by lazy { Titles(TitleTranslator.language, TitleTranslator.translations, TitleTranslator::request, TitleTranslator.retry) }

    /** Null in the old interface: it keeps the original titles there. */
    private val book = MutableStateFlow<TitleBook?>(null)
    /** Read once in the catalogue; blank: it has none. */
    private val french = ConcurrentHashMap<String, String>()
    private val asked = ConcurrentHashMap.newKeySet<String>()
    private val _news = MutableStateFlow(0)
    /** Moves when a title given by [shown] may be another one. */
    val news: StateFlow<Int> = _news

    /** The title now. Never waits: [news] says when a better one is there. */
    fun shown(videoId: String, original: String): String {
        val b = book.value ?: return original
        if (ExtractId.of(videoId) != null) return original // written by the app, in the language of the person
        val known = french[videoId]
        // The French of the catalogue wins: nothing is asked, or shown, before knowing whether there is one.
        if (known == null) { read(videoId); return original }
        return b.of(RawTitle(original, known)).title
    }

    private fun read(id: String) {
        if (!asked.add(id)) return
        AppGraph.io.launch {
            french[id] = outcome("title") {
                val catalogue = withTimeoutOrNull(WAIT_MS) { AppGraph.published.filterNotNull().first() }
                val row = catalogue?.db?.catalog()?.video(id)
                if (row != null) row.titleFr else AppGraph.userData.value?.db?.user()?.videoRef(id)?.titleTr
            }.orReport().orEmpty() // a failure is not tried again without end
            asked.remove(id)
            _news.update { it + 1 }
        }
    }

    /** For the life of the process: a lesson goes on without any screen. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun follow() {
        AppGraph.settings.settings.map { it.trialVersions }.distinctUntilChanged().flatMapLatest { trial ->
            if (!trial) flowOf(false) else AppGraph.settingsStore.settings.map { Ui2Switch.isOn(true, it.shell) }.distinctUntilChanged()
        }.flatMapLatest { new -> if (new) titles.book else flowOf(null) }
            .distinctUntilChanged { a, b -> a === b || a != null && b != null && a.same(b) }
            .collect { b -> book.value = b; _news.update { it + 1 } }
    }

    private const val WAIT_MS = 10_000L
}
