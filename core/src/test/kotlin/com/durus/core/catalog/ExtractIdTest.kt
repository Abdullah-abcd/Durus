package com.durus.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExtractIdTest {
    private val id = ExtractId("arabe-1", 1, "a-_aaaaaaaa", 89, 152)

    @Test fun `written, then read again`() {
        assertEquals("x:arabe-1:1:a-_aaaaaaaa:89:152", id.toString())
        assertEquals(id, ExtractId.of(id.toString())); assertEquals(63, id.seconds)
    }

    @Test fun `the id of a lesson is not an extract`() {
        assertNull(ExtractId.of("aaaaaaaaaaa")); assertEquals("aaaaaaaaaaa", ExtractId.videoOf("aaaaaaaaaaa")); assertEquals("a-_aaaaaaaa", ExtractId.videoOf(id.toString()))
    }

    @Test fun `badly written or backwards is nothing`() {
        for (s in listOf("x:", "x:c:1:short:1:2", "x:c:1:aaaaaaaaaaa:9:9", "x:c:1:aaaaaaaaaaa:9:3", "x:c:-1:aaaaaaaaaaa:1:3", "x:c:1:aaaaaaaaaaa:1:3:4", "x:a:b:1:aaaaaaaaaaa:1:3")) assertNull(s, ExtractId.of(s))
    }
}
