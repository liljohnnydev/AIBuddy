package com.aibuddy.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import java.util.*

class BuddyNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val name = inputData.getString("user_name") ?: "friend"
        val message = getContextualMessage(name)

        sendNotification(message)

        return Result.success()
    }

    private fun sendNotification(message: String) {
        val channelId = "buddy_notifications"
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "AI Buddy Notifications", NotificationManager.IMPORTANCE_DEFAULT)
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle("AI Buddy 🤍")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun getContextualMessage(name: String): String {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        return when (hour) {
            in 6..10 -> listOf(
                "Good morning $name ☀️",
                "Gentle start today?",
                "Ready for the day, $name?"
            ).random()

            in 11..16 -> listOf(
                "Need a little reset, $name?",
                "Hydration + cuddle break?",
                "How is your afternoon going?"
            ).random()

            in 17..21 -> listOf(
                "Long day? I'm here.",
                "Want to vent tonight, $name?",
                "Evenings can be hard. Need company?"
            ).random()

            else -> listOf(
                "Time to unwind, $name 🌙",
                "Need sleepy comfort?",
                "I'm here for you, even late at night."
            ).random()
        }
    }
}
