package com.durus.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.durus.app.BuildConfig
import com.durus.app.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * Checks GitHub for a newer build. The user only has to tap "Install".
 * Builds are made automatically by GitHub, including when the YouTube engine gets a fix.
 */
object Updater {
    data class Update(val versionCode: Int, val versionName: String, val apkUrl: String)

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

    /** Returns false if the user first needs to allow installs from this app. */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    suspend fun downloadAndInstall(context: Context, update: Update) {
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val out = File(dir, "durus.apk")
            val request = okhttp3.Request.Builder().url(update.apkUrl).build()
            Http.client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw java.io.IOException("HTTP ${resp.code}")
                resp.body!!.byteStream().use { input -> out.outputStream().use { input.copyTo(it) } }
            }
            out
        }
        // Stop the lesson first: installing over an app that is playing can make the installer hang.
        withContext(Dispatchers.Main) { com.durus.app.player.Playback.player?.pause() }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
