package com.durus.core.catalog

import com.durus.core.catalog.Fixture.Companion.EXTRA
import com.durus.core.util.Outcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

/** D7 of docs/refonte/ARCHITECTURE.md §9: outside the white list, nothing can be played. */
class CatalogTest {
    private fun open(): Catalog {
        val memory = MemoryCatalog()
        val v = CatalogValidator(Fixture.limits).onServer(Fixture().files(null), null, onChannel = memory::add)
        memory.open(v as Validation.Accepted)
        return Catalog(memory)
    }

    private fun assertRefused(o: Outcome<*>) = assertEquals(Catalog.NOT_ALLOWED, (o as Outcome.Fail).cause.kind)

    @Test fun aListedVideoIsAuthorized() = runTest {
        val v = (open().authorize(videoId(3, 4)) as Outcome.Ok).value
        assertEquals(listOf(videoId(3, 4), channelId(3), "درس 4", 300), listOf(v.videoId, v.channelId, v.title, v.durationSec))
    }

    @Test fun anythingElseIsRefused() = runTest {
        val c = open()
        listOf("dQw4w9WgXcQ", "", " " + videoId(1, 0), videoId(1, 0).uppercase(), "https://youtu.be/" + videoId(1, 0)).forEach { assertRefused(c.authorize(it)) }
    }

    @Test fun anExtraVideoPlaysOnlyInItsCompilation() = runTest {
        val c = open()
        assertRefused(c.authorize(EXTRA))
        val s = (c.authorize("prayer-1", 1) as Outcome.Ok).value
        assertEquals(listOf(EXTRA, 5, 50, "un extrait", 100), listOf(s.videoId, s.startSec, s.endSec, s.title, s.durationSec))
        assertEquals(videoId(1, 0), (c.authorize("prayer-1", 0) as Outcome.Ok).value.videoId)
        assertEquals(channelId(999), s.channelId)
        assertRefused(c.authorize("prayer-1", 2))
        assertRefused(c.authorize("prayer-1", -1))
        assertRefused(c.authorize("autre", 0))
    }

    @Test fun aVideoWhoseChannelLeftTheListIsRefused() = runTest {
        val source = object : CatalogSource {
            override suspend fun channel(id: String): Channel? = null
            override suspend fun video(id: String) = Video(id, channelId(1), "restée en base")
            override suspend fun compilation(id: String): Compilation? = null
            override suspend fun extraVideo(id: String): Video? = null
        }
        assertRefused(Catalog(source).authorize(videoId(1, 0)))
    }

    @Test fun nothingBeforeValidation() = runTest {
        val memory = MemoryCatalog().apply { add(channelId(1), listOf(Video(videoId(1, 0), channelId(1), "x"))) }
        assertRefused(Catalog(memory).authorize(videoId(1, 0)))
    }

    /** I6: a refused version leaves no trace, even in memory. */
    @Test fun aRefusedVersionAddsNothing() = runTest {
        val memory = MemoryCatalog()
        val validator = CatalogValidator(Fixture.limits)
        memory.open(validator.onServer(Fixture().files(null), null, onChannel = memory::add) as Validation.Accepted)
        fun intruder(f: ChannelFile) = f.copy(videos = f.videos + Video("intruse_000", title = "x"))
        val refused = validator.onServer(Fixture(version = 20261225, editChannel = ::intruder).files(null), null, onChannel = memory::add)
        assertTrue(refused is Validation.Refused)
        assertRefused(Catalog(memory).authorize("intruse_000"))
        memory.undo()
        memory.open(validator.onServer(Fixture(version = 20261226, videosPerChannel = 9).files(null), null, onChannel = memory::add) as Validation.Accepted)
        assertRefused(Catalog(memory).authorize("intruse_000"))
        assertRefused(Catalog(memory).authorize(videoId(3, 9)))
        assertTrue(Catalog(memory).authorize(videoId(3, 8)) is Outcome.Ok)
    }

    /** Kotlin cannot limit a constructor to a package: sealed interfaces with classes private to their file do better. */
    @Test fun permissionsCannotBeMadeElsewhere() {
        listOf(AuthorizedVideo::class.java, AuthorizedSegment::class.java, Validation.Accepted::class.java).forEach { type ->
            assertTrue(type.isInterface && type.isSealed)
            type.permittedSubclasses.forEach { assertTrue("$it is visible", !Modifier.isPublic(it.modifiers)) }
        }
    }
}
