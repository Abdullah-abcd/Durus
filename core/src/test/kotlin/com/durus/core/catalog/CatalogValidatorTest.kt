package com.durus.core.catalog

import com.durus.core.catalog.Fixture.Companion.EXTRA
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** D5 of docs/refonte/ARCHITECTURE.md §9: a bad catalogue is refused, so the previous one stays. */
class CatalogValidatorTest {
    private val validator = CatalogValidator(Fixture.limits)

    private fun phone(files: MemoryFiles, previous: Manifest? = null, app: Int = 90) = validator.onPhone(files, previous, keys.public, app)
    private fun server(f: Fixture, previous: Manifest? = null) = validator.onServer(f.files(null), previous)

    private fun assertRefused(code: String, v: Validation, detail: String = "") {
        assertTrue("accepted instead of $code", v is Validation.Refused)
        val problems = (v as Validation.Refused).problems
        assertTrue("$code expected: $problems", problems.any { it.code == code && detail in it.detail })
    }

    private fun assertAccepted(v: Validation): Validation.Accepted {
        assertTrue((v as? Validation.Refused)?.problems.toString(), v is Validation.Accepted)
        return v as Validation.Accepted
    }

    @Test fun aGoodCatalogueIsAccepted() {
        val seen = HashMap<String, Int>()
        val v = validator.onPhone(Fixture().files(), Fixture(version = 20261223).manifest(), keys.public, 90) { c, videos ->
            seen[c] = videos.size
            assertTrue(videos.all { it.channel == c })
        }
        assertEquals(emptyList<String>(), assertAccepted(v).missing)
        assertEquals((1..10).associate { channelId(it) to 10 }, seen)
        assertAccepted(server(Fixture()))
    }

    // ---- the five cases of D5 ----

    @Test fun anEmptyCatalogue() {
        assertRefused("too_few", server(Fixture(channels = 0, compilations = null)))
        assertRefused("too_few", server(Fixture(videosPerChannel = 0, compilations = null)))
        assertRefused("too_few", CatalogValidator().onServer(Fixture(channels = 199).files(null), null))
    }

    @Test fun oneFifthOfTheChannelsMayGoButNoMore() {
        val before = Fixture(version = 1, channels = 100).manifest()
        // With "removed" and full channels, only the number of channels is in question.
        fun after(n: Int) = Fixture(version = 2, channels = n, videosPerChannel = 1000 / n + 1, removed = (n + 1..100).map { RemovedChannel(channelId(it)) })
        assertRefused("drop", server(after(79), before), "channels: 100 → 79")
        assertAccepted(server(after(80), before))
    }

    @Test fun badSignature() {
        assertRefused("signature", phone(Fixture().files(otherKeys)))
        assertRefused("signature", phone(Fixture().files(null)))
        assertRefused("signature", phone(Fixture().files().apply { content["manifest.sig"] = "pas du base64 !".toByteArray() }))
        assertRefused("signature", phone(Fixture().files().apply { content["manifest.sig"] = ByteArray(0) }))
        val changed = Fixture().files().apply { content["manifest.json"] = content.getValue("manifest.json") + ' '.code.toByte() }
        assertRefused("signature", phone(changed))
        assertEquals("nothing else is opened", listOf("manifest.json", "manifest.sig"), changed.opened)
    }

    @Test fun badHash() {
        listOf("common", "scholars", "books", "compilations", "words", "ch/", "s/").forEach { prefix ->
            val files = Fixture().files()
            val path = files.find(prefix)
            files.content[path] = files.content.getValue(path).also { it[it.size / 2] = (it[it.size / 2] + 1).toByte() }
            assertRefused("hash", phone(files), path)
        }
    }

    @Test fun oldManifest() {
        val now = Fixture(version = 20261224).manifest()
        assertRefused("old_version", phone(Fixture(version = 20261223).files(), now))
        assertRefused("old_version", phone(Fixture(version = 20261224).files(), now))
    }

    // ---- other drops ----

    @Test fun videosAndScholarsMayLoseATenth() {
        val before = Fixture(version = 1, scholars = 10).manifest()
        assertAccepted(server(Fixture(version = 2, scholars = 9, videosPerChannel = 9), before))
        assertRefused("drop", server(Fixture(version = 2, scholars = 8), before), "scholars")
        assertRefused("drop", server(Fixture(version = 2, perChannel = (1..6).associateWith { 8 }), before), "videos")
    }

    @Test fun aChannelThatEmptiesIsRefusedUnlessAnnounced() {
        val before = Fixture(version = 1, channels = 20).manifest()
        assertAccepted(server(Fixture(version = 2, channels = 20, perChannel = mapOf(5 to 8)), before))
        assertRefused("drop", server(Fixture(version = 2, channels = 20, perChannel = mapOf(5 to 7)), before), channelId(5))
        assertRefused("drop", server(Fixture(version = 2, channels = 19), before), channelId(20))
        assertAccepted(server(Fixture(version = 2, channels = 19, removed = listOf(RemovedChannel(channelId(20), "homonyme"))), before))
    }

    /** §5.3: "a channel's file ≥ 80 % of its n unless it is in `removed`": such a channel is shorter and still there. */
    @Test fun aChannelMayAnnounceThatItLostVideos() {
        val before = Fixture(version = 1, channels = 20).manifest()
        val after = Fixture(version = 2, channels = 20, perChannel = mapOf(5 to 3))
        assertRefused("drop", server(after, before), channelId(5))
        assertAccepted(server(after.copy(removed = listOf(RemovedChannel(channelId(5), "videos deleted on YouTube"))), before))
    }

    @Test fun aDeniedChannelCannotStay() {
        val denying = CatalogValidator(Fixture.limits.copy(denied = setOf(channelId(3))))
        assertRefused("outside_list", denying.onServer(Fixture().files(null), null), channelId(3))
        assertAccepted(CatalogValidator(Fixture.limits.copy(denied = setOf(channelId(77)))).onServer(Fixture().files(null), null))
    }

    // ---- format and references ----

    @Test fun newerFormatOrTooOldApp() {
        assertRefused("schema", server(Fixture(editManifest = { it.copy(schema = 2) })))
        assertRefused("schema", server(Fixture(editCommon = { it.copy(schema = 2) })))
        assertRefused("app_too_old", phone(Fixture(minApp = 91).files(), app = 90))
    }

    @Test fun brokenFiles() {
        fun with(bytes: ByteArray) = Fixture().files(null).let { f ->
            val sha = Integrity.sha256(bytes)
            val path = "common.${sha.take(8)}.json.gz"
            f.content[path] = bytes
            val m = CatalogJson.format.decodeFromString(Manifest.serializer(), f.content.getValue("manifest.json").decodeToString())
            f.content["manifest.json"] = CatalogJson.format.encodeToString(Manifest.serializer(), m.copy(files = m.files.copy(common = FileRef(path, sha, bytes.size.toLong())))).toByteArray()
            validator.onServer(f, null)
        }
        assertRefused("format", with("pas du gzip".toByteArray()))
        assertRefused("format", with(gzip("{\"schema\":1".toByteArray())))
        assertRefused("format", with(gzip("{\"schema\":1}".toByteArray())))
        assertRefused("format", with(gzip(byteArrayOf(0x22, 0xC3.toByte(), 0x28, 0x22))))
        assertRefused("too_big", with(gzip(ByteArray(65 * 1024 * 1024))), "unpacked")
        assertRefused("too_big", with(ByteArray(2 * 1024 * 1024 + 1)))
        assertRefused("format", validator.onServer(MemoryFiles(mutableMapOf("manifest.json" to "[]".toByteArray())), null))
        assertRefused("missing", validator.onServer(MemoryFiles(), null))
    }

    @Test fun aPathCannotLeaveTheFolder() {
        listOf("../../data/user.db", "/etc/passwd", "ch/../../x.00000000.json.gz").forEach { path ->
            val f = Fixture(editManifest = { it.copy(files = it.files.copy(common = it.files.common.copy(path = path))) }).files(null)
            assertRefused("format", validator.onServer(f, null), path)
            assertFalse(path in f.opened)
        }
    }

    @Test fun referencesMustExist() {
        fun common(edit: (CommonFile) -> CommonFile) = server(Fixture(editCommon = edit))
        assertRefused("reference", common { it.copy(welcome = "absent_vid0") }, "welcome")
        assertRefused("reference", common { it.copy(picks = mapOf("nope" to emptyList())) }, "nope")
        assertRefused("reference", common { it.copy(picks = mapOf("aqida" to listOf("absent_vid0"))) }, "absent_vid0")
        assertRefused("reference", common { c -> c.copy(channels = c.channels.map { it.copy(scholar = "S999") }) }, "S999")
        assertRefused("reference", common { c -> c.copy(channels = c.channels.drop(1)) }, "channel")
        assertRefused("reference", common { c -> c.copy(series = c.series.map { it.copy(items = listOf(videoId(2, 0))) }) }, "in its channel")
        assertRefused("reference", common { c -> c.copy(videos = c.videos.map { it.copy(channel = channelId(77)) }) }, channelId(77))
        assertRefused("reference", server(Fixture(editChannel = { f -> f.copy(videos = f.videos.map { it.copy(book = "inconnu") }) })), "inconnu")
        assertRefused("duplicate", server(Fixture(editChannel = { f -> f.copy(videos = f.videos.drop(1) + f.videos.last()) })))
        assertRefused("format", server(Fixture(editChannel = { f -> f.copy(videos = f.videos.map { it.copy(id = it.id + "x") }) })))
        assertRefused("count", server(Fixture(editChannel = { f -> f.copy(videos = f.videos.drop(1)) })))
    }

    @Test fun compilations() {
        val good = Fixture().compilations!!
        fun with(edit: (CompilationsFile) -> CompilationsFile) = server(Fixture(compilations = edit(good)))
        fun segment(s: Segment) = with { f -> f.copy(compilations = f.compilations.map { it.copy(segments = it.segments + s) }) }
        assertRefused("segment", segment(Segment(videoId(1, 0), 60, 60)))
        assertRefused("segment", segment(Segment(videoId(1, 0), -1, 60)))
        assertRefused("segment", segment(Segment(videoId(1, 0), 10, 301)), "lasts 300")
        assertRefused("segment", segment(Segment(EXTRA, 10, 101)), "lasts 100")
        assertAccepted(segment(Segment(videoId(1, 0), 10, 300)))
        assertRefused("reference", segment(Segment("horsliste00", 1, 2)), "horsliste00")
        assertRefused("outside_list", with { f -> f.copy(extraVideos = f.extraVideos + Video("jamais_vue0", channelId(999), title = "x")) }, "jamais_vue0")
        assertRefused("format", with { f -> f.copy(extraVideos = f.extraVideos.map { it.copy(channel = null) }) }, EXTRA)
        val removed = Fixture(removed = listOf(RemovedChannel(channelId(999))))
        assertRefused("removed", server(removed), EXTRA)
        assertAccepted(phone(removed.files()))
    }

    @Test fun extractsThatFollowEachOtherStayTogether() {
        val prepared = CatalogJson.format.decodeFromString(PreparedCompilations.serializer(), javaClass.getResource("/compilations-app.json")!!.readText())
        val blocks = prepared.items.associate { it.id to it.blocks }
        assertEquals(listOf(0..1, 2..2, 3..3, 4..4, 5..5), blocks["arabe-1"])
        assertEquals("a reviewed order, not the one of the lesson", 7, blocks["arabe-2"]!!.size)
        assertEquals(listOf(0..1, 2..2), blocks["arabe-3"])
        assertEquals("one second apart", listOf(0..0, 1..2), blocks["jeune-1"])
        fun of(vararg s: Segment) = Compilation("x", subject = "x", segments = s.toList()).blocks
        assertEquals(listOf(0..2), of(Segment("a", 0, 5), Segment("a", 5, 9), Segment("a", 9, 12)))
        assertEquals("another video, a hole, an overlap", listOf(0..0, 1..1, 2..2, 3..3), of(Segment("a", 0, 5), Segment("b", 5, 9), Segment("b", 11, 20), Segment("b", 19, 30)))
        assertTrue(of().isEmpty())
    }

    @Test fun theServerRefusesWhatAPhoneCannotSee() {
        fun twice(f: ChannelFile) = if (f.channel == channelId(4)) f.copy(videos = f.videos.dropLast(1) + Video(videoId(3, 3), title = "x")) else f
        assertRefused("duplicate", server(Fixture(editChannel = ::twice)), videoId(3, 3))
        assertRefused("reference", server(Fixture(editChannel = { f -> f.copy(videos = f.videos.map { it.copy(duplicateGroup = "absent_vid0") }) })), "absent_vid0")
        assertAccepted(server(Fixture(editChannel = { f -> f.copy(videos = f.videos.map { it.copy(duplicateGroup = videoId(1, 1)) }) })))
        assertRefused("reference", server(Fixture(editCommon = { c -> c.copy(videos = c.videos.map { it.copy(channel = channelId(2)) }) })), "it is in")
        assertRefused("count", server(Fixture(editCommon = { c -> c.copy(channels = c.channels.map { it.copy(n = 11) }) })), "11 videos")
        assertRefused("format", server(Fixture(editManifest = { it.copy(generatedAt = "hier") })), "hier")
    }

    /** A misspelt field stops the publication; a newer field does not stop an older phone. */
    @Test fun unknownFieldsStopTheServerNotThePhone() {
        val files = Fixture().files().apply {
            content["manifest.json"] = content.getValue("manifest.json").decodeToString().replaceFirst("{", "{\"nouveau\":1,").toByteArray()
            sign(keys)
        }
        assertAccepted(phone(files))
        assertRefused("format", validator.onServer(files, null), "nouveau")
    }

    @Test fun theTwoFormsOfScholarIds() {
        fun manifest(id: String) = Fixture(editManifest = { m -> m.copy(files = m.files.copy(scholar = m.files.scholar.mapKeys { id })) })
        assertRefused("format", server(manifest("X001")), "X001")
        val v = server(manifest("D3f09a1c"))
        assertTrue("only the reference is wrong", (v as Validation.Refused).problems.none { it.code == "format" && it.detail == "scholar D3f09a1c" })
    }

    @Test fun anExtraVideoIsNowhereElse() {
        assertRefused("outside_list", server(Fixture(editCommon = { it.copy(picks = mapOf("aqida" to listOf(EXTRA))) })))
        assertRefused("outside_list", server(Fixture(editCommon = { it.copy(welcome = EXTRA) })))
        assertRefused("outside_list", server(Fixture(editChannel = { f -> f.copy(videos = f.videos.dropLast(1) + Video(EXTRA, title = "x")) })))
    }

    @Test fun meaningsNeedALicence() {
        val w = Fixture().words!!
        assertRefused("licence", server(Fixture(words = w.copy(licence = null))))
        assertAccepted(server(Fixture(words = w.copy(licence = null, senses = emptyList(), lemmas = listOf(Lemma("علم", st = "none"))))))
    }

    // ---- phone on mobile data ----

    @Test fun aPhoneMayHaveOnlyAPartOfTheFiles() {
        val files = Fixture().files()
        files.content.keys.removeAll { it.startsWith("ch/") || it.startsWith("s/") || it.startsWith("words") }
        assertEquals(12, assertAccepted(phone(files)).missing.size)
        assertRefused("missing", validator.onServer(files, null))
        listOf("common", "scholars", "books").forEach { name ->
            val f = Fixture().files()
            f.content.remove(f.find(name))
            assertRefused("missing", phone(f), name)
        }
    }

    // ---- reading ----

    @Test fun unknownFieldsAreIgnoredAndAbsentOnesStayUnconfirmed() {
        val s = CatalogJson.format.decodeFromString(Scholar.serializer(), """{"id":"S001","name_fr":"X","futur":{"a":1},"photo":{"url":"https://x/y.jpg"},"level":"en_cours"}""")
        assertEquals(null, s.birth)
        assertEquals("no licence, no photo", null, s.shownPhoto)
        assertFalse(s.verified)
        val page = CatalogJson.format.decodeFromString(ScholarFile.serializer(), """{"schema":1,"id":"S001","proofs":[{"quote_ar":"أ"},{"quote_ar":"ب","checked":true}]}""")
        assertEquals(listOf("ب"), page.shownProofs.map { it.quoteAr })
    }

    /** The example of ARCHITECTURE.md §5.2, as written there. */
    @Test fun theDocumentedVideoIsRead() {
        val v = CatalogJson.format.decodeFromString(
            Video.serializer(),
            """{"id":"AAAAAAAAAAA","c":"UC1","t":"شرح كتاب التوحيد 12","tf":"…","d":3120,"p":1766534400,"k":"c","v":"V","b":"tawhid","n":12,"s":["aqida"],"l":1,"g":"a1B2c3D4e5F","tr":["fr"],"h":0,"r":3}""",
        )
        assertEquals(VideoKind.LESSON, v.kind)
        assertEquals(listOf("tawhid", 12, 3120, 1766534400L), listOf(v.book, v.lesson, v.duration, v.published))
        val mine = TitleClassifier.classify(v.title)
        assertEquals(listOf(v.book, v.lesson, v.subjects), listOf(mine.book?.id, mine.lesson, mine.subjects))
    }

    /** The reviewed compilations, exactly as they are prepared. */
    @Test fun preparedCompilationsBecomeAPublishableFile() {
        val prepared = CatalogJson.format.decodeFromString(PreparedCompilations.serializer(), javaClass.getResource("/compilations-app.json")!!.readText())
        assertEquals(6, prepared.items.size)
        val segments = prepared.items.flatMap { it.segments }
        assertEquals(29, segments.size)
        val details = segments.map { it.v }.distinct().map { Video(it, title = "?") }
        val subjects = { c: CommonFile -> c.copy(subjects = Subjects.ids.map { Subject(it, it, it, it) }) }
        val file = prepared.toFile(details)
        assertEquals(setOf("arabic", "prayer", "fasting"), file.compilations.map { it.subject }.toSet())
        assertAccepted(server(Fixture(compilations = file, editCommon = subjects)))
        assertRefused("reference", server(Fixture(compilations = prepared.toFile(emptyList()), editCommon = subjects)))
        assertEquals(segments.map { it.v }.toSet(), prepared.outside(emptySet()))
    }
}
