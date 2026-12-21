package eu.zerocatch.safety

import android.app.Application
import eu.zerocatch.safety.data.SafetyRepository
import eu.zerocatch.safety.service.NotificationHelper
import eu.zerocatch.safety.service.SafetyController
import eu.zerocatch.safety.util.LocaleHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ZeroCatchApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        val repository = SafetyRepository.get(this)
        scope.launch {
            val settings = repository.currentSettings()
            val tag = settings.languageTag.ifBlank { LocaleHelper.deviceDefaultTag() }
            LocaleHelper.apply(tag)
            if (settings.onboardingComplete) {
                SafetyController.syncTriggers(this@ZeroCatchApp)
            }
        }
    }
}
