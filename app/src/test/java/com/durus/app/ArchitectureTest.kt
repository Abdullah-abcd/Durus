package com.durus.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rules on the source code of all modules (invariant I9 of docs/refonte/ARCHITECTURE.md).
 * A coroutine is cancelled with an exception: `runCatching`, or a `catch` of every error, swallows it, and the
 * cancelled work goes on. Use `outcome("where") { … }`, which lets it through, then `.orReport()` or `.orNull()`.
 */
class ArchitectureTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    private val sources: Map<String, String> = root.listFiles()!!.map { File(it, "src/main") }.filter { it.isDirectory }
        .flatMap { dir -> dir.walk().filter { it.extension == "kt" } }
        .associate { it.relativeTo(root).invariantSeparatorsPath to withoutComments(it.readText()) }

    /** What was there before the rebuild: "path count". A number may only go down; a new file starts at zero. */
    private val allowed: Map<String, Int> = javaClass.getResource("/swallowed-errors.txt")!!.readText().lines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .associate { it.substringBefore(' ') to it.substringAfter(' ').trim().toInt() }

    @Test fun `no new swallowed error in code with coroutines`() {
        val tooMany = sources.mapValues { swallowed(it.value) }
            .filter { (path, n) -> n > (allowed[path] ?: 0) }
            .map { (path, n) -> "$path $n (allowed: ${allowed[path] ?: 0})" }
        assertTrue("Use outcome { } instead of runCatching / catch (e: Exception):\n" + tooMany.joinToString("\n"), tooMany.isEmpty())
    }

    @Test fun `scopes are created in one place, with the common error handler`() {
        val scope = Regex("""\b(CoroutineScope|MainScope)\(|\bGlobalScope\b""")
        val elsewhere = sources.filter { (path, code) -> !path.endsWith("/core/BackgroundErrors.kt") && scope.containsMatchIn(code) }.keys
        assertTrue("Use BackgroundErrors.scope(dispatcher):\n" + elsewhere.joinToString("\n"), elsewhere.isEmpty())
    }

    @Test fun `web clients are made in one place, behind the gate`() {
        val client = Regex("""\bOkHttpClient\(\)|\bOkHttpClient\.Builder\(""")
        val elsewhere = sources.filter { (path, code) -> !path.endsWith("/net/HttpClients.kt") && client.containsMatchIn(code) }.keys
        assertTrue("Use HttpClients:\n" + elsewhere.joinToString("\n"), elsewhere.isEmpty())
    }

    @Test fun `the rule sees what it must see`() {
        assertEquals(1, swallowed("suspend fun a() { runCatching { b() } }"))
        assertEquals(1, swallowed("import kotlinx.coroutines.launch\ntry { b() } catch (e: Exception) { }"))
        assertEquals(1, swallowed("suspend fun a() { try { b() } catch (_: kotlin.Throwable) { } }"))
        assertEquals(0, swallowed("fun a() = runCatching { b() }")) // no coroutine here: nothing to cancel
        assertEquals(0, swallowed("suspend fun a() { try { b() } catch (e: java.io.IOException) { } }"))
        assertEquals(0, swallowed(withoutComments("suspend fun a() = 1 // not runCatching\n/* runCatching */")))
        assertTrue("sources not found", sources.size > 50)
    }

    private fun swallowed(code: String): Int =
        if (!Regex("""\bsuspend\b|kotlinx\.coroutines|\w+Scope\.launch""").containsMatchIn(code)) 0
        else Regex("""\brunCatching\b|\bcatch\s*\(\s*\w+\s*:\s*(\w+\.)*(Exception|Throwable)\s*\)""").findAll(code).count()

    private fun withoutComments(code: String) =
        code.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "").replace(Regex("""(?m)(^|\s)//.*$"""), "")
}
