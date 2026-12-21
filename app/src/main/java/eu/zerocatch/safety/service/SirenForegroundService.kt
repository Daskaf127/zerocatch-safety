package eu.zerocatch.safety.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.IBinder
import eu.zerocatch.safety.audio.SirenPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SirenForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val player = SirenPlayer()
    private var strobeJob: Job? = null
    private var torchOn = false
    private var cameraId: String? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        cameraId = findFlashCamera()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSiren()
            return START_NOT_STICKY
        }
        promote()
        player.start()
        startStrobe()
        isRunning = true
        return START_STICKY
    }

    private fun promote() {
        val notification = NotificationHelper.sirenNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.ID_SIREN,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NotificationHelper.ID_SIREN, notification)
        }
    }

    private fun startStrobe() {
        strobeJob?.cancel()
        strobeJob = scope.launch {
            val manager = getSystemService(CameraManager::class.java)
            val id = cameraId ?: return@launch
            while (isActive) {
                torchOn = !torchOn
                runCatching { manager.setTorchMode(id, torchOn) }
                delay(180L)
            }
        }
    }

    private fun stopSiren() {
        strobeJob?.cancel()
        player.stop()
        cameraId?.let { id ->
            runCatching { getSystemService(CameraManager::class.java).setTorchMode(id, false) }
        }
        isRunning = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun findFlashCamera(): String? {
        val manager = getSystemService(CameraManager::class.java)
        return manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }

    override fun onDestroy() {
        strobeJob?.cancel()
        player.stop()
        scope.cancel()
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "eu.zerocatch.safety.SIREN_START"
        const val ACTION_STOP = "eu.zerocatch.safety.SIREN_STOP"

        @Volatile
        var isRunning: Boolean = false
            private set
    }
}
