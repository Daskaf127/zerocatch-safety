package eu.zerocatch.safety.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.zerocatch.safety.audio.SosAudioRecorder
import eu.zerocatch.safety.data.DisguiseMode
import eu.zerocatch.safety.data.EmergencyContact
import eu.zerocatch.safety.data.HomeSafeRuntimeState
import eu.zerocatch.safety.data.IceCard
import eu.zerocatch.safety.data.PinCheckResult
import eu.zerocatch.safety.data.SafetyRepository
import eu.zerocatch.safety.data.SafetySettings
import eu.zerocatch.safety.data.SosRuntimeState
import eu.zerocatch.safety.disguise.DisguiseManager
import eu.zerocatch.safety.domain.PhoneNumbers
import eu.zerocatch.safety.domain.PinHasher
import eu.zerocatch.safety.domain.RescueFriends
import eu.zerocatch.safety.domain.SafetyRules
import eu.zerocatch.safety.domain.SmsComposer
import eu.zerocatch.safety.location.LocationTracker
import eu.zerocatch.safety.service.SafetyController
import eu.zerocatch.safety.service.SirenForegroundService
import eu.zerocatch.safety.sms.SmsDispatcher
import eu.zerocatch.safety.util.LocaleHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class SmsComposerRequest(
    val phones: List<String>,
    val body: String,
)

data class SafetyUiState(
    val settings: SafetySettings = SafetySettings(),
    val sos: SosRuntimeState = SosRuntimeState(),
    val homeSafe: HomeSafeRuntimeState = HomeSafeRuntimeState(),
    val sirenActive: Boolean = false,
    val message: String? = null,
    val recordings: List<File> = emptyList(),
    val smsPermissionHelp: Boolean = false,
    val smsComposer: SmsComposerRequest? = null,
)

class SafetyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SafetyRepository.get(application)
    private val sms = SmsDispatcher(application)
    private val recorder = SosAudioRecorder(application)
    private val location = LocationTracker(application)
    private val message = MutableStateFlow<String?>(null)
    private val siren = MutableStateFlow(SirenForegroundService.isRunning)
    private val recordings = MutableStateFlow(recorder.listRecordings())
    private val smsPermissionHelp = MutableStateFlow(false)
    private val smsComposer = MutableStateFlow<SmsComposerRequest?>(null)

    val uiState: StateFlow<SafetyUiState> = combine(
        repository.settings,
        repository.sosState,
        repository.homeSafeState,
        siren,
        combine(message, recordings, smsPermissionHelp, smsComposer) { msg, files, help, composer ->
            ExtraUi(msg, files, help, composer)
        },
    ) { settings, sos, home, sirenActive, extra ->
        SafetyUiState(
            settings = settings,
            sos = sos,
            homeSafe = home,
            sirenActive = sirenActive,
            message = extra.message,
            recordings = extra.recordings,
            smsPermissionHelp = extra.smsPermissionHelp,
            smsComposer = extra.smsComposer,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SafetyUiState())

    fun clearMessage() {
        message.value = null
    }

    fun showMessage(text: String) {
        message.value = text
    }

    fun refreshRecordings() {
        recordings.value = recorder.listRecordings()
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(languageTag = tag) }
            LocaleHelper.apply(tag)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(onboardingComplete = true) }
            SafetyController.syncTriggers(getApplication())
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(onboardingComplete = false) }
        }
    }

    fun saveContacts(contacts: List<EmergencyContact>, rescue: EmergencyContact?) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(contacts = contacts.take(SafetyRules.MAX_CONTACTS), rescueFriend = rescue) }
        }
    }

    fun addOrUpdateContact(contact: EmergencyContact) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val next = current.contacts.filterNot { it.id == contact.id } + contact
                current.copy(contacts = next.take(SafetyRules.MAX_CONTACTS))
            }
        }
    }

    fun removeContact(id: String) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(contacts = it.contacts.filterNot { contact -> contact.id == id }) }
        }
    }

    fun setRescueFriend(contact: EmergencyContact?) {
        viewModelScope.launch {
            if (contact == null) {
                repository.updateSettings { it.copy(rescueFriend = null) }
            } else {
                repository.saveRescueFriend(contact)
            }
        }
    }

    fun saveRescueFriend(contact: EmergencyContact, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val stored = runCatching { repository.saveRescueFriend(contact) }.getOrNull()
            onResult(stored != null)
        }
    }

    fun selectRescueFriend(contactId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val selected = RescueFriends.select(repository.currentSettings().contacts, contactId)
            val stored = selected?.let { runCatching { repository.saveRescueFriend(it) }.getOrNull() }
            onResult(stored != null)
        }
    }

    fun setHomeSafeMinutes(minutes: Int) {
        if (!SafetyRules.isHomeSafeMinutes(minutes)) return
        viewModelScope.launch {
            repository.updateSettings { it.copy(homeSafeMinutes = minutes) }
        }
    }

    fun setSilent(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(silentSos = enabled) } }
    }

    fun setLowBattery(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(lowBatteryAlert = enabled) }
            SafetyController.syncTriggers(getApplication())
        }
    }

    fun setTriggers(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(volumeShakeTrigger = enabled) }
            SafetyController.syncTriggers(getApplication())
        }
    }

    fun setAudioRecording(enabled: Boolean) {
        viewModelScope.launch { repository.updateSettings { it.copy(audioRecording = enabled) } }
    }

    fun setDisguise(mode: DisguiseMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(disguiseMode = mode) }
            DisguiseManager.apply(getApplication(), mode)
        }
    }

    fun setIce(card: IceCard) {
        viewModelScope.launch { repository.updateSettings { it.copy(ice = card) } }
    }

    fun setCallerName(name: String) {
        viewModelScope.launch { repository.updateSettings { it.copy(fakeCallerName = name) } }
    }

    fun savePins(realPin: String, fakePin: String?, onResult: (String?) -> Unit) {
        if (!PinHasher.isValidPinFormat(realPin)) {
            onResult("invalid_pin")
            return
        }
        if (!fakePin.isNullOrBlank()) {
            if (!PinHasher.isValidPinFormat(fakePin)) {
                onResult("invalid_pin")
                return
            }
            if (fakePin == realPin) {
                onResult("pins_must_differ")
                return
            }
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    if (!fakePin.isNullOrBlank()) {
                        repository.saveFakePin(fakePin)
                    } else {
                        repository.clearFakePin()
                    }
                    repository.saveRealPin(realPin)
                    null
                } catch (_: Exception) {
                    "pin_save_failed"
                }
            }
            onResult(result)
        }
    }

    fun stopTestSos() {
        SafetyController.stopSos(getApplication())
    }

    fun startSos(testMode: Boolean) {
        viewModelScope.launch {
            val settings = repository.currentSettings()
            if (!testMode && (settings.contacts.isEmpty() || !settings.realPinConfigured)) {
                message.value = getApplication<Application>().getString(eu.zerocatch.safety.R.string.error_setup_incomplete)
                return@launch
            }
            if (!testMode && !sms.hasPermission()) {
                smsPermissionHelp.value = true
                smsComposer.value = SmsComposerRequest(
                    phones = settings.contacts.map { it.phone },
                    body = sosComposerBody(),
                )
            }
            SafetyController.startSos(getApplication(), testMode)
        }
    }

    fun handlePin(pin: String, testMode: Boolean): PinCheckResult {
        val result = runCatching { repository.checkPin(pin) }.getOrDefault(PinCheckResult.INVALID)
        when (result) {
            PinCheckResult.REAL -> SafetyController.stopSos(getApplication())
            PinCheckResult.FAKE -> SafetyController.enterDuress(getApplication())
            PinCheckResult.INVALID -> Unit
        }
        if (testMode && result == PinCheckResult.REAL) {
            SafetyController.stopSos(getApplication())
        }
        return result
    }

    fun startHomeSafe(minutes: Int) {
        SafetyController.startHomeSafe(getApplication(), minutes)
    }

    fun checkInHomeSafe() {
        SafetyController.checkInHomeSafe(getApplication())
    }

    fun sendCallMe(template: String, missingFriend: String, sent: String, failed: String) {
        viewModelScope.launch {
            val friend = repository.currentSettings().rescueFriend
            if (friend == null || !PhoneNumbers.isValid(friend.phone)) {
                message.value = missingFriend
                return@launch
            }
            if (!sms.hasPermission()) {
                smsPermissionHelp.value = true
                smsComposer.value = SmsComposerRequest(listOf(friend.phone), template)
                return@launch
            }
            val report = sms.send(listOf(friend), template)
            message.value = if (report.sent > 0) sent else failed
        }
    }

    fun onSmsPermissionDenied() {
        smsPermissionHelp.value = true
    }

    fun dismissSmsPermissionHelp() {
        smsPermissionHelp.value = false
    }

    fun clearSmsComposer() {
        smsComposer.value = null
    }

    fun refreshSmsPermission() {
        if (sms.hasPermission()) {
            smsPermissionHelp.value = false
        }
    }

    private fun sosComposerBody(): String {
        val app = getApplication<Application>()
        val fix = location.lastKnown()
        val locationText = if (fix != null) {
            SmsComposer.mapsUrl(fix.latitude, fix.longitude)
        } else {
            app.getString(eu.zerocatch.safety.R.string.sms_location_unavailable)
        }
        return SmsComposer.sosMessage(app.getString(eu.zerocatch.safety.R.string.sms_sos_template), locationText)
    }

    fun scheduleFakeCall(caller: String) {
        SafetyController.scheduleFakeCall(getApplication(), caller)
    }

    fun toggleSiren() {
        if (SirenForegroundService.isRunning) {
            SafetyController.stopSiren(getApplication())
            siren.value = false
        } else {
            SafetyController.startSiren(getApplication())
            siren.value = true
        }
    }

    fun refreshSiren() {
        siren.value = SirenForegroundService.isRunning
    }

    fun newContactId(): String = repository.newContactId()

    private data class ExtraUi(
        val message: String?,
        val recordings: List<File>,
        val smsPermissionHelp: Boolean,
        val smsComposer: SmsComposerRequest?,
    )
}
