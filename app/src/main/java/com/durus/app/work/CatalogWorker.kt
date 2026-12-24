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
import com.durus.app.data.catalogdb.CatalogVisit
import java.util.concurrent.TimeUnit

/** Once a day: the new catalogue, from our own files on GitHub, never from YouTube. */
class CatalogWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val visit = AppGraph.updateCatalogue()
        return if (visit is CatalogVisit.Later && runAttemptCount < 3) Result.retry() else Result.success()
    }

    companion object {
        const val NAME = "catalogue"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CatalogWorker>(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build())
                .setInitialDelay(10, TimeUnit.MINUTES) // never while the app is being discovered
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
