package com.durus.app.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.durus.app.R
import com.durus.app.data.model.Video
import com.durus.app.ui.MainActivity

/** All notifications of the app in one place. */
object Notifier {
    private const val NEW_VIDEOS = "new_videos"
    private const val UPDATES = "updates"
    const val DOWNLOADS = "downloads"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(NEW_VIDEOS,
            context.getString(R.string.notif_channel_videos), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(DOWNLOADS,
            context.getString(R.string.downloads), NotificationManager.IMPORTANCE_LOW))
        nm.createNotificationChannel(NotificationChannel(UPDATES,
            context.getString(R.string.notif_channel_updates), NotificationManager.IMPORTANCE_HIGH))
    }

    fun newVideos(context: Context, videos: List<Video>) {
        if (videos.isEmpty()) return
        val title = if (videos.size == 1) videos[0].channelName
        else context.getString(R.string.new_videos, videos.size)
        val text = videos.take(5).joinToString("\n") { it.title }
        show(context, NEW_VIDEOS, 1001, title, text, openApp(context, videos.singleOrNull()?.id))
    }

    fun updateAvailable(context: Context, versionName: String) =
        show(context, UPDATES, 1002, context.getString(R.string.update_available, versionName),
            context.getString(R.string.notif_update_text), installNow(context))

    private fun installNow(context: Context): PendingIntent =
        PendingIntent.getActivity(context, 1005,
            Intent(context, MainActivity::class.java).setAction(ACTION_INSTALL_UPDATE)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    const val ACTION_INSTALL_UPDATE = "com.durus.app.INSTALL_UPDATE"

    /** Shown right after an update: the app closed to install, this says all went well. */
    fun updated(context: Context) =
        show(context, UPDATES, 1004, context.getString(R.string.notif_updated),
            context.getString(R.string.notif_updated_text), openApp(context, null))

    /** Android needs one tap to confirm the install: this notification is that tap. */
    fun confirmInstall(context: Context, confirm: Intent) {
        val pi = PendingIntent.getActivity(context, 1003, confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        show(context, UPDATES, 1003, context.getString(R.string.update_install), context.getString(R.string.notif_update_text), pi)
    }

    /** The lesson stopped while nobody was looking at the screen, and will not go on by itself. */
    fun lessonStopped(context: Context, title: String) = show(context, DOWNLOADS, 1006,
        title.ifEmpty { context.getString(R.string.app_name) }, context.getString(R.string.playback_error),
        PendingIntent.getActivity(context, 1006,
            Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_OPEN_PLAYING).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))

    private fun openApp(context: Context, videoId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (videoId != null) intent.action = Intent.ACTION_VIEW
        if (videoId != null) intent.data = android.net.Uri.parse("https://youtu.be/$videoId")
        return PendingIntent.getActivity(context, videoId.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun show(context: Context, channel: String, id: Int, title: String, text: String, tap: PendingIntent) {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(id, n)
        } catch (e: SecurityException) {
            // Notifications permission refused: nothing to do.
        }
    }
}
