package com.aibuddy.util

import android.Manifest
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

/** Offers installation only for the APK this app requested and verified. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (id != UpdateManager.pendingDownloadId(context)) return

        val pending = goAsync()
        val executor = Executors.newSingleThreadExecutor()
        executor.execute {
            try {
                val uri = UpdateManager.verifiedDownload(context, id) ?: return@execute
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED) return@execute

                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = "buddy_updates"
                manager.createNotificationChannel(
                    NotificationChannel(channel, "App updates", NotificationManager.IMPORTANCE_DEFAULT)
                )
                val install = UpdateManager.installIntent(context, uri)
                val action = PendingIntent.getActivity(
                    context,
                    204,
                    install,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.notify(
                    204,
                    NotificationCompat.Builder(context, channel)
                        .setSmallIcon(android.R.drawable.stat_sys_download_done)
                        .setContentTitle("AI Buddy update ready")
                        .setContentText("Tap to install. Android may ask you to allow this source first.")
                        .setContentIntent(action)
                        .setAutoCancel(true)
                        .build()
                )
            } finally {
                pending.finish()
                executor.shutdown()
            }
        }
    }
}
