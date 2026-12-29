package com.durus.app.update

import com.durus.core.util.outcome
import com.durus.core.util.Outcome
import kotlinx.coroutines.launch
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.IntentCompat
import com.durus.app.BuildConfig
import com.durus.app.net.Http
import com.durus.app.player.Playback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Checks GitHub for a newer build and installs it with Android's PackageInstaller
 * (sturdier than opening the APK file, which could leave the installer spinning forever).
 * Once Durus itself has installed one update, the next ones can install without any prompt.
 */
object Updater {
    data class Update(val versionCode: Int, val versionName: String, val apkUrl: String, val size: Long = -1L, val notes: String = "")

    /** Android's "Install?" screen waiting to be shown; the activity shows it as soon as it is visible. */
    val pendingConfirm = kotlinx.coroutines.flow.MutableStateFlow<Intent?>(null)

    /** Set when the user tapped the "update available" notification: install without asking again. */
    val installRequested = kotlinx.coroutines.flow.MutableStateFlow(false)

    /**
     * Goes up each time an install ends without the app being replaced (cancelled or refused), so the
     * banner gives the Install button back at once instead of turning for nothing.
     */
    val installEnded = kotlinx.coroutines.flow.MutableStateFlow(0)

    /** The install session the app is waiting for (-1: none, e.g. the app has just started; 0: being prepared). */
    @Volatile var currentSession = -1
        private set

    /** Progress of [currentSession] when Android asked the user to confirm (null: it did not ask). */
    @Volatile private var progressAtConfirm: Float? = null

    private fun sessionInfo(context: Context) =
        currentSession.takeIf { it > 0 }?.let { id -> runCatching { context.packageManager.packageInstaller.getSessionInfo(id) }.getOrNull() }

    /** Android needs the user's answer for [currentSession]. */
    fun confirmNeeded(context: Context, confirm: Intent) {
        progressAtConfirm = sessionInfo(context)?.progress ?: 0f
        // CLEAR_TASK: a confirm screen left open earlier (Home button) would come back instead of the
        // new one, and its "Install" would do nothing.
        confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        pendingConfirm.value = confirm
    }

    /** True while Android is really installing (not waiting for the user's answer). */
    private fun isInstalling(context: Context): Boolean {
        val info = sessionInfo(context) ?: return false
        return progressAtConfirm?.let { info.progress > it } ?: true
    }

    /** The user is back in the app without having answered Android's screen: give the Install button back. */
    fun confirmLeft(context: Context) {
        if (progressAtConfirm != null && pendingConfirm.value == null && sessionInfo(context) != null && !isInstalling(context)) installEnded.value++
    }

    /** Null: nothing new, or no answer. [UpdateSearch] tries again when there is no answer. */
    suspend fun check(): Update? = (look() as? Outcome.Ok)?.value

    /** Ok(null): the server answered, there is nothing new. Fail: it did not answer. */
    suspend fun look(): Outcome<Update?> = outcome("update_check") {
        if (com.durus.app.core.Apercu.on) return@outcome null // never updates itself
        withContext(Dispatchers.IO) {
            val family = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
            val url = if (com.durus.app.core.AppGraph.settings.current.trialVersions) family.replace("/latest", "?per_page=20") else family
            Releases.newest(Http.get(url, mapOf("Accept" to "application/vnd.github+json")), BuildConfig.VERSION_CODE)
        }
    }

    /** The file of [update] is already on the phone: installing it takes seconds. */
    fun isReady(context: Context, update: Update) = apkVersion(context, apkFile(context, update.versionCode)) == update.versionCode.toLong()

    /** True from the touch on "Install" until the button comes back. */
    private val installing = java.util.concurrent.atomic.AtomicBoolean()
    val busy get() = installing.get()

    /** The text of the release of version [code]; empty without an answer. */
    suspend fun notesOf(code: Int): String = if (com.durus.app.core.Apercu.on) "" else withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/tags/v$code"
        (outcome("update_notes") { Releases.body(Http.get(url, mapOf("Accept" to "application/vnd.github+json"))) } as? Outcome.Ok)?.value.orEmpty()
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun apkFile(context: Context, code: Int) = File(File(context.cacheDir, "updates").apply { mkdirs() }, "durus-$code.apk")

    /**
     * Downloads the new version in the background as soon as it is found, so that "Install" is instant.
     * Older downloaded versions are deleted.
     */
    suspend fun prefetch(context: Context, update: Update) = withContext(Dispatchers.IO) {
        if (!com.durus.app.core.Apercu.on) runCatching { download(context, update) {} }
    }

    /**
     * Downloads, hands the install to Android and waits. When it works the app is replaced and this
     * never returns: it returns only when the Install button must come back.
     */
    suspend fun downloadAndInstall(context: Context, requested: Update, onProgress: (Float) -> Unit = {}) {
        if (com.durus.app.core.Apercu.on) return
        // The window, the banner and the notification can all ask: a second install would throw the first one away.
        if (!installing.compareAndSet(false, true)) return
        try { fetchAndInstall(context, requested, onProgress) } finally { installing.set(false) }
    }

    private suspend fun fetchAndInstall(context: Context, requested: Update, onProgress: (Float) -> Unit) {
        // A newer version may have been published since the banner appeared: take the newest.
        onProgress(-1f)
        val update = check()?.takeIf { it.versionCode >= requested.versionCode } ?: requested
        onProgress(0f)
        val file = withContext(Dispatchers.IO) { download(context, update, onProgress) }
        // Never install an older or identical version (protects against stale files or sessions).
        val apkCode = withContext(Dispatchers.IO) { apkVersion(context, file) }
        if (apkCode != null && apkCode <= BuildConfig.VERSION_CODE) { file.delete(); return }
        onProgress(1f)
        // Straight on to the install (no second tap).
        kotlinx.coroutines.delay(400)
        // Stop the lesson first: the app is closed and replaced during the install.
        withContext(Dispatchers.Main) { Playback.player?.pause() }
        val endedBefore = installEnded.value
        withContext(Dispatchers.IO) { installWithSession(context, file) }
        suspend fun waitEnd(ms: Long) = withTimeoutOrNull(ms) { installEnded.first { it != endedBefore } }
        // A slow phone still installing is left alone: a second try would throw its work away.
        if (waitEnd(90_000) == null && isInstalling(context)) waitEnd(600_000)
    }

    private fun apkVersion(context: Context, apk: File): Long? = runCatching {
        val info = context.packageManager.getPackageArchiveInfo(apk.path, 0) ?: return null
        androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)
    }.getOrNull()

    /**
     * At start: forgets install sessions left from earlier attempts (an old confirmation must never
     * install an older version later) and its old "confirm" notification.
     */
    fun cleanStaleSessions(context: Context) = runCatching {
        abandonSessions(context)
        File(context.cacheDir, "updates").listFiles()?.forEach { f ->
            if (f.name.endsWith(".part") || (apkVersion(context, f) ?: 0) <= BuildConfig.VERSION_CODE) f.delete()
        }
    }

    /**
     * Throws away every install attempt still open. One that is waiting for an answer that never comes
     * blocks the next one: the install turned for ever until the app was closed from the recent apps.
     */
    private fun abandonSessions(context: Context) {
        val installer = context.packageManager.packageInstaller
        installer.mySessions.forEach { runCatching { installer.abandonSession(it.sessionId) } }
        pendingConfirm.value = null
        androidx.core.app.NotificationManagerCompat.from(context).cancel(1003)
    }

    /** Reports each version change (and who installed it): explains unexpected version changes. */
    fun reportVersionChange(context: Context) = runCatching {
        val kv = com.durus.app.core.AppGraph.kv
        val previous = kv.get("last_version")?.toIntOrNull()
        if (previous == BuildConfig.VERSION_CODE) return@runCatching
        kv.put("last_version", BuildConfig.VERSION_CODE.toString())
        if (previous == null) return@runCatching
        val installer = if (Build.VERSION.SDK_INT >= 30)
            context.packageManager.getInstallSourceInfo(context.packageName).let { "${it.installingPackageName} / ${it.initiatingPackageName}" }
        else context.packageManager.getInstallerPackageName(context.packageName)
        com.durus.app.core.Telemetry.send("version", "from v$previous to v${BuildConfig.VERSION_CODE}, installer: $installer")
    }

    /**
     * One download at a time. The background "download in advance" and the Install button used to
     * download the same file at the same moment (slower, and one could delete or break the other's
     * file → "connection problem", then an Install that did nothing). Now the second one waits and
     * follows the first one's progress.
     */
    private val downloadLock = java.util.concurrent.locks.ReentrantLock()
    @Volatile private var sharedProgress = 0f // last known progress of the running download

    private fun download(context: Context, update: Update, onProgress: (Float) -> Unit): File {
        val final = apkFile(context, update.versionCode)
        // Another download already running (the one started in advance): show ITS progress, never an
        // endless bar, and take over its file as soon as it is ready.
        onProgress(sharedProgress.coerceAtLeast(0f))
        while (!downloadLock.tryLock(300, java.util.concurrent.TimeUnit.MILLISECONDS)) onProgress(sharedProgress.coerceAtLeast(0f))
        try {
            final.parentFile?.listFiles()?.filter { it != final && !it.name.endsWith(".part") }?.forEach { it.delete() }
            if (final.exists() && final.length() > 0 && apkVersion(context, final) != null) {
                // Already downloaded in advance: fill the bar quickly so the user sees it is ready.
                for (p in listOf(0.35f, 0.7f, 1f)) { onProgress(p); Thread.sleep(180) }
                return final
            }
            final.delete()
            val out = File(final.path + ".part")
            out.delete()
            sharedProgress = 0f
            val request = okhttp3.Request.Builder().url(update.apkUrl).build()
            Http.fileClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                val body = resp.body!!
                // Size from the server, else the size GitHub announced: the bar always shows real progress.
                val total = body.contentLength().takeIf { it > 0 } ?: update.size
                body.byteStream().use { input ->
                    out.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            done += n
                            if (total > 0) { sharedProgress = done.toFloat() / total; onProgress(sharedProgress) }
                        }
                        if (total > 0 && done != total) throw java.io.IOException("Incomplete download")
                    }
                }
            }
            if (!out.renameTo(final)) throw java.io.IOException("Cannot save the update")
            // A broken file is never installed (Android would refuse it silently).
            if (apkVersion(context, final) == null) { final.delete(); throw java.io.IOException("Broken update file") }
            return final
        } finally {
            downloadLock.unlock()
        }
    }


    /** The file of the install in progress, and whether it was already tried again once. */
    @Volatile private var lastApk: File? = null
    @Volatile private var retried = false

    /** Android refused the first attempt (it happened every first time): try once more by itself. */
    fun retryOnce(context: Context): Boolean {
        val apk = lastApk ?: return false
        if (retried || !apk.exists()) return false
        retried = true
        com.durus.app.core.AppGraph.io.launch { runCatching { installWithSession(context, apk) } }
        return true
    }

    @Synchronized
    private fun installWithSession(context: Context, apk: File) {
        if (com.durus.app.core.Apercu.on) return
        if (lastApk?.path != apk.path) { lastApk = apk; retried = false }
        // Each attempt starts clean, exactly as after closing and reopening the app.
        currentSession = 0
        progressAtConfirm = null
        abandonSessions(context)
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
        currentSession = sessionId
        installer.openSession(sessionId).use { session ->
            session.openWrite("durus.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val callback = PendingIntent.getBroadcast(
                context, sessionId,
                Intent(context, InstallReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            )
            session.commit(callback.intentSender)
        }
    }
}

/** Receives the installer's answer: shows Android's confirmation screen when it is needed. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // The answer of an attempt that was replaced by a newer one: nothing to do.
        val session = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
        if (Updater.currentSession != -1 && session != Updater.currentSession) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Starting an activity from here can be blocked by Android when the app is in the
                // background: hand it to the visible activity, and also offer it as a notification.
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let {
                    Updater.confirmNeeded(context, it)
                    // Only when the app is not visible; otherwise Android's install screen appears directly.
                    if (!com.durus.app.core.AppVisibility.foreground) {
                        com.durus.app.work.Notifier.confirmInstall(context, Intent(it))
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            // "Cancel" on Android's screen, or an old session thrown away: the button comes back.
            PackageInstaller.STATUS_FAILURE_ABORTED -> Updater.installEnded.value++
            else -> {
                val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "?"
                // Told to us (to find why), and tried once more by itself; the user hears only if that fails too.
                com.durus.app.core.AppGraph.io.launch { runCatching { com.durus.app.core.Telemetry.send("update", "status=$status $msg") } }
                if (!Updater.retryOnce(context)) {
                    Updater.installEnded.value++
                    Toast.makeText(context, com.durus.app.R.string.update_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
