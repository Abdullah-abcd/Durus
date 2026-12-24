package com.durus.core.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream

class CliTest {
    @get:Rule val folder = TemporaryFolder()

    private fun run(vararg args: String): Pair<Int, String> {
        val out = ByteArrayOutputStream()
        val code = Cli(PrintStream(out, true, "UTF-8")).run(args.toList())
        return code to out.toString("UTF-8")
    }

    private fun write(files: MemoryFiles, name: String): String {
        val dir = folder.newFolder(name)
        files.content.forEach { (path, bytes) -> File(dir, path).apply { parentFile.mkdirs() }.writeBytes(bytes) }
        return dir.path
    }

    @Test fun validate() {
        val dir = write(Fixture().files(null), "good")
        val (code, text) = run("validate", dir, "--min-channels", "5")
        assertEquals(text, 0, code)
        assertTrue(text, "OK version 20261224: 10 channels, 100 videos" in text && "signature: NOT checked" in text)

        assertEquals("the default minimum is 200", 1, run("validate", dir).first)
        val (again, why) = run("validate", dir, "--min-channels", "5", "--previous", "$dir/manifest.json")
        assertEquals(1, again)
        assertTrue(why, "old_version" in why)
    }

    @Test fun rulesOfTheServer() {
        val dir = write(Fixture().files(null), "rules")
        fun rules(json: String) = folder.newFile().apply { writeText(json) }.path
        assertEquals(0, run("validate", dir, "--rules", rules("""{"scholar_levels_shown":null,"channel_deny":[],"min_channels":5,"max_drop":0.2,"welcome":null}""")).first)
        assertEquals(1, run("validate", dir, "--rules", rules("""{"min_channels":11}""")).first)
        assertEquals("an option wins", 0, run("validate", dir, "--rules", rules("""{"min_channels":11}"""), "--min-channels", "5").first)
        val (code, why) = run("validate", dir, "--rules", rules("""{"min_channels":5,"channel_deny":["${channelId(2)}"]}"""))
        assertEquals(1, code)
        assertTrue(why, "outside_list" in why)
        listOf("[]", """{"max_drop":3}""", "").forEach { assertEquals(it, 2, run("validate", dir, "--rules", rules(it)).first) }
    }

    @Test fun aDropAnnouncedByHand() {
        val old = Fixture(version = 1, channels = 50)
        val previous = write(old.files(null), "old") + "/manifest.json"
        val dir = write(Fixture(version = 2, channels = 30, removed = (31..50).map { RemovedChannel(channelId(it)) }).after(old).announced().files(null), "new")
        fun check(vararg more: String) = run("validate", dir, "--min-channels", "5", "--previous", previous, *more)
        assertEquals(0, check("--drop-to", "30").first)
        assertEquals(1, check().first)
        assertEquals(1, check("--drop-to", "31").first)
        listOf("0", "-3", "x", "").forEach { assertEquals(it, 2, check("--drop-to", it).first) }
    }

    @Test fun norm() {
        val file = folder.newFile().apply { writeText("(الـــدرس ٢٣)\n\n") }
        assertEquals(0 to "(الدرس 23)\tالدرس 23\n\t\n", run("norm", file.path))
    }

    @Test fun wrongCommands() {
        val dir = folder.root.path
        listOf(listOf(), listOf("x"), listOf("validate"), listOf("validate", "/absent"), listOf("validate", dir, "--previous"), listOf("validate", dir, "--what"),
            listOf("validate", dir, "--max-drop", "2"), listOf("classify"), listOf("classify", dir)).forEach { assertEquals("$it", 2, run(*it.toTypedArray()).first) }
        assertEquals("an empty folder is refused, not a crash", 1, run("validate", dir).first)
    }

    @Test fun classify() {
        val file = folder.newFile().apply { writeText("شرح كتاب التوحيد 12\n\nعبد الرحمن السديس\tتلاوات الشيخ\n") }
        val (code, text) = run("classify", file.path)
        assertEquals(0, code)
        assertEquals(listOf("c\ttawhid\t12\taqida\tشرح كتاب التوحيد 12", "r?\t-\t-\trecitation\tعبد الرحمن السديس"), text.trim().lines())
        assertEquals("""{"t":"شرح كتاب التوحيد 12","k":"c","b":"tawhid","n":12,"s":["aqida"],"sure":true,"r":1}""", run("classify", file.path, "--json").second.lines().first())
    }
}
