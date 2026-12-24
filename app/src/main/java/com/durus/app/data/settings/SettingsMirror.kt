package com.durus.app.data.settings

import com.durus.app.core.orReport
import com.durus.app.data.db.KvDao
import com.durus.app.data.legacy.LegacyImporter
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Today's screens keep their settings in the old `kv` table: each change goes to the new [SettingsStore] too, and at each start
 * what an older version of the app changed. The caches, and what `user.db` holds, stay out.
 */
class SettingsMirror(private val kv: KvDao, private val store: SettingsStore) {
    private val changes = Channel<Pair<String, String>>(Channel.UNLIMITED)

    fun start(scope: CoroutineScope) {
        kv.onWrite = { key, value -> if (LegacyImporter.isSetting(key)) changes.trySend(key to value) }
        scope.launch {
            outcome("settings_mirror") { store.follow(kv.all().filterKeys(LegacyImporter::isSetting)) }.orReport()
            for (change in changes) outcome("settings_mirror") { store.follow(mapOf(change)) }.orReport()
        }
    }
}
