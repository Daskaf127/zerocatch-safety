package eu.zerocatch.safety.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import eu.zerocatch.safety.R
import eu.zerocatch.safety.data.SafetyRepository
import eu.zerocatch.safety.domain.SafetyRules
import eu.zerocatch.safety.domain.SmsComposer
import eu.zerocatch.safety.location.LocationTracker
import eu.zerocatch.safety.sms.SmsDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class TriggerMonitorService : Service(), SensorEventListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: SafetyRepository
    private var sensorManager: SensorManager? = null
    private var lastShakeAt = 0L
    private var shakeCount = 0
    private val volumeTimes = ArrayDeque<Long>()

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level < 0 || scale <= 0) return
            val percent = (level * 100) / scale
            scope.launch { maybeSendLowBattery(percent) }
        }
    }

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != VOLUME_CHANGED) return
            scope.launch {
                if (!repository.currentSettings().volumeShakeTrigger) return@launch
                val now = System.currentTimeMillis()
                volumeTimes.addLast(now)
                while (volumeTimes.isNotEmpty() && now - volumeTimes.first() > 3_000L) {
                    volumeTimes.removeFirst()
                }
                if (volumeTimes.size >= 5) {
                    volumeTimes.clear()
                    SafetyController.startSos(this@TriggerMonitorService, testMode = false)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        repository = SafetyRepository.get(this)
        sensorManager = getSystemService(SensorManager::class.java)
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this,
            volumeReceiver,
            IntentFilter(VOLUME_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        promote()
        scope.launch {
            val settings = repository.currentSettings()
            if (settings.volumeShakeTrigger) {
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { sensor ->
                    sensorManager?.registerListener(this@TriggerMonitorService, sensor, SensorManager.SENSOR_DELAY_UI)
                }
            } else {
                sensorManager?.unregisterListener(this@TriggerMonitorService)
            }
            if (!settings.volumeShakeTrigger && !settings.lowBatteryAlert) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun promote() {
        val notification = NotificationHelper.triggerNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ID_TRIGGERS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NotificationHelper.ID_TRIGGERS, notification)
        }
    }

    private suspend fun maybeSendLowBattery(percent: Int) {
        val settings = repository.currentSettings()
        if (!settings.lowBatteryAlert) return
        if (percent > SafetyRules.LOW_BATTERY_PERCENT) {
            if (percent >= 20) repository.markLowBatterySent(false)
            return
        }
        if (repository.wasLowBatterySent()) return
        val tracker = LocationTracker(this)
        val fix = tracker.lastKnown() ?: tracker.currentFix(8_000L)
        val maps = if (fix != null) {
            SmsComposer.mapsUrl(fix.latitude, fix.longitude)
        } else {
            getString(R.string.sms_location_unavailable)
        }
        val message = SmsComposer.lowBatteryMessage(getString(R.string.sms_low_battery_template), maps)
        SmsDispatcher(this).send(settings.contacts, message)
        repository.markLowBatterySent(true)
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val g = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
        if (g < 2.4) return
        val now = System.currentTimeMillis()
        if (now - lastShakeAt > 1_200L) shakeCount = 0
        lastShakeAt = now
        shakeCount += 1
        if (shakeCount >= 3) {
            shakeCount = 0
            SafetyController.startSos(this, testMode = false)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(volumeReceiver) }
        sensorManager?.unregisterListener(this)
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "eu.zerocatch.safety.TRIGGER_START"
        const val ACTION_STOP = "eu.zerocatch.safety.TRIGGER_STOP"
        private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    }
}
