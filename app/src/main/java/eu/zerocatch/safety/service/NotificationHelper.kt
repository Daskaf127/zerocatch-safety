package eu.zerocatch.safety.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import eu.zerocatch.safety.MainActivity
import eu.zerocatch.safety.R

object NotificationHelper {
    const val CHANNEL_SOS = "sos"
    const val CHANNEL_TIMER = "timer"
    const val CHANNEL_TRIGGERS = "triggers"
    const val CHANNEL_CALL = "fake_call"
    const val CHANNEL_ALERTS = "alerts"

    const val ID_SOS = 1001
    const val ID_TIMER = 1002
    const val ID_TRIGGERS = 1003
    const val ID_CALL = 1004
    const val ID_SIREN = 1005

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channels = listOf(
            NotificationChannel(CHANNEL_SOS, context.getString(R.string.channel_sos), NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_TIMER, context.getString(R.string.channel_timer), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CHANNEL_TRIGGERS, context.getString(R.string.channel_triggers), NotificationManager.IMPORTANCE_LOW),
            NotificationChannel(CHANNEL_CALL, context.getString(R.string.channel_call), NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CHANNEL_ALERTS, context.getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_HIGH),
        )
        channels.forEach { channel ->
            channel.setShowBadge(false)
            manager.createNotificationChannel(channel)
        }
    }

    fun sosNotification(context: Context, duress: Boolean, testMode: Boolean): Notification {
        val title = when {
            duress -> context.getString(R.string.notification_idle_title)
            testMode -> context.getString(R.string.notification_sos_test_title)
            else -> context.getString(R.string.notification_sos_title)
        }
        val text = when {
            duress -> context.getString(R.string.notification_idle_text)
            testMode -> context.getString(R.string.notification_sos_test_text)
            else -> context.getString(R.string.notification_sos_text)
        }
        return base(context, CHANNEL_SOS, title, text, ongoing = true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
    }

    fun timerNotification(context: Context, remainingLabel: String): Notification {
        return base(
            context,
            CHANNEL_TIMER,
            context.getString(R.string.notification_timer_title),
            remainingLabel,
            ongoing = true,
        ).build()
    }

    fun triggerNotification(context: Context): Notification {
        return base(
            context,
            CHANNEL_TRIGGERS,
            context.getString(R.string.notification_triggers_title),
            context.getString(R.string.notification_triggers_text),
            ongoing = true,
        ).build()
    }

    fun sirenNotification(context: Context): Notification {
        return base(
            context,
            CHANNEL_ALERTS,
            context.getString(R.string.notification_siren_title),
            context.getString(R.string.notification_siren_text),
            ongoing = true,
        ).build()
    }

    fun fakeCallNotification(context: Context, fullScreen: PendingIntent, caller: String): Notification {
        return NotificationCompat.Builder(context, CHANNEL_CALL)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(caller)
            .setContentText(context.getString(R.string.fake_call_incoming))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .setAutoCancel(true)
            .setOngoing(true)
            .build()
    }

    private fun base(
        context: Context,
        channel: String,
        title: String,
        text: String,
        ongoing: Boolean,
    ): NotificationCompat.Builder {
        val launch = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(launch)
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setSilent(true)
    }
}
