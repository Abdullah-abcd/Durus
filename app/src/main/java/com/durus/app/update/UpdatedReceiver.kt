package com.durus.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.durus.app.work.Notifier

/**
 * Android tells the app it was just updated: reopen it by itself.
 * Android 10+ lets an app reopen from the background only with "display over other apps" (asked once,
 * in Settings) — otherwise a notification "Durus is up to date" opens it with one tap.
 */
class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val allowed = android.os.Build.VERSION.SDK_INT < 29 || android.provider.Settings.canDrawOverlays(context)
        val reopened = allowed && runCatching {
            context.startActivity(
                Intent(context, com.durus.app.ui.MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }.isSuccess
        if (!reopened) Notifier.updated(context)
    }
}
