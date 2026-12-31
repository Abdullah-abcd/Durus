package com.durus.core.catalog

import com.durus.core.catalog.Validation.Accepted
import com.durus.core.catalog.Validation.Refused
import com.durus.core.text.TextNorm
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.IOException
import java.io.PrintStream
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import kotlin.system.exitProcess

private const val USAGE = """Usage:
  validate <folder> [--previous <manifest.json>] [--cert <certificate.pem>] [--rules <rules.json>] [--min-channels <n>] [--max-drop <0.2>] [--drop-to <n>]
      Checks a catalogue ready to publish. --rules gives min_channels, max_drop, channel_deny and scholar_levels_shown (the options win).
      --drop-to: number of channels after a big drop that is wanted; the manifest must announce it too.
      Without --cert the signature is NOT checked.
      Exit code: 0 accepted, 1 refused, 2 wrong command.
  norm <file>
      One text per line. Prints TextNorm: fold<TAB>normalize. The scripts of catalog/ are compared with it.
  classify <file> [--json]
      One title per line, or "title<TAB>channel name". Prints: kind, book, lesson, subjects, title."""

fun main(args: Array<String>) {
    val out = PrintStream(System.out, true, "UTF-8")
    exitProcess(Cli(out).run(args.toList()))
}

internal class Cli(private val out: PrintStream) {
    private class WrongUse(message: String) : Exception(message)

    fun run(args: List<String>): Int = try {
        when (args.firstOrNull()) {
            "validate" -> validate(args.drop(1))
            "norm" -> norm(args.drop(1))
            "classify" -> classify(args.drop(1))
            else -> throw WrongUse("unknown command")
        }
    } catch (e: WrongUse) {
        out.println("${e.message}\n$USAGE"); 2
    } catch (e: IOException) {
        out.println("cannot read: ${e.message}"); 2
    }

    /** Gradle runs this from `core/`: a path typed from the root of the project is found too. */
    private fun file(path: String): File = listOf(File(path), File("..", path)).firstOrNull { it.exists() } ?: throw WrongUse("$path does not exist")

    /** [flags] take no value, [options] take one. */
    private fun parse(args: List<String>, options: Set<String>, flags: Set<String>): Pair<String, Map<String, String>> {
        val found = HashMap<String, String>()
        val rest = ArrayList<String>()
        val it = args.iterator()
        while (it.hasNext()) {
            val a = it.next()
            when {
                a in flags -> found[a] = ""
                a in options -> found[a] = if (it.hasNext()) it.next() else throw WrongUse("$a needs a value")
                a.startsWith("--") -> throw WrongUse("unknown option $a")
                else -> rest += a
            }
        }
        return (rest.singleOrNull() ?: throw WrongUse("one path expected")) to found
    }

    /** `catalog/rules.json`; its other fields only matter to the scripts. */
    @Serializable
    private class Rules(
        @SerialName("min_channels") val minChannels: Int? = null, @SerialName("max_drop") val maxDrop: Double? = null,
        @SerialName("channel_deny") val denied: List<String> = emptyList(),
        @SerialName("scholar_levels_shown") val levels: List<String>? = null,
    ) {
        fun limits(): CatalogLimits {
            require(maxDrop == null || maxDrop in 0.0..1.0) { "max_drop $maxDrop" }
            val usual = CatalogLimits()
            return CatalogLimits(minChannels ?: usual.minChannels, maxDrop ?: usual.maxDrop, denied = denied.toSet(), levels = levels?.toSet())
        }
    }

    private fun validate(args: List<String>): Int {
        val (path, options) = parse(args, setOf("--previous", "--cert", "--rules", "--min-channels", "--max-drop", "--drop-to"), emptySet())
        val previous = options["--previous"]?.let {
            try {
                CatalogJson.format.decodeFromString(Manifest.serializer(), file(it).readText())
            } catch (e: SerializationException) {
                throw WrongUse("--previous is not a manifest: ${e.message}")
            }
        }
        val key = options["--cert"]?.let { cert ->
            try {
                file(cert).inputStream().use { CertificateFactory.getInstance("X.509").generateCertificate(it) }.publicKey
            } catch (e: CertificateException) {
                throw WrongUse("--cert is not a certificate: ${e.message}")
            }
        }
        val base = options["--rules"]?.let {
            try {
                CatalogJson.format.decodeFromString(Rules.serializer(), file(it).readText()).limits()
            } catch (e: IllegalArgumentException) {
                throw WrongUse("--rules cannot be read: ${e.message}")
            }
        } ?: CatalogLimits()
        val limits = base.copy(
            minChannels = options["--min-channels"]?.let { it.toIntOrNull() ?: throw WrongUse("--min-channels $it") } ?: base.minChannels,
            maxDrop = options["--max-drop"]?.let { v -> v.toDoubleOrNull()?.takeIf { it in 0.0..1.0 } ?: throw WrongUse("--max-drop $v") } ?: base.maxDrop,
            dropTo = options["--drop-to"]?.let { v -> v.toIntOrNull()?.takeIf { it > 0 } ?: throw WrongUse("--drop-to $v") },
        )
        return when (val result = CatalogValidator(limits).onServer(DirectoryFiles(file(path)), previous, key)) {
            is Accepted -> with(result.manifest) {
                out.println("OK version $version: ${counts.channels} channels, ${counts.videos} videos, ${counts.scholars} scholars, ${counts.series} series, ${counts.compilations} compilations")
                out.println(if (key == null) "signature: NOT checked" else "signature: valid")
                if (previous == null) out.println("no previous version given: drops NOT checked")
                0
            }
            is Refused -> {
                out.println("REFUSED: ${result.problems.size} problem(s)")
                result.problems.forEach { out.println("  $it") }
                1
            }
        }
    }

    private fun norm(args: List<String>): Int {
        file(parse(args, emptySet(), emptySet()).first).useLines { lines -> lines.forEach { out.println("${TextNorm.fold(it)}\t${TextNorm.normalize(it)}") } }
        return 0
    }

    /** Fields named as in the catalogue. */
    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    private class Line(val t: String, val k: String, val b: String?, val n: Int?, val s: List<String>, val sure: Boolean, @EncodeDefault val r: Int = TitleClassifier.RULES)

    private fun classify(args: List<String>): Int {
        val (path, options) = parse(args, emptySet(), setOf("--json"))
        file(path).useLines { lines ->
            lines.filter { it.isNotBlank() }.forEach { line ->
                val title = line.substringBefore('\t')
                val channel = line.substringAfter('\t', "").ifBlank { null }
                val i = TitleClassifier.classify(title, channel)
                if ("--json" in options) {
                    out.println(CatalogJson.format.encodeToString(Line.serializer(), Line(title, i.kind.code, i.book?.id, i.lesson, i.subjects, i.sure)))
                } else {
                    out.println(listOf(i.kind.code + if (i.sure) "" else "?", i.book?.id ?: "-", i.lesson ?: "-", i.subjects.joinToString(",").ifEmpty { "-" }, title).joinToString("\t"))
                }
            }
        }
        return 0
    }
}
