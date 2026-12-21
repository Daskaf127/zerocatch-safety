package eu.zerocatch.safety.service

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import eu.zerocatch.safety.data.SafetyRepository
import eu.zerocatch.safety.ui.fakecall.FakeCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object SafetyController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun startSos(context: Context, testMode: Boolean = false) {
        val intent = Intent(context, SosForegroundService::class.java).apply {
            action = SosForegroundService.ACTION_START
            putExtra(SosForegroundService.EXTRA_TEST_MODE, testMode)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun stopSos(context: Context) {
        val intent = Intent(context, SosForegroundService::class.java).apply {
            action = SosForegroundService.ACTION_STOP
        }
        context.startService(intent)
    }

    fun enterDuress(context: Context) {
        val intent = Intent(context, SosForegroundService::class.java).apply {
            action = SosForegroundService.ACTION_DURESS
        }
        context.startService(intent)
    }

    fun startHomeSafe(context: Context, minutes: Int) {
        val intent = Intent(context, HomeSafeForegroundService::class.java).apply {
            action = HomeSafeForegroundService.ACTION_START
            putExtra(HomeSafeForegroundService.EXTRA_MINUTES, minutes)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun checkInHomeSafe(context: Context) {
        val intent = Intent(context, HomeSafeForegroundService::class.java).apply {
            action = HomeSafeForegroundService.ACTION_CHECK_IN
        }
        context.startService(intent)
    }

    fun startSiren(context: Context) {
        ContextCompat.startForegroundService(
            context,
            Intent(context, SirenForegroundService::class.java).setAction(SirenForegroundService.ACTION_START),
        )
    }

    fun stopSiren(context: Context) {
        context.startService(
            Intent(context, SirenForegroundService::class.java).setAction(SirenForegroundService.ACTION_STOP),
        )
    }

    fun syncTriggers(context: Context) {
        scope.launch {
            val settings = SafetyRepository.get(context).currentSettings()
            if (settings.volumeShakeTrigger || settings.lowBatteryAlert) {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, TriggerMonitorService::class.java).setAction(TriggerMonitorService.ACTION_START),
                )
            } else {
                context.startService(
                    Intent(context, TriggerMonitorService::class.java).setAction(TriggerMonitorService.ACTION_STOP),
                )
            }
        }
    }

    fun scheduleFakeCall(context: Context, callerName: String) {
        FakeCallScheduler.schedule(context, callerName)
    }

    fun openFakeCall(context: Context, callerName: String) {
        val intent = Intent(context, FakeCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(FakeCallActivity.EXTRA_CALLER, callerName)
        }
        context.startActivity(intent)
    }

    fun restoreAfterBoot(context: Context) {
        scope.launch {
            val repo = SafetyRepository.get(context)
            val sos = repo.currentSos()
            val home = repo.currentHomeSafe()
            if (sos.active) startSos(context, sos.testMode)
            if (home.active && home.endsAtEpochMs > System.currentTimeMillis()) {
                val remainingMinutes = ((home.endsAtEpochMs - System.currentTimeMillis()) / 60_000L)
                    .toInt()
                    .coerceAtLeast(1)
                startHomeSafe(context, remainingMinutes)
            } else if (home.active) {
                startSos(context, testMode = false)
                repo.setHomeSafeState(home.copy(active = false))
            }
            syncTriggers(context)
        }
    }

    fun canStartForeground(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
}
