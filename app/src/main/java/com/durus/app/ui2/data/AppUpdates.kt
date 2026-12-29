package com.durus.app.ui2.data

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable
import com.durus.app.update.UpdateSearch
import com.durus.app.update.Updater
import com.durus.core.util.Outcome
import com.durus.core.util.outcome
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** A newer Durus. [progress]: null = waits for a touch; below 0 = being prepared; 1 = Android installs it. */
data class UpdateUi(val version: String, val progress: Float? = null, val problem: Problem? = null) {
    enum class Problem { NOT_ALLOWED, FAILED }
}

/** The updates of the old interface ([Updater]), as the new one shows them: a dot on the wheel, a button in Réglages. */
class AppUpdates(
    private val scope: CoroutineScope,
    private val asked: MutableStateFlow<Boolean>,
    private val allowed: () -> Boolean,
    private val openPermission: () -> Unit,
    private val install: suspend (Updater.Update, (Float) -> Unit) -> Unit,
    private val prepare: suspend (Updater.Update) -> Unit,
    private val find: suspend () -> Updater.Update? = { UpdateSearch.find() },
) {
    private val _state = MutableStateFlow<UpdateUi?>(null)
    val state: StateFlow<UpdateUi?> = _state.asStateFlow()
    @Volatile private var found: Updater.Update? = null

    /** As long as the new interface is open. */
    suspend fun follow(): Unit = coroutineScope {
        if (found == null) launch { search()?.let { prepare(it) } }
        // The notification « Mise à jour disponible » was touched.
        asked.collect { yes ->
            if (!yes) return@collect
            asked.value = false
            if (found == null) search()
            install()
        }
    }

    private suspend fun search(): Updater.Update? = find()?.also { u ->
        found = u
        // A newer one than the one shown takes its place, unless an install is running.
        _state.update { if (it?.progress != null || it?.version == u.versionName) it else UpdateUi(u.versionName) }
    }

    /** For the window of each opening: asks again, and starts the download so that installing is quick. */
    suspend fun look(wait: Long = 10_000): Updater.Update? {
        val u = search() ?: return null
        val download = scope.launch { prepare(u) }
        // A slow network does not hide the window for ever: the download goes on behind it.
        withTimeoutOrNull(wait) { download.join() }
        return u
    }

    fun install() {
        val u = found ?: return
        // Two touches must not start two installs.
        val before = _state.value
        if (before?.progress != null) return
        if (!allowed()) { _state.value = UpdateUi(u.versionName, problem = UpdateUi.Problem.NOT_ALLOWED); openPermission(); return }
        if (!_state.compareAndSet(before, UpdateUi(u.versionName, 0f))) return
        scope.launch {
            // It comes back only when nothing was installed: refused, left, or a failure.
            val result = outcome("update") { install(u) { p -> _state.value = UpdateUi(u.versionName, p) } }
            _state.value = UpdateUi(u.versionName, problem = if (result is Outcome.Fail) UpdateUi.Problem.FAILED else null)
        }
    }
}

/** Null: a test of the screens alone. */
val LocalUpdates = staticCompositionLocalOf<AppUpdates?> { null }

/** What the screens show of it. */
@Composable
fun updateNow(): UpdateUi? = LocalUpdates.current?.state?.collectAsStateWithLifecycle()?.value
