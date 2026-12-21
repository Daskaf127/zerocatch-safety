package eu.zerocatch.safety.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import eu.zerocatch.safety.R
import eu.zerocatch.safety.data.HomeSafeRuntimeState
import eu.zerocatch.safety.data.SafetyRepository
import eu.zerocatch.safety.domain.SmsComposer
import eu.zerocatch.safety.location.LocationTracker
import eu.zerocatch.safety.sms.SmsDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HomeSafeForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: SafetyRepository
    private var tickJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        repository = SafetyRepository.get(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CHECK_IN -> checkIn()
            else -> {
                val minutes = intent?.getIntExtra(EXTRA_MINUTES, 20) ?: 20
                promote(minutesLabel(minutes * 60))
                startTimer(minutes)
            }
        }
        return START_STICKY
    }

    private fun startTimer(minutes: Int) {
        val endsAt = System.currentTimeMillis() + minutes * 60_000L
        scope.launch {
            repository.setHomeSafeState(
                HomeSafeRuntimeState(active = true, endsAtEpochMs = endsAt, minutes = minutes),
            )
        }
        promote(minutesLabel(minutes * 60))
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val remaining = ((endsAt - System.currentTimeMillis()) / 1000L).toInt()
                if (remaining <= 0) {
                    expire()
                    break
                }
                promote(minutesLabel(remaining))
                delay(1_000L)
            }
        }
    }

    private fun checkIn() {
        tickJob?.cancel()
        scope.launch {
            repository.setHomeSafeState(HomeSafeRuntimeState())
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun expire() {
        val settings = repository.currentSettings()
        val tracker = LocationTracker(this)
        val fix = tracker.currentFix() ?: tracker.lastKnown()
        val maps = if (fix != null) {
            SmsComposer.mapsUrl(fix.latitude, fix.longitude)
        } else {
            getString(R.string.sms_location_unavailable)
        }
        val message = SmsComposer.homeSafeExpiredMessage(getString(R.string.sms_home_expired_template), maps)
        SmsDispatcher(this).send(settings.contacts, message)
        repository.setHomeSafeState(HomeSafeRuntimeState())
        SafetyController.startSos(this, testMode = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun promote(label: String) {
        val notification = NotificationHelper.timerNotification(this, label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ID_TIMER,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NotificationHelper.ID_TIMER, notification)
        }
    }

    private fun minutesLabel(totalSeconds: Int): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return getString(R.string.home_safe_remaining, minutes, seconds)
    }

    override fun onDestroy() {
        tickJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "eu.zerocatch.safety.HOME_START"
        const val ACTION_CHECK_IN = "eu.zerocatch.safety.HOME_CHECK_IN"
        const val EXTRA_MINUTES = "minutes"
    }
}
