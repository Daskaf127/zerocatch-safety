package eu.zerocatch.safety.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import eu.zerocatch.safety.domain.SafetyRules
import eu.zerocatch.safety.ui.fakecall.FakeCallActivity

object FakeCallScheduler {
    fun schedule(context: Context, callerName: String) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pending = pendingIntent(context, callerName)
        val triggerAt = System.currentTimeMillis() + SafetyRules.FAKE_CALL_DELAY_MS
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarm.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        } else {
            alarm.set(AlarmManager.RTC_WAKEUP, triggerAt, pending)
        }
    }

    private fun pendingIntent(context: Context, callerName: String): PendingIntent {
        val intent = Intent(context, FakeCallReceiver::class.java).apply {
            action = ACTION_FIRE
            putExtra(FakeCallActivity.EXTRA_CALLER, callerName)
        }
        return PendingIntent.getBroadcast(
            context,
            42,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    const val ACTION_FIRE = "eu.zerocatch.safety.FAKE_CALL"
}

class FakeCallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val caller = intent.getStringExtra(FakeCallActivity.EXTRA_CALLER).orEmpty()
        NotificationHelper.ensureChannels(context)
        val fullScreen = PendingIntent.getActivity(
            context,
            43,
            Intent(context, FakeCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(FakeCallActivity.EXTRA_CALLER, caller)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        manager.notify(
            NotificationHelper.ID_CALL,
            NotificationHelper.fakeCallNotification(context, fullScreen, caller.ifBlank { "Mom" }),
        )
        SafetyController.openFakeCall(context, caller)
    }
}
