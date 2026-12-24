package com.durus.app.data.settings

import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import androidx.datastore.preferences.core.MutablePreferences
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.durus.core.util.Failure
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

enum class ThemeMode { SYSTEM, DARK, LIGHT }
enum class Gender { UNSET, MALE, FEMALE }
enum class ClipEnd { STOP, NEXT, REPEAT }
/** Which screens open: the present ones, or those of the rebuild (§10). */
enum class Shell { OLD, NEW }

/** The choices of the person. The defaults are those of the app before the rebuild. */
data class UserSettings(
    val audioOnly: Boolean = false,
    val sponsorBlock: Boolean = true,
    val gender: Gender = Gender.UNSET,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val subtitles: Boolean = true,
    val subtitleLanguage: String? = null,
    val clipEnd: ClipEnd = ClipEnd.STOP,
    /** Folder picked for downloads; null = Download/Durus. */
    val downloadFolder: String? = null,
    /** Null = the original titles. */
    val titleLanguage: String? = null,
    val speedSteps: List<Float> = listOf(1.5f),
    val skipButtons: Boolean = true,
    /** Height in pixels; 0 = automatic. */
    val maxQuality: Int = 0,
    val episodeButtons: Boolean = true,
    val autoplay: Boolean = true,
    val trialVersions: Boolean = false,
    val speed: Float = 1f,
    /** fr, en, ar; null = the phone's. */
    val appLanguage: String? = null,
    val shell: Shell = Shell.OLD,
)

/**
 * The settings, in DataStore (§4.1). Kept as text under the names they had in the old `kv` table: what an older version
 * wrote is read without any conversion, and what this one does not know yet is kept.
 */
class SettingsStore(private val store: DataStore<Preferences>, private val phoneLanguage: () -> String = { java.util.Locale.getDefault().language }) {
    /** Grows after each writing of this class. */
    private val written = MutableStateFlow(0)

    /**
     * What is written, now and then after each change. Not `store.data` alone: DataStore (1.2.1, `writeData`) gives its next number to
     * the writing before the file is written. A reader that comes in between reads the old file under the new number, then takes the new
     * value for one it already has: it stays on the old one until the writing after. So each writing makes the readers read again.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<Preferences> = written.flatMapLatest { store.data }.distinctUntilChanged()

    private suspend fun edit(change: suspend (MutablePreferences) -> Unit) {
        // Also when the one who asked is gone: the writing may have been done.
        try { store.edit(change) } finally { written.update { it + 1 } }
    }

    val settings: Flow<UserSettings> = data.map { read(it) }.distinctUntilChanged()

    suspend fun current(): UserSettings = settings.first()

    /** Read, change, write, in one step: two changes at once are both kept. Only what differs is written. */
    suspend fun update(change: (UserSettings) -> UserSettings) {
        edit { prefs ->
            val before = read(prefs)
            val old = write(before)
            write(change(before)).forEach { (name, value) -> if (old[name] != value) prefs[stringPreferencesKey(name)] = value }
        }
    }

    /** Small markers ("already told", search history…). */
    suspend fun text(name: String): String? = store.data.first()[stringPreferencesKey(name)]
    fun texts(name: String): Flow<String?> = data.map { it[stringPreferencesKey(name)] }.distinctUntilChanged()
    suspend fun putText(name: String, value: String?) {
        edit { val key = stringPreferencesKey(name); if (value == null) it.remove(key) else it[key] = value }
    }

    /** Read, change, write, in one step: two changes at once are both kept. */
    suspend fun changeText(name: String, change: (String?) -> String?) {
        edit { val key = stringPreferencesKey(name); val new = change(it[key]); if (new == null) it.remove(key) else it[key] = new }
    }

    suspend fun all(): Map<String, String> = store.data.first().asMap().mapNotNull { (k, v) -> (v as? String)?.let { k.name to it } }.toMap()

    /** Adds the values that are not here yet, once per [source] and in one write. False: it had been done. */
    suspend fun importOnce(source: String, values: Map<String, String>): Boolean {
        val marker = stringPreferencesKey("imported:$source")
        var done = false
        edit { prefs ->
            if (prefs[marker] != null) return@edit
            values.forEach { (name, value) -> stringPreferencesKey(name).let { if (it !in prefs) prefs[it] = value } }
            prefs[marker] = "1"
            done = true
        }
        return done
    }

    /**
     * Takes from the old `kv` table what changed there since the last call. A value changed only here stays: the last
     * change wins, wherever it was made.
     */
    suspend fun follow(values: Map<String, String>) {
        edit { prefs ->
            val seen = prefs[FOLLOWED]?.let { JSONObject(it) } ?: JSONObject()
            val changed = values.filter { (name, value) -> !seen.has(name) || seen.getInt(name) != value.hashCode() }
            if (changed.isEmpty()) return@edit
            changed.forEach { (name, value) -> prefs[stringPreferencesKey(name)] = value; seen.put(name, value.hashCode()) }
            prefs[FOLLOWED] = seen.toString()
        }
    }

    /** Adds what is not here yet (an export file). */
    suspend fun addMissing(values: Map<String, String>) {
        edit { prefs -> values.forEach { (name, value) -> stringPreferencesKey(name).let { if (it !in prefs) prefs[it] = value } } }
    }

    private fun read(p: Preferences): UserSettings {
        fun text(name: String) = p[stringPreferencesKey(name)]
        fun filled(name: String) = text(name)?.takeIf { it.isNotEmpty() }
        val d = UserSettings()
        return UserSettings(
            audioOnly = text("audio_only") == "1",
            sponsorBlock = text("sponsorblock") != "0",
            gender = choice(text("gender"), d.gender),
            theme = choice(text("theme"), d.theme),
            subtitles = text("subtitles") != "0",
            subtitleLanguage = filled("subtitle_language"),
            clipEnd = choice(text("clip_end"), d.clipEnd),
            downloadFolder = filled("download_folder"),
            // Never chosen: French or English titles when the phone is in that language. "" = the original titles, chosen.
            titleLanguage = (text("title_language") ?: phoneLanguage().takeIf { it == "fr" || it == "en" })?.takeIf { it.isNotEmpty() },
            // The first default of the old app counts as "never chosen", as it did there.
            speedSteps = text("speed_steps")?.takeIf { it != "1.5,1.75,2.0" && it != "1.5,1.75,2" }?.split(',')?.mapNotNull { it.toFloatOrNull() }
                ?.takeIf { it.isNotEmpty() } ?: d.speedSteps,
            skipButtons = text("skip_buttons") != "0",
            maxQuality = text("max_quality")?.toIntOrNull() ?: 0,
            episodeButtons = text("episode_buttons") != "0",
            autoplay = text("autoplay") != "0",
            trialVersions = text("trial_versions") == "1",
            speed = text("speed")?.toFloatOrNull()?.takeIf { it > 0 } ?: 1f,
            appLanguage = text("app_language")?.takeIf { it in setOf("fr", "en", "ar") },
            shell = choice(text("shell"), d.shell),
        )
    }

    private fun write(s: UserSettings): Map<String, String> = mapOf(
        "audio_only" to flag(s.audioOnly), "sponsorblock" to flag(s.sponsorBlock), "gender" to s.gender.name, "theme" to s.theme.name,
        "subtitles" to flag(s.subtitles), "subtitle_language" to s.subtitleLanguage.orEmpty(), "clip_end" to s.clipEnd.name,
        "download_folder" to s.downloadFolder.orEmpty(), "title_language" to s.titleLanguage.orEmpty(),
        "speed_steps" to s.speedSteps.sorted().joinToString(","), "skip_buttons" to flag(s.skipButtons), "max_quality" to s.maxQuality.toString(),
        "episode_buttons" to flag(s.episodeButtons), "autoplay" to flag(s.autoplay), "trial_versions" to flag(s.trialVersions),
        "speed" to s.speed.toString(), "app_language" to s.appLanguage.orEmpty(), "shell" to s.shell.name,
    )

    private fun flag(on: Boolean) = if (on) "1" else "0"
    private inline fun <reified E : Enum<E>> choice(text: String?, default: E): E = enumValues<E>().firstOrNull { it.name == text } ?: default

    companion object {
        /** Name → hash of the value last seen in the old table. */
        private val FOLLOWED = stringPreferencesKey("followed:durus.db")

        /**
         * One per process. A damaged file is set aside and the settings start empty, without the marker of the import: the
         * next run of LegacyImporter puts the old ones back.
         */
        fun open(context: Context, scope: CoroutineScope, onError: (Failure) -> Unit): SettingsStore {
            val file = File(context.filesDir, "datastore/settings.preferences_pb")
            return SettingsStore(
                PreferenceDataStoreFactory.create(
                    corruptionHandler = ReplaceFileCorruptionHandler { e ->
                        if (file.exists()) file.copyTo(File(file.path + ".damaged"), overwrite = true)
                        onError(Failure("settings", "damaged file", e))
                        emptyPreferences()
                    },
                    scope = scope,
                ) { file },
            )
        }
    }
}
