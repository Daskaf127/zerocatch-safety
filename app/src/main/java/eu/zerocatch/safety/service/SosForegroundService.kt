package eu.zerocatch.safety.service

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import eu.zerocatch.safety.R
import eu.zerocatch.safety.audio.SosAudioRecorder
import eu.zerocatch.safety.data.SafetyRepository
import eu.zerocatch.safety.data.SosRuntimeState
import eu.zerocatch.safety.domain.SafetyRules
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

class SosForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: SafetyRepository
    private lateinit var locationTracker: LocationTracker
    private lateinit var smsDispatcher: SmsDispatcher
    private lateinit var recorder: SosAudioRecorder
    private var loopJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        repository = SafetyRepository.get(this)
        locationTracker = LocationTracker(this)
        smsDispatcher = SmsDispatcher(this)
        recorder = SosAudioRecorder(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSos()
                return START_NOT_STICKY
            }
            ACTION_DURESS -> {
                scope.launch { markDuress() }
                return START_STICKY
            }
            else -> {
                val testMode = intent?.getBooleanExtra(EXTRA_TEST_MODE, false) ?: false
                promoteForeground(SosRuntimeState(active = true, testMode = testMode))
                startSos(testMode)
            }
        }
        return START_STICKY
    }

    private fun startSos(testMode: Boolean) {
        scope.launch {
            val settings = repository.currentSettings()
            val existing = repository.currentSos()
            val state = if (existing.active) {
                existing.copy(testMode = existing.testMode || testMode)
            } else {
                SosRuntimeState(
                    active = true,
                    duress = false,
                    testMode = testMode,
                    startedAtEpochMs = System.currentTimeMillis(),
                )
            }
            repository.setSosState(state)
            promoteForeground(state)
            maybeAlert(settings.silentSos || state.duress)
            maybeStartRecording(settings.audioRecording && !state.testMode)
            if (loopJob?.isActive != true) {
                loopJob = scope.launch { sosLoop() }
            }
        }
    }

    private suspend fun markDuress() {
        val current = repository.currentSos()
        if (!current.active) return
        val updated = current.copy(duress = true)
        repository.setSosState(updated)
        promoteForeground(updated)
    }

    private suspend fun sosLoop() {
        sendOnce()
        while (scope.isActive) {
            delay(SafetyRules.SOS_REPEAT_MS)
            val current = repository.currentSos()
            if (!current.active) break
            sendOnce()
        }
    }

    private suspend fun sendOnce() {
        val settings = repository.currentSettings()
        val current = repository.currentSos()
        if (!current.active) return
        val fix = locationTracker.currentFix()
        val maps = if (fix != null) {
            SmsComposer.mapsUrl(fix.latitude, fix.longitude)
        } else {
            getString(R.string.sms_location_unavailable)
        }
        val template = getString(R.string.sms_sos_template)
        val message = SmsComposer.sosMessage(template, maps)
        val error = if (current.testMode) {
            null
        } else {
            val report = smsDispatcher.send(settings.contacts, message)
            when {
                report.skippedPermission -> getString(R.string.error_sms_permission)
                report.sent == 0 -> getString(R.string.error_sms_failed)
                else -> null
            }
        }
        repository.setSosState(
            current.copy(
                lastLatitude = fix?.latitude,
                lastLongitude = fix?.longitude,
                lastSmsEpochMs = System.currentTimeMillis(),
                lastError = error,
            ),
        )
        promoteForeground(repository.currentSos())
    }

    private fun maybeStartRecording(enabled: Boolean) {
        if (!enabled) return
        val micGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!micGranted) return
        val file = recorder.start()
        if (file != null) {
            scope.launch {
                repository.setSosState(repository.currentSos().copy(recording = true))
            }
        }
    }

    private fun maybeAlert(silent: Boolean) {
        if (silent) return
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 80, 180), -1))
    }

    private fun promoteForeground(state: SosRuntimeState) {
        val notification = NotificationHelper.sosNotification(this, state.duress, state.testMode)
        val wantsMic = state.recording &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            if (wantsMic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            }
            startForeground(NotificationHelper.ID_SOS, notification, type)
        } else {
            startForeground(NotificationHelper.ID_SOS, notification)
        }
    }

    private fun stopSos() {
        loopJob?.cancel()
        recorder.stop()
        scope.launch {
            repository.setSosState(SosRuntimeState())
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        loopJob?.cancel()
        recorder.stop()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "eu.zerocatch.safety.SOS_START"
        const val ACTION_STOP = "eu.zerocatch.safety.SOS_STOP"
        const val ACTION_DURESS = "eu.zerocatch.safety.SOS_DURESS"
        const val EXTRA_TEST_MODE = "test_mode"
    }
}
