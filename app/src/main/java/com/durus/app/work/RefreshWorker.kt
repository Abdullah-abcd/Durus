package com.durus.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.durus.app.core.AppGraph
import com.durus.app.update.Updater
import java.util.concurrent.TimeUnit

/**
 * Every 30 minutes, in the background: refreshes the channels, notifies new videos from
 * subscriptions, and checks for an app update. Opening the app is then instant and up to date.
 */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kv = AppGraph.kv
        val now = System.currentTimeMillis()
        runCatching { AppGraph.catalog.refresh() }

        val lastNotified = kv.get("notified_at")?.toLongOrNull()
        kv.put("notified_at", now.toString())
        if (lastNotified != null) {
            val subs = AppGraph.library.subscribedChannelUrls()
            val fresh = AppGraph.catalog.subscriptionVideos(subs, 20).filter { it.publishedAt > lastNotified }
            Notifier.newVideos(applicationContext, fresh)
        }

        Updater.check()?.let { u ->
            if (kv.get("update_notified") != u.versionCode.toString()) {
                kv.put("update_notified", u.versionCode.toString())
                Notifier.updateAvailable(applicationContext, u.versionName)
            }
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(30, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("refresh", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
