package com.durus.testing

import kotlin.random.Random

/**
 * Databases as the app before the rebuild left them on phones: `durus.db` versions 1 to 6. The statements are those of its
 * `migrate()`, frozen here: the real class disappears at step B8, the files on the phones do not.
 */
object LegacyDatabase {
    /** Runs one SQL statement with its values. */
    fun interface Sql { fun run(sql: String, vararg args: Any?) }

    const val LAST = 6

    /** What `migrate()` runs to go from [from] (0: new file) to [to]. */
    fun migrate(sql: Sql, from: Int, to: Int) {
        fun step(version: Int, vararg statements: String) { if (from < version && version <= to) statements.forEach { sql.run(it) } }
        step(
            1,
            "CREATE TABLE channels (url TEXT PRIMARY KEY, id TEXT, name TEXT, avatar TEXT)",
            "CREATE TABLE videos (id TEXT PRIMARY KEY, title TEXT, channel_id TEXT, channel_name TEXT, published INTEGER, duration INTEGER)",
            "CREATE INDEX videos_channel ON videos(channel_id, published)",
            "CREATE TABLE progress (video_id TEXT PRIMARY KEY, position INTEGER, duration INTEGER, updated INTEGER)",
            "CREATE TABLE contexts (key TEXT PRIMARY KEY, title TEXT, items TEXT, idx INTEGER, position INTEGER, duration INTEGER, updated INTEGER, finished INTEGER)",
            "CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT)",
        )
        step(
            2,
            "CREATE TABLE favorites (key TEXT PRIMARY KEY, kind TEXT, title TEXT, subtitle TEXT, thumbnail TEXT, ref TEXT, count INTEGER, added INTEGER)",
            "CREATE INDEX videos_published ON videos(published)",
        )
        step(3, "ALTER TABLE videos ADD COLUMN short INTEGER NOT NULL DEFAULT 0")
        step(
            4,
            "CREATE TABLE downloads (video_id TEXT PRIMARY KEY, title TEXT, channel_id TEXT, channel_name TEXT, scholar TEXT, duration INTEGER, " +
                "published INTEGER, audio TEXT, thumb TEXT, subs TEXT, size INTEGER, done INTEGER, total INTEGER, status TEXT, added INTEGER)",
        )
        step(5, "CREATE TABLE IF NOT EXISTS translations (lang TEXT, src TEXT, dst TEXT, PRIMARY KEY (lang, src))")
        step(
            6,
            "ALTER TABLE downloads ADD COLUMN collection TEXT",
            "ALTER TABLE downloads ADD COLUMN collection_title TEXT",
            "ALTER TABLE downloads ADD COLUMN position INTEGER NOT NULL DEFAULT 0",
        )
    }

    data class Lesson(val id: String, val title: String, val channelId: String, val channel: String, val seconds: Long, val published: Long)
    data class Place(val positionMs: Long, val durationMs: Long, val updated: Long)
    data class OldContext(val key: String, val title: String, val lessons: List<Lesson>, val index: Int, val place: Place, val finished: Boolean)
    data class Fav(val key: String, val kind: String, val title: String, val subtitle: String, val ref: String, val count: Long, val added: Long)
    data class Down(
        val lesson: Lesson, val audio: String?, val status: String, val failures: Int, val done: Long, val total: Long, val added: Long,
        val collection: String?, val position: Int,
    )

    /** What one person did, before it is written in a version of the database. */
    data class Person(
        val channels: Map<String, String>, val lessons: List<Lesson>, val progress: Map<String, Place>, val contexts: List<OldContext>,
        val favorites: List<Fav>, val downloads: List<Down>, val kv: Map<String, String>,
    )

    const val START = 1_760_000_000_000L // October 2025
    private const val DAY = 86_400_000L

    fun videoId(i: Int) = "vid%08d".format(i)
    fun channelId(i: Int) = "UC%022d".format(i)
    fun channelUrl(i: Int) = "https://www.youtube.com/@savant$i"

    /** A long use of the app: [lessons] lessons seen in 40 lists, months of listening, favourites, downloads, settings. */
    fun person(lessons: Int = 1000, seed: Int = 7): Person {
        val random = Random(seed)
        val all = List(lessons + 200) { i ->
            val c = i % 20
            Lesson(videoId(i), "شرح كتاب التوحيد - الدرس $i « l'unicité » 'n°$i'", channelId(c), "قناة $c", random.nextLong(200, 7200), START - i * DAY / 4)
        }
        var clock = START
        val progress = LinkedHashMap<String, Place>()
        val contexts = ArrayList<OldContext>()
        val perList = lessons / 40
        for (n in 0 until 40) {
            val items = all.subList(n * perList, (n + 1) * perList)
            val index = if (n % 5 == 0) items.lastIndex else random.nextInt(items.size)
            items.take(index).forEach { l -> clock += 61_000; progress[l.id] = Place(l.seconds * 1000, l.seconds * 1000, clock) }
            val current = items[index]
            val finished = n % 5 == 0
            val duration = current.seconds * 1000
            val position = if (finished) duration else random.nextLong(5_000, duration * 8 / 10)
            clock += 61_000
            val place = Place(position, duration, clock)
            // The old player wrote both, the list's own date a little before.
            progress[current.id] = place.copy(updated = clock + 3)
            val key = when (n % 4) { 0 -> "pl:https://www.youtube.com/playlist?list=PL%030d".format(n); 1 -> "ch:" + channelId(n); 2 -> "dl:groupe$n"; else -> "ch:" + channelUrl(n % 20) }
            contexts += OldContext(key, "Liste $n", items, index, place, finished)
        }
        for (i in lessons until lessons + 50) { // single videos
            val l = all[i]
            clock += 61_000
            val place = Place(random.nextLong(5_000, l.seconds * 700), l.seconds * 1000, clock)
            progress[l.id] = place
            contexts += OldContext("v:${l.id}", l.title, listOf(l), 0, place, false)
        }
        contexts += OldContext("shorts", "Clips", all.subList(lessons + 50, lessons + 80), 3, Place(4000, 50_000, clock + 5), false)
        val favorites = List(25) { i -> all[lessons + 100 + i].let { Fav("wl:${it.id}", "WATCH_LATER", it.title, it.channel, it.id, 0, START + i * DAY) } } +
            List(15) { i -> all[i * 3].let { Fav("v:${it.id}", "VIDEO", it.title, it.channel, it.id, 0, START + i * DAY + 1) } } +
            List(12) { i -> Fav("ch:${channelUrl(i)}", "CHANNEL", "قناة $i", "Savant $i", channelUrl(i), 0, START + i * DAY + 2) } +
            List(8) { i -> "https://www.youtube.com/playlist?list=PLsuivie$i".let { Fav("pl:$it", "PLAYLIST", "Playlist $i", "قناة $i", it, 30L + i, START + i * DAY + 3) } }
        val states = listOf("DONE", "DONE", "QUEUED", "FAILED", "DOWNLOADING")
        val downloads = List(30) { i ->
            val state = states[i % 5]
            Down(all[lessons + 130 + i], if (state == "DONE") "content://media/external/downloads/$i" else null, state, i % 3, 1000L * i, 5000L * i, START + i * 1000L, if (i % 2 == 0) "pl:groupe" else null, i)
        }
        val kv = linkedMapOf(
            "audio_only" to "1", "sponsorblock" to "0", "theme" to "DARK", "subtitle_language" to "fr", "speed" to "1.75", "speed_steps" to "1.25,2.0",
            "app_language" to "fr", "title_language" to "", "max_quality" to "480", "clip_end" to "NEXT", "gender" to "FEMALE", "download_folder" to "content://tree/x",
            "search_history" to """["tawhid","الزواج"]""", "pref_scholars" to "Savant 1|Savant 2", "onboarded" to "1", "act_first" to "$START",
            "taste_paused" to "", "a_name_nobody_knows" to "kept", "trial_versions" to "1",
            "pins_series" to """[{"url":"https://www.youtube.com/playlist?list=PLx","name":"Tawhid","thumb":"","count":12,"ch":"c","subject":"book:TAWHID"}]""",
            "plof:abc" to "-1", "hub:x" to "{}", "rss:${channelId(1)}" to "12", "shorts:${channelId(1)}" to "12", "subs_client" to "IOS",
            "clips_seen" to "${videoId(1190)},${videoId(1191)}",
            "signals" to """[{"k":"share","id":"${videoId(5)}","t":"Partagé","c":"قناة","ci":"${channelId(5)}","at":${START + 9}},{"k":"clip","id":"${videoId(1195)}","t":"Clip","c":"","ci":"","at":${START + 10}}]""",
        )
        for (d in 1..28) kv["act:2025-11-%02d".format(d)] = "${d * 60}"
        return Person((0 until 20).associate { channelUrl(it) to channelId(it) }, all, progress, contexts, favorites, downloads, kv)
    }

    /** Writes a person in a database that has just been made at [version]: what that version could not hold is left out. */
    fun fill(sql: Sql, version: Int, p: Person) {
        p.channels.forEach { (url, id) -> sql.run("INSERT INTO channels VALUES(?,?,?,?)", url, id, "قناة", "https://yt3/a.jpg") }
        p.lessons.forEach { sql.run("INSERT INTO videos(id, title, channel_id, channel_name, published, duration) VALUES(?,?,?,?,?,?)", it.id, it.title, it.channelId, it.channel, it.published, it.seconds) }
        p.progress.forEach { (id, x) -> sql.run("INSERT INTO progress VALUES(?,?,?,?)", id, x.positionMs, x.durationMs, x.updated) }
        p.contexts.forEach { c ->
            sql.run("INSERT INTO contexts VALUES(?,?,?,?,?,?,?,?)", c.key, c.title, items(c.lessons), c.index, c.place.positionMs, c.place.durationMs, c.place.updated, if (c.finished) 1 else 0)
        }
        p.kv.forEach { (k, v) -> sql.run("INSERT INTO kv VALUES(?,?)", k, v) }
        if (version >= 2) p.favorites.forEach { sql.run("INSERT INTO favorites VALUES(?,?,?,?,?,?,?,?)", it.key, it.kind, it.title, it.subtitle, "https://i.ytimg.com/x.jpg", it.ref, it.count, it.added) }
        if (version >= 4) p.downloads.forEach { d ->
            sql.run(
                "INSERT INTO downloads(video_id, title, channel_id, channel_name, scholar, duration, published, audio, thumb, subs, size, done, total, status, added) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                d.lesson.id, d.lesson.title, d.lesson.channelId, d.lesson.channel, "Savant", d.lesson.seconds, d.lesson.published, d.audio, d.audio?.plus("-t"), d.audio?.plus("-s"),
                d.failures, d.done, d.total, d.status, d.added,
            )
            if (version >= 6) sql.run("UPDATE downloads SET collection = ?, collection_title = ?, position = ? WHERE video_id = ?", d.collection, d.collection?.let { "Groupe" }, d.position, d.lesson.id)
        }
        if (version >= 5) sql.run("INSERT INTO translations VALUES('fr', 'x', 'y')")
    }

    /** As `QueueItem.toJson` wrote it. */
    fun items(lessons: List<Lesson>) = lessons.joinToString(",", "[", "]") {
        """{"v":"${it.id}","t":"${it.title.replace("\"", "\\\"")}","c":"${it.channel}","d":${it.seconds},"ci":"${it.channelId}","p":${it.published}}"""
    }
}
