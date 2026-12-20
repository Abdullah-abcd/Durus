package com.durus.app.update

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
import com.durus.app.core.Http
import com.durus.app.player.Playback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Checks GitHub for a newer build and installs it with Android's PackageInstaller
 * (sturdier than opening the APK file, which could leave the installer spinning forever).
 * Once Durus itself has installed one update, the next ones can install without any prompt.
 */
object Updater {
    data class Update(val versionCode: Int, val versionName: String, val apkUrl: String)

    /** Android's "Install?" screen waiting to be shown; the activity shows it as soon as it is visible. */
    val pendingConfirm = kotlinx.coroutines.flow.MutableStateFlow<Intent?>(null)

    /** Set when the user tapped the "update available" notification: install without asking again. */
    val installRequested = kotlinx.coroutines.flow.MutableStateFlow(false)

    suspend fun check(): Update? = withContext(Dispatchers.IO) {
        try {
            val json = JSONObject(
                Http.get(
                    "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest",
                    mapOf("Accept" to "application/vnd.github+json")
                )
            )
            val code = json.getString("tag_name").removePrefix("v").toIntOrNull() ?: return@withContext null
            if (code <= BuildConfig.VERSION_CODE) return@withContext null
            val assets = json.getJSONArray("assets")
            val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
                .firstOrNull { it.getString("name").endsWith(".apk") } ?: return@withContext null
            Update(code, "1.0.$code", apk.getString("browser_download_url"))
        } catch (e: Exception) {
            null
        }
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
        runCatching { download(context, update) {} }
    }

    suspend fun downloadAndInstall(context: Context, requested: Update, onProgress: (Float) -> Unit = {}) {
        // A newer version may have been published since the banner appeared: take the newest.
        val update = check()?.takeIf { it.versionCode >= requested.versionCode } ?: requested
        val file = withContext(Dispatchers.IO) { download(context, update, onProgress) }
        onProgress(1f)
        // Stop the lesson first: the app is closed and replaced during the install.
        withContext(Dispatchers.Main) { Playback.player?.pause() }
        withContext(Dispatchers.IO) { installWithSession(context, file) }
    }

    private fun download(context: Context, update: Update, onProgress: (Float) -> Unit): File {
        val final = apkFile(context, update.versionCode)
        final.parentFile?.listFiles()?.filter { it != final }?.forEach { it.delete() }
        if (final.exists() && final.length() > 0) return final
        val file = run {
            val out = File(final.path + ".part")
            val request = okhttp3.Request.Builder().url(update.apkUrl).build()
            Http.client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                val body = resp.body!!
                val total = body.contentLength().takeIf { it > 0 } ?: -1L
                body.byteStream().use { input ->
                    out.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            done += n
                            if (total > 0) onProgress(done.toFloat() / total)
                        }
                    }
                }
            }
            out
        }
        if (!file.renameTo(final)) throw java.io.IOException("Cannot save the update")
        return final
    }

    private fun installWithSession(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sessionId = installer.createSession(params)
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
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Starting an activity from here can be blocked by Android when the app is in the
                // background: hand it to the visible activity, and also offer it as a notification.
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)?.let {
                    Updater.pendingConfirm.value = it
                    // Only when the app is not visible; otherwise Android's install screen appears directly.
                    if (!com.durus.app.core.AppVisibility.foreground) {
                        com.durus.app.work.Notifier.confirmInstall(context, Intent(it))
                    }
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "?"
                Toast.makeText(context, "Update failed: $msg", Toast.LENGTH_LONG).show()
            }
        }
    }
}
