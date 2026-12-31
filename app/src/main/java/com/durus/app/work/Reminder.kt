package com.durus.app.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.durus.app.R
import com.durus.app.core.AppGraph
import com.durus.app.core.AppLocale
import com.durus.app.data.userdb.toEntry
import com.durus.app.ui.MainActivity
import com.durus.app.ui2.Ui2Switch
import com.durus.app.ui2.data.Moment
import com.durus.app.ui2.data.Ui2Graph
import com.durus.core.progress.Progress
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** « Rappel »: one notification a day at the chosen moment, never a second one, and none when the day is already done. */
object Reminder {
    private const val NAME = "reminder"
    private const val DUE = "due"
    /** Android may be late (phone asleep or off): after that, it is not the right moment any more. */
    private const val LATE_MS = 3 * 3_600_000L

    /** The next time, by the clock on the wall: a change of hour or a journey moves nothing. */
    fun next(now: ZonedDateTime, moment: Moment): ZonedDateTime {
        fun on(days: Long) = now.toLocalDate().plusDays(days).atTime(moment.hour, moment.minute).atZone(now.zone)
        return on(0).takeIf { it > now } ?: on(1)
    }

    fun rightMoment(due: Long, now: Long) = now - due in -60_000..LATE_MS

    fun set(context: Context, on: Boolean, moment: Moment) {
        val work = WorkManager.getInstance(context)
        if (on) work.enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, request(moment)) else work.cancelUniqueWork(NAME)
    }

    private fun request(moment: Moment) = ZonedDateTime.now(ZoneId.systemDefault()).let { now ->
        val due = next(now, moment)
        OneTimeWorkRequestBuilder<Work>().setInputData(workDataOf(DUE to due.toInstant().toEpochMilli()))
            .setInitialDelay(due.toInstant().toEpochMilli() - now.toInstant().toEpochMilli(), TimeUnit.MILLISECONDS).build()
    }

    class Work(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val choices = Ui2Graph.choices.choices.first()
            // Turned off, or back in the old interface: it stops there. The new one sets it again when it opens.
            if (!choices.reminder || !Ui2Switch.isOn(AppGraph.settings.current.trialVersions, AppGraph.settingsStore.current().shell)) return Result.success()
            val now = System.currentTimeMillis()
            if (rightMoment(inputData.getLong(DUE, 0), now) && !doneToday(now)) show(AppLocale.wrap(applicationContext))
            // After this one, not at its place: it would stop itself.
            WorkManager.getInstance(applicationContext).enqueueUniqueWork(NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request(choices.moment))
            return Result.success()
        }

        private suspend fun doneToday(now: Long): Boolean {
            val db = withTimeoutOrNull(20_000) { AppGraph.userData.filterNotNull().first() }?.db ?: return false
            return Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate() in Progress(db.user().journal().first().mapNotNull { it.toEntry() }).doneDays
        }
    }

    private fun show(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(NAME, context.getString(R.string.ui2_set_reminder), NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(context, 1010, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, NAME).setSmallIcon(R.drawable.ic_launcher_monochrome).setContentTitle(context.getString(R.string.ui2_set_reminder_title))
            .setContentText(context.getString(R.string.ui2_set_reminder_body)).setContentIntent(open).setAutoCancel(true).build()
        try {
            manager.notify(1010, n)
        } catch (_: SecurityException) {
            // Refused in the settings of Android a moment ago.
        }
    }
}
