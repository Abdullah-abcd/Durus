package com.durus.app.data.repo

import com.durus.app.data.db.KvDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** User preferences, saved on the phone. */
class SettingsRepository(private val kv: KvDao) {
    enum class Gender { UNSET, MALE, FEMALE }
    enum class ThemeMode { SYSTEM, DARK, LIGHT }
    /** End of a clip: stop (default), go to the next one, or repeat it. */
    enum class ClipEnd { STOP, NEXT, REPEAT }

    data class Settings(
        val audioOnly: Boolean = false,
        val sponsorBlock: Boolean = true,
        /** Used later by face blurring: a man sees women's faces hidden, a woman sees men's hidden. */
        val gender: Gender = Gender.UNSET,
        val theme: ThemeMode = ThemeMode.SYSTEM,
        val subtitles: Boolean = true,
        val subtitleLanguage: String? = null,
        val clipEnd: ClipEnd = ClipEnd.STOP,
        /** Folder picked by the user for downloads (null = Download/Durus). */
        val downloadFolder: String? = null,
        /** Language of video titles: null = original, "fr" or "en". */
        val titleLanguage: String? = null,
        /** Speeds the speed button cycles through (after 1×). */
        val speedSteps: List<Float> = listOf(1.5f),
        /** −15 s / +15 s buttons on the video (off: double tap does it). */
        val skipButtons: Boolean = true,
        /** Highest video quality (height in pixels); 0 = automatic (720p). */
        val maxQuality: Int = 0,
        /** Previous / next episode buttons on the video (off by default). */
        val episodeButtons: Boolean = true,
        /** At the end of a lesson, the next one starts after a 5 s countdown (can be cancelled). */
        val autoplay: Boolean = true,
        /** This phone receives trial versions before the family (7 taps on the version in Settings). */
        val trialVersions: Boolean = false,
        /** Leaving the app during a video: it goes on in a small window. */
        val smallWindow: Boolean = true,
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()
    val current: Settings get() = _settings.value

    private fun load(saved: Map<String, String> = kv.several(KEYS)) = Settings(
        audioOnly = saved["audio_only"] == "1",
        sponsorBlock = saved["sponsorblock"] != "0",
        gender = runCatching { Gender.valueOf(saved["gender"] ?: "UNSET") }.getOrDefault(Gender.UNSET),
        subtitles = saved["subtitles"] != "0",
        subtitleLanguage = saved["subtitle_language"]?.takeIf { it.isNotEmpty() },
        downloadFolder = saved["download_folder"]?.takeIf { it.isNotEmpty() },
        // Old default (1.5, 1.75, 2) replaced by the new one: just 1× ↔ 1.5×.
        speedSteps = saved["speed_steps"]?.takeIf { it != "1.5,1.75,2.0" && it != "1.5,1.75,2" }?.split(',')?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.isNotEmpty() }
            ?: listOf(1.5f),
        skipButtons = saved["skip_buttons"] != "0",
        maxQuality = saved["max_quality"]?.toIntOrNull() ?: 0,
        episodeButtons = saved["episode_buttons"] != "0",
        autoplay = saved["autoplay"] != "0",
        trialVersions = saved["trial_versions"] == "1",
        smallWindow = saved["small_window"] != "0",
        // First start: titles in the phone's language when it is French or English.
        titleLanguage = (saved["title_language"] ?: java.util.Locale.getDefault().language.takeIf { it == "fr" || it == "en" } ?: "")
            .takeIf { it.isNotEmpty() },
        clipEnd = runCatching { ClipEnd.valueOf(saved["clip_end"] ?: "STOP") }.getOrDefault(ClipEnd.STOP),
        theme = runCatching { ThemeMode.valueOf(saved["theme"] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
    )

    fun setAudioOnly(on: Boolean) = update { kv.put("audio_only", if (on) "1" else "0"); it.copy(audioOnly = on) }
    fun setSponsorBlock(on: Boolean) = update { kv.put("sponsorblock", if (on) "1" else "0"); it.copy(sponsorBlock = on) }
    fun setSubtitles(on: Boolean) = update { kv.put("subtitles", if (on) "1" else "0"); it.copy(subtitles = on) }
    fun setSubtitleLanguage(lang: String) =
        update { kv.put("subtitle_language", lang); it.copy(subtitleLanguage = lang.ifEmpty { null }, subtitles = true) }
    fun setClipEnd(c: ClipEnd) = update { kv.put("clip_end", c.name); it.copy(clipEnd = c) }
    fun setSpeedSteps(steps: List<Float>) = update { kv.put("speed_steps", steps.sorted().joinToString(",")); it.copy(speedSteps = steps.sorted()) }
    fun setAutoplay(on: Boolean) = update { kv.put("autoplay", if (on) "1" else "0"); it.copy(autoplay = on) }
    fun setTrialVersions(on: Boolean) = update { kv.put("trial_versions", if (on) "1" else "0"); it.copy(trialVersions = on) }
    fun setSmallWindow(on: Boolean) = update { kv.put("small_window", if (on) "1" else "0"); it.copy(smallWindow = on) }
    fun setEpisodeButtons(on: Boolean) = update { kv.put("episode_buttons", if (on) "1" else "0"); it.copy(episodeButtons = on) }
    fun setMaxQuality(h: Int) = update { kv.put("max_quality", h.toString()); it.copy(maxQuality = h) }
    fun setSkipButtons(on: Boolean) = update { kv.put("skip_buttons", if (on) "1" else "0"); it.copy(skipButtons = on) }
    fun setTitleLanguage(lang: String?) = update {
        kv.put("title_language", lang.orEmpty())
        com.durus.app.data.translate.TitleTranslator.setLanguage(lang)
        it.copy(titleLanguage = lang)
    }
    fun setDownloadFolder(uri: String?) =
        update { if (uri == null) kv.put("download_folder", "") else kv.put("download_folder", uri); it.copy(downloadFolder = uri) }
    fun setTheme(t: ThemeMode) = update { kv.put("theme", t.name); it.copy(theme = t) }
    fun setGender(g: Gender) = update { kv.put("gender", g.name); it.copy(gender = g) }

    @Synchronized
    private fun update(change: (Settings) -> Settings) {
        _settings.value = change(_settings.value)
    }

    private companion object {
        /** Read at the opening, all at once. */
        val KEYS = listOf(
            "audio_only", "sponsorblock", "gender", "subtitles", "subtitle_language", "download_folder", "speed_steps", "skip_buttons",
            "max_quality", "episode_buttons", "autoplay", "trial_versions", "title_language", "clip_end", "theme",
        )
    }
}
