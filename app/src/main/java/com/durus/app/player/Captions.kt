package com.durus.app.player

import android.net.Uri
import com.durus.app.core.AppGraph
import com.durus.app.core.Http
import com.durus.app.data.source.SubtitleSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Subtitles drawn by Durus itself over the video (not by the player engine).
 * - The video starts at once; subtitles arrive a moment later, they never delay or break playback.
 * - Same code for streaming and downloaded lessons (saved .vtt file).
 * - The list of languages is honest: what is shown really has text.
 */
object Captions {
    class Track(val label: String, val lang: String, val url: String, val original: Boolean)
    class Cue(val start: Long, val end: Long, val text: String)

    data class State(
        val videoId: String? = null,
        val tracks: List<Track> = emptyList(),
        val selected: Track? = null,
        val cues: List<Cue> = emptyList(),
        val loading: Boolean = false,
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + com.durus.app.core.BackgroundErrors.handler)
    private var job: Job? = null

    /** Called when the video changes or subtitles are turned on. */
    fun load(videoId: String) {
        if (_state.value.videoId == videoId && (_state.value.loading || _state.value.cues.isNotEmpty())) return
        job?.cancel()
        _state.value = State(videoId = videoId, loading = true)
        job = scope.launch {
            val tracks = runCatching { tracksFor(videoId) }.getOrDefault(emptyList())
            _state.update { if (it.videoId == videoId) it.copy(tracks = tracks) else it }
            val wanted = AppGraph.settings.current.subtitleLanguage
            val pick = tracks.firstOrNull { wanted != null && it.lang == wanted && !it.original }
                ?: tracks.firstOrNull { wanted != null && it.lang == wanted }
                ?: tracks.firstOrNull { it.original } ?: tracks.firstOrNull()
            show(videoId, pick)
        }
    }

    fun select(track: Track) {
        val id = _state.value.videoId ?: return
        AppGraph.settings.setSubtitleLanguage(if (track.original) "" else track.lang)
        job?.cancel()
        _state.update { it.copy(loading = true) }
        job = scope.launch { show(id, track) }
    }

    private fun show(videoId: String, track: Track?) {
        val cues = track?.let { t -> runCatching { parseVtt(read(t.url)) }.getOrDefault(emptyList()) }.orEmpty()
        if (track != null && !track.original && cues.isEmpty()) {
            translateOurselves(videoId, track)
            return
        }
        _state.update { if (it.videoId == videoId) it.copy(selected = track, cues = cues, loading = false) else it }
    }

    /**
     * YouTube gave no translated subtitles: translate the original ones with the same free service as
     * the titles, piece by piece (the first minutes are ready in a second, the rest follows).
     */
    private fun translateOurselves(videoId: String, track: Track) {
        val original = _state.value.tracks.firstOrNull { it.original } ?: return
        val source = runCatching { parseVtt(read(original.url)) }.getOrDefault(emptyList())
        if (source.isEmpty()) {
            _state.update { if (it.videoId == videoId) it.copy(selected = track, cues = emptyList(), loading = false) else it }
            return
        }
        val out = source.toMutableList()
        var start = 0
        while (start < source.size) {
            if (_state.value.videoId != videoId) return
            var end = start
            var chars = 0
            while (end < source.size && chars < 3000) { chars += source[end].text.length + 1; end++ }
            val lines = source.subList(start, end).map { it.text.replace('\n', ' ') }
            val translated = com.durus.app.data.translate.TitleTranslator.translateLines(lines, track.lang)
            if (translated != null) for (i in lines.indices) {
                val c = source[start + i]
                out[start + i] = Cue(c.start, c.end, translated[i])
            }
            _state.update { if (it.videoId == videoId) it.copy(selected = track, cues = out.toList(), loading = false) else it }
            start = end
        }
    }

    /** Active line(s) at [positionMs], or null. */
    fun at(cues: List<Cue>, positionMs: Long): String? {
        var lo = 0; var hi = cues.size - 1; var found = -1
        while (lo <= hi) {
            val mid = (lo + hi) / 2
            if (cues[mid].start <= positionMs) { found = mid; lo = mid + 1 } else hi = mid - 1
        }
        if (found < 0) return null
        val c = cues[found]
        return if (positionMs < c.end) c.text else null
    }

    private fun tracksFor(videoId: String): List<Track> {
        val list = ArrayList<Track>()
        AppGraph.downloads.local(videoId)?.subsUri?.let { list += Track(label("") + " · original", "", it, true) }
        if (list.isNotEmpty()) return list // downloaded: works without internet
        val src = AppGraph.subtitles
        val all = src.tracks(videoId)
        val original = src.original(all) ?: return emptyList()
        list += Track(label(original.lang) + " · original", original.lang, original.vtt(), true)
        all.filter { !it.auto && it !== original && it.lang != original.lang }.distinctBy { it.lang }.forEach {
            list += Track(label(it.lang), it.lang, it.vtt(), false)
        }
        listOf("fr", "en", "ar").filter { t -> t != original.lang && list.none { it.lang == t } }.forEach { t ->
            list += Track(label(t) + " · auto", t, original.vtt(t), false)
        }
        return list
    }

    private fun label(lang: String) = if (lang.isEmpty()) "Original"
        else java.util.Locale(lang).getDisplayLanguage(java.util.Locale.getDefault()).replaceFirstChar { it.uppercase() }

    private fun read(url: String): String =
        if (url.startsWith("http")) Http.get(url)
        else AppGraph.app.contentResolver.openInputStream(Uri.parse(url))!!.bufferedReader().use { it.readText() }

    private val timeRe = Regex("""(?:(\d+):)?(\d{1,2}):(\d{2})[.,](\d{3})""")

    private fun ms(s: String): Long? = timeRe.find(s)?.destructured?.let { (h, m, sec, milli) ->
        ((h.toLongOrNull() ?: 0) * 3600 + m.toLong() * 60 + sec.toLong()) * 1000 + milli.toLong()
    }

    /**
     * WebVTT → cues. YouTube's automatic subtitles repeat the previous line in each cue ("rolling"):
     * repeated lines are dropped so each phrase is shown once.
     */
    fun parseVtt(text: String): List<Cue> {
        val cues = ArrayList<Cue>()
        for (block in text.replace("\r", "").split(Regex("\n\\s*\n"))) {
            val lines = block.lines()
            val i = lines.indexOfFirst { "-->" in it }
            if (i < 0) continue
            val (a, b) = lines[i].split("-->").let { it[0] to it.getOrElse(1) { "" } }
            val start = ms(a) ?: continue
            val end = ms(b) ?: continue
            if (end - start < 50) continue
            val textLines = lines.drop(i + 1).map {
                it.replace(Regex("<[^>]*>"), "").replace("&amp;", "&").replace("&lt;", "<")
                    .replace("&gt;", ">").replace("&nbsp;", " ").replace("&#39;", "'").replace("&quot;", "\"").trim()
            }.filter { it.isNotEmpty() }
            val previous = cues.lastOrNull()?.text?.lines().orEmpty()
            val fresh = textLines.filter { it !in previous }
            if (fresh.isEmpty()) continue
            cues += Cue(start, end, fresh.joinToString("\n"))
        }
        return cues.sortedBy { it.start }
    }
}
