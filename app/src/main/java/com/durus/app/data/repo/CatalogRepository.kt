package com.durus.app.data.repo

import com.durus.app.data.db.ChannelDao
import com.durus.app.data.db.KvDao
import com.durus.app.data.db.VideoDao
import com.durus.app.data.model.Channel
import com.durus.app.data.model.Video
import com.durus.app.data.source.NewPipeSource
import com.durus.app.data.source.WhitelistSource
import com.durus.app.core.orReport
import com.durus.core.util.orNull
import com.durus.core.util.outcome
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import com.durus.core.gate.GateDeniedException
import com.durus.core.util.Failure
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import com.durus.core.util.secondChance
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

/**
 * The catalog: allowed channels, their videos, and the home rows (one per scholar).
 * Refresh = the published catalogue when it is on the phone, without asking YouTube anything. Until there is one:
 * whitelist from GitHub + RSS of active channels (inactive ones weekly).
 */
class CatalogRepository(
    private val whitelist: WhitelistSource,
    /** The last videos of a channel, asked to YouTube. */
    private val rss: (id: String, name: String) -> List<Video>,
    private val newPipe: NewPipeSource,
    private val channelDao: ChannelDao,
    private val videoDao: VideoDao,
    private val kv: KvDao,
    private val io: CoroutineScope,
    private val severalScholarsLabel: String,
    private val quranLabel: String = "Quran",
) {
    /** One home row: a scholar (or "several scholars"), his channels, their latest videos. */
    data class Row(val title: String, val channels: List<Channel>, val videos: List<Video>, val haram: Boolean)

    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    val channels: StateFlow<List<Channel>> = _channels.asStateFlow()

    private val _rows = MutableStateFlow<List<Row>>(emptyList())
    val rows: StateFlow<List<Row>> = _rows.asStateFlow()

    /** The Quran tab: every reciter of the list, as soon as anything of the catalogue is there. */
    private val _reciters = MutableStateFlow<List<Row>>(emptyList())
    val reciters: StateFlow<List<Row>> = _reciters.asStateFlow()

    private val _latest = MutableStateFlow<List<Video>>(emptyList())
    val latest: StateFlow<List<Video>> = _latest.asStateFlow()

    /** done / total while refreshing, null otherwise. */
    private val _progress = MutableStateFlow<Pair<Int, Int>?>(null)
    val refreshProgress: StateFlow<Pair<Int, Int>?> = _progress.asStateFlow()

    private val opened = CompletableDeferred<Published?>()

    /** Said once, at each start: the published catalogue, or null when it cannot be opened. A refresh waits for it. */
    fun published(catalogue: Published?) { opened.complete(catalogue) }

    private suspend fun published(): Published? = withTimeoutOrNull(OPEN_MS) { opened.await() }

    interface Published {
        /** False: nothing was ever published, or not received yet. */
        fun isHere(): Boolean
        fun isOld(): Boolean
        /** Asks our server for what is new, at most once in a few hours unless [now]. */
        suspend fun update(now: Boolean)
        suspend fun channels(known: List<Channel>): List<Channel>
        /** Returns the number of new videos. */
        suspend fun pour(): Int
        /** Addresses of the channels the person follows. */
        fun followed(): Set<String>
    }

    init {
        io.launch {
            _channels.value = withCache(whitelist.load())
            if (kv.get("short_dates") != "1") { videoDao.forgetShortDates(); kv.put("short_dates", "1") }
            rebuildRows()
        }
    }

    /** Adds ids/avatars we already know to the whitelist entries. */
    private fun withCache(list: List<Channel>): List<Channel> {
        val cache = channelDao.all()
        return list.map { ch ->
            val row = cache[ch.url]
            ch.copy(id = ch.id ?: row?.id ?: CHANNEL_ID.find(ch.url)?.groupValues?.get(1),
                avatar = ch.avatar ?: row?.avatar)
        }
    }

    /** Returns the number of new videos. */
    suspend fun refresh(auto: Boolean = false): Int = withContext(Dispatchers.IO) {
        refreshing.withLock {
            val catalogue = published()
            // Whatever goes wrong with the catalogue, the way that worked before it still does.
            val added = catalogue?.let { outcome("catalog_refresh") { refreshFrom(it, auto) }.orReport() }
            added ?: doRefresh()
        }
    }

    /** Null: there is no catalogue. */
    private suspend fun refreshFrom(catalogue: Published, auto: Boolean): Int? {
        if (!catalogue.isHere()) return null
        catalogue.update(now = !auto)
        _channels.value = withCache(catalogue.channels(whitelist.load()))
        videoDao.deleteOtherChannels(_channels.value.mapNotNull { it.id })
        var added = catalogue.pour()
        if (catalogue.isOld()) added += askFollowed(catalogue.followed())
        rebuildRows()
        return added
    }

    /** Our server has been silent for days (§5.5): the followed channels are asked to YouTube, 10 at most, once a day. */
    private suspend fun askFollowed(followed: Set<String>): Int {
        val now = System.currentTimeMillis()
        val day = (now / DAY_MS).toString()
        if (kv.get("cat:rss_day") == day) return 0
        kv.put("cat:rss_day", day)
        return _channels.value.filter { it.url in followed && it.id != null }.sortedBy { kv.get("rss:${it.id}")?.toLongOrNull() ?: 0 }.take(10).sumOf { ch ->
            val list = outcome("rss") { rss(ch.id!!, ch.name) }.orNull() ?: return@sumOf 0
            kv.put("rss:${ch.id}", now.toString())
            videoDao.upsert(list)
        }
    }

    /** The catalogue has just been opened, or has new files: its channels and videos are shown, without any request. */
    suspend fun showPublished() = withContext(Dispatchers.IO) {
        refreshing.withLock {
            val catalogue = published()?.takeIf { it.isHere() } ?: return@withLock
            _channels.value = withCache(catalogue.channels(whitelist.load()))
            if (catalogue.pour() > 0 || _rows.value.isEmpty()) rebuildRows()
        }
    }

    /** One refresh at a time (manual button and background job never overlap). */
    private val refreshing = kotlinx.coroutines.sync.Mutex()

    private suspend fun doRefresh(): Int = coroutineScope {
        whitelist.refresh()
        _channels.value = withCache(whitelist.load())
        videoDao.deleteOtherChannels(_channels.value.mapNotNull { it.id })
        val now = System.currentTimeMillis()
        // Skip channels checked a few minutes ago: a second tap on "refresh" is instant.
        val due = _channels.value.filter { ch ->
            val last = ch.id?.let { kv.get("rss:$it")?.toLongOrNull() } ?: 0L
            ch.id != null && now - last > FRESH_MS && (ch.active || now - last > WEEK_MS)
        }
        val done = AtomicInteger(0)
        val limit = Semaphore(8)
        val added = AtomicInteger(0)
        try {
            // YouTube's feeds often answer 503 and work a moment later, and a network that just came back loses requests.
            secondChance(due, SECOND_CHANCE_MS) { list ->
                val failed = coroutineScope {
                    list.map { ch ->
                        async {
                            limit.withPermit {
                                val result = outcome("rss") { videoDao.upsert(rss(ch.id!!, ch.name)).also { kv.put("rss:${ch.id}", now.toString()) } }
                                if (result is Outcome.Ok) added.addAndGet(result.value)
                                val d = done.incrementAndGet()
                                if (d <= due.size) _progress.value = d to due.size
                                if (d % 100 == 0) rebuildRows() // first launch: show rows as they arrive
                                ch.takeIf { result is Outcome.Fail && mayWorkLater(result.cause) }
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
                if (failed.isNotEmpty()) rebuildRows() // what we have is shown without waiting for the rest
                failed
            }
        } finally {
            _progress.value = null
        }
        rebuildRows()
        added.get()
    }

    /** Not while the gate is closed, nor for a feed that YouTube says is not there. */
    private fun mayWorkLater(failure: Failure) = failure.error is IOException && failure.error !is GateDeniedException &&
        Regex("HTTP 4\\d\\d").find(failure.error?.message.orEmpty()) == null

    private fun rebuildRows() {
        index = null
        val chs = _channels.value.filter { it.id != null }
        // Quran recitations of the Haram imams have their own rows, not in "Latest lessons".
        _latest.value = videoDao.latest(40, chs.filter { !it.isHaramImam }.map { it.id!! })
        // Channels without one scholar: Quran recitation channels apart (with the Haram imams, at the end),
        // the others are "lessons by several scholars".
        val quranWords = listOf("قرآن", "القرآن", "تلاوة", "تلاوات", "quran", "coran", "recitation", "récitation")
        fun quranish(c: Channel) = c.isHaramImam || quranWords.any { c.name.lowercase().contains(it) }
        val all = chs.groupBy { it.scholarGroup ?: if (quranish(it)) quranLabel else severalScholarsLabel }
            .map { (name, list) ->
                val quran = list.all { it.isHaramImam } || name == quranLabel
                // Quran row: several reciters in turn, not twenty recitations of the same one.
                val videos = if (!quran) videoDao.latest(20, list.map { it.id!! })
                else videoDao.latest(80, list.map { it.id!! }).groupBy { it.channelId }.values
                    .let { groups -> (0 until 20).flatMap { i -> groups.mapNotNull { it.getOrNull(i) } } }.take(20)
                Row(name, list, videos, quran)
            }
            .sortedWith(compareBy<Row> { it.haram }.thenByDescending { it.videos.firstOrNull()?.publishedAt ?: 0L })
        _rows.value = all.filter { it.videos.isNotEmpty() }
        // A reciter whose feed did not answer is still there: his surahs are searched in his channels.
        _reciters.value = if (_rows.value.isEmpty()) emptyList() else all.filter { it.haram }
    }

    /** The channel of a video we already know, or null. */
    fun knownChannelId(videoId: String): String? = videoDao.channelIdOf(videoId)

    fun channelByUrl(url: String): Channel? = _channels.value.firstOrNull { it.url == url }

    /**
     * Channel of any video, even outside the list: uses the id we know, or asks YouTube once.
     * Blocking network call on IO.
     */
    suspend fun resolveChannel(item: com.durus.app.data.model.QueueItem): Channel? = withContext(Dispatchers.IO) {
        val id = item.channelId.ifEmpty { runCatching { newPipe.videoItem(item.videoId).channelId }.getOrDefault("") }
        if (id.isEmpty()) return@withContext null
        _channels.value.firstOrNull { it.id == id }
            ?: Channel("https://www.youtube.com/channel/$id", item.channelName, false, emptyList(), null, emptyList(), id = id)
    }

    /**
     * Finds a playlist of the channel that contains this video, so it can be suggested under it.
     * Checks the playlists whose name looks most like the video title first. Result cached. Null: none found.
     */
    suspend fun playlistOf(item: com.durus.app.data.model.QueueItem, channel: Channel): com.durus.app.data.model.PlaylistRef? =
        try {
            findPlaylistOf(item, channel)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    /** Same, but throws when it could not look (network): that is not an answer and is not remembered. */
    suspend fun findPlaylistOf(item: com.durus.app.data.model.QueueItem, channel: Channel): com.durus.app.data.model.PlaylistRef? =
        withContext(Dispatchers.IO) {
            val cacheKey = "plof:${item.videoId}"
            when (val known = PlaylistMemory.read(kv.get(cacheKey), System.currentTimeMillis())) {
                is PlaylistMemory.Known.Found -> return@withContext com.durus.app.data.model.PlaylistRef(known.url, known.name, null, 0)
                PlaylistMemory.Known.None -> return@withContext null
                null -> Unit
            }
            val found = run {
                val playlists = newPipe.channelPlaylists(channel, null).items
                val words = com.durus.app.data.search.TextNorm.tokens(item.title)
                    .map(com.durus.app.data.search.TextNorm::stem).filter { it.length >= 3 && !it.all(Char::isDigit) }.toSet()
                val ranked = playlists.map { p ->
                    p to com.durus.app.data.search.TextNorm.tokens(p.name)
                        .map(com.durus.app.data.search.TextNorm::stem).count { it in words }
                }.sortedByDescending { it.second }
                val candidates = ranked.filter { it.second > 0 }.take(6).map { it.first }
                    .ifEmpty { ranked.take(3).map { it.first } }
                candidates.firstOrNull { newPipe.playlistContains(it.url, item.videoId) }
            }
            kv.put(cacheKey, PlaylistMemory.write(found?.url, found?.name, System.currentTimeMillis()))
            found
        }

    /** The scholar speaking in a video: the channel's scholar, or the one named in the title. */
    fun scholarOf(v: Video, channel: Channel?): String? {
        // Never guess: a wrong name would teach people the wrong voice.
        val title = com.durus.app.data.search.TextNorm.normalize(v.title)
        val named = (channel?.scholars.orEmpty() + listOfNotNull(channel?.dedicatedTo)).distinct().firstOrNull { name ->
            scholarNames(name).any { it.length >= 6 && title.contains(com.durus.app.data.search.TextNorm.normalize(it)) }
        }
        if (named != null) return named
        return if (channel != null && channel.official && !channel.isHaramImam) channel.dedicatedTo else null
    }

    /** All spellings of a scholar's name (set by AppGraph). */
    var scholarNames: (String) -> List<String> = { listOf(it) }

    /** Picture of a channel (cached forever once fetched). */
    suspend fun avatarOf(channel: Channel): String? = withContext(Dispatchers.IO) {
        channel.avatar ?: channelDao.get(channel.url)?.avatar ?: runCatching {
            newPipe.channelHeader(channel.url).also { rememberHeader(channel, it) }.avatar
        }.getOrNull()
    }

    /** The whitelisted channel of a video, if known. */
    fun channelOf(item: com.durus.app.data.model.QueueItem): Channel? =
        _channels.value.firstOrNull { item.channelId.isNotEmpty() && it.id == item.channelId }
            ?: _channels.value.firstOrNull { it.name == item.channelName }

    /** Official channels first, then the ones with the most videos. */
    private val byImportance = compareByDescending<Channel> { it.official }.thenByDescending { it.videoCount }

    /** Channels dedicated to a scholar first, then channels where he also appears. */
    fun channelsOf(scholar: String): List<Channel> {
        val all = _channels.value
        val dedicated = all.filter { it.scholarGroup == scholar }.sortedWith(byImportance)
        val appears = all.filter { it.scholarGroup != scholar && scholar in it.scholars }.sortedWith(byImportance)
        return if (dedicated.isEmpty() && appears.isEmpty()) all.filter { it.scholarGroup == null }.sortedWith(byImportance)
        else dedicated + appears
    }

    /** "Quran and recitations", "Several scholars": a group of channels, not a person (no "Shaykh", no biography). */
    fun isGroup(name: String) = name == quranLabel || name == severalScholarsLabel

    /** The channel that represents a home row (for its picture). */
    fun mainChannel(row: Row): Channel = row.channels.sortedWith(byImportance).first()

    /** [recitations]: true = only recitations (Quran part), false = only lessons (everything else). */
    fun topicVideos(keywords: List<String>, recitations: Boolean = false): List<Video> =
        videoDao.matchingAny(keywords).filter { !it.isShort && isRecitation(it) == recitations }

    /**
     * Channels of Quran recitation (Haram imams, "Quran / recitation" channels): only in the Quran part,
     * never mixed with lessons (subjects, universes, feed, suggestions).
     */
    val recitationIds: Set<String>
        get() {
            val words = listOf("قرآن", "القرآن", "تلاوة", "تلاوات", "quran", "coran", "recitation", "récitation")
            return _channels.value.filter { c -> c.isHaramImam || words.any { c.name.lowercase().contains(it) } }
                .mapNotNull { it.id }.toSet()
        }

    /**
     * Is this video a recitation? Decided by its title first (a channel of an imam can also post a
     * lesson, and a lesson channel can post a recitation), then by its channel.
     */
    fun isRecitation(v: Video): Boolean {
        val t = v.title.lowercase()
        if (Words.LESSON_WORDS.any { it in t }) return false
        if (Words.RECITATION_WORDS.any { it in t }) return true
        return v.channelId in recitationIds
    }

    private object Words {
        val LESSON_WORDS = listOf("شرح", "درس", "دروس", "محاضرة", "خطبة", "كتاب", "فتوى", "فتاوى", "مجلس", "لقاء", "تفسير",
            "سؤال", "حكم", "lesson", "lecture", "explanation", "khutba", "sermon", "cours")
        val RECITATION_WORDS = listOf("تلاوة", "تلاوات", "سورة", "سوره", "ما تيسر", "صلاة التراويح", "صلاة الفجر", "صلاة العشاء",
            "صلاة المغرب", "صلاة القيام", "quran recitation", "recitation", "récitation", "surah", "sourate")
    }

    /** Newest lessons of one channel (for "your channels" rows on Home). */
    fun channelLatest(channelId: String, limit: Int): List<Video> = videoDao.latest(limit, listOf(channelId))

    /** Pool for the endless feed of Home: recent lessons of all scholars (no recitation channels). */
    fun feedVideos(limit: Int = 600): List<Video> =
        videoDao.latest(limit, _channels.value.mapNotNull { it.id }).filter { !isRecitation(it) }

    fun shorts(limit: Int = 300): List<Video> = videoDao.latestShorts(limit, _channels.value.mapNotNull { it.id })

    /**
     * Fetches the Shorts tab of the channels that matter most (subscriptions, then the most active),
     * at most every 12 hours per channel. Returns how many new clips were found.
     */
    suspend fun fetchShorts(subscribed: Set<String>, maxChannels: Int = 40): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val order = _channels.value.filter { it.id != null }
            .sortedWith(compareByDescending<Channel> { it.url in subscribed }.thenByDescending { it.active }
                .thenByDescending { it.videoCount })
            .filter { now - (kv.get("shorts:${it.id}")?.toLongOrNull() ?: 0L) > 12 * 3600_000L }
            .take(maxChannels)
        val limit = Semaphore(4)
        coroutineScope {
            order.map { ch ->
                async {
                    limit.withPermit {
                        runCatching {
                            val n = videoDao.upsert(newPipe.channelShorts(ch).asReversed()) // newest saved last: first in the list
                            kv.put("shorts:${ch.id}", now.toString())
                            n
                        }.getOrDefault(0)
                    }
                }
            }.awaitAll().sum()
        }
    }

    fun subscriptionVideos(channelUrls: Set<String>, limit: Int = 40): List<Video> =
        videoDao.latest(limit, _channels.value.filter { it.url in channelUrls }.mapNotNull { it.id })

    private val avatarTried = java.util.Collections.synchronizedSet(HashSet<String>())

    /** Fetches missing channel pictures (once per channel, cached forever). */
    suspend fun ensureAvatars(list: List<Channel>) = withContext(Dispatchers.IO) {
        val missing = list.filter { it.avatar == null && avatarTried.add(it.url) }
        val limit = Semaphore(3)
        coroutineScope {
            missing.map { ch ->
                async { limit.withPermit { runCatching { rememberHeader(ch, newPipe.channelHeader(ch.url)) } } }
            }.awaitAll()
        }
    }

    @Volatile private var index: com.durus.app.data.search.SearchIndex? = null

    /** Search only within the channels of the list (built once, rebuilt after each refresh). */
    fun search(text: String): List<Video> {
        if (text.isBlank()) return emptyList()
        val idx = index ?: com.durus.app.data.search.SearchIndex(
            videoDao.latest(20_000, _channels.value.mapNotNull { it.id })
        ).also { index = it }
        return idx.search(text)
    }

    // ---- search history (only searches that found something) ----
    fun searchHistory(): List<String> =
        kv.get("search_history")?.let { org.json.JSONArray(it) }?.let { a -> (0 until a.length()).map { a.getString(it) } }
            .orEmpty()

    fun addToHistory(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        kv.update("search_history") {
            org.json.JSONArray((listOf(q) + searchHistory().filter { !it.equals(q, ignoreCase = true) }).take(15)).toString()
        }
    }

    fun removeFromHistory(query: String) {
        kv.update("search_history") { org.json.JSONArray(searchHistory().filter { it != query }).toString() }
    }

    /** Called when a channel page is opened: remembers its avatar for the lists. */
    fun rememberHeader(channel: Channel, header: NewPipeSource.ChannelHeader) {
        channelDao.put(channel.url, ChannelDao.Row(channel.id ?: header.id, header.name, header.avatar))
        if (header.avatar != null) {
            _channels.value = _channels.value.map { if (it.url == channel.url) it.copy(avatar = header.avatar) else it }
        }
    }

    companion object {
        private const val OPEN_MS = 15_000L
        private const val DAY_MS = 24L * 3600 * 1000
        private const val WEEK_MS = 7L * 24 * 3600 * 1000
        private const val FRESH_MS = 10L * 60 * 1000
        private const val SECOND_CHANCE_MS = 5_000L
        private val CHANNEL_ID = Regex("""/channel/(UC[A-Za-z0-9_-]{22})""")
    }
}
