package com.durus.app.data.repo

import com.durus.app.data.db.KvDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** User preferences, saved on the phone. */
class SettingsRepository(private val kv: KvDao) {
    enum class Gender { UNSET, MALE, FEMALE }

    data class Settings(
        val audioOnly: Boolean = false,
        val sponsorBlock: Boolean = true,
        /** Used later by face blurring: a man sees women's faces hidden, a woman sees men's hidden. */
        val gender: Gender = Gender.UNSET,
    )

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()
    val current: Settings get() = _settings.value

    private fun load() = Settings(
        audioOnly = kv.get("audio_only") == "1",
        sponsorBlock = kv.get("sponsorblock") != "0",
        gender = runCatching { Gender.valueOf(kv.get("gender") ?: "UNSET") }.getOrDefault(Gender.UNSET),
    )

    fun setAudioOnly(on: Boolean) = update { kv.put("audio_only", if (on) "1" else "0"); it.copy(audioOnly = on) }
    fun setSponsorBlock(on: Boolean) = update { kv.put("sponsorblock", if (on) "1" else "0"); it.copy(sponsorBlock = on) }
    fun setGender(g: Gender) = update { kv.put("gender", g.name); it.copy(gender = g) }

    private inline fun update(change: (Settings) -> Settings) {
        _settings.value = change(_settings.value)
    }
}
