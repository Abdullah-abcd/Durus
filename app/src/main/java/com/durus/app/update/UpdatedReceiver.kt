package com.durus.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.durus.app.work.Notifier

/** Android tells the app it was just updated: confirm it with a notification (tap = reopen). */
class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) Notifier.updated(context)
    }
}
