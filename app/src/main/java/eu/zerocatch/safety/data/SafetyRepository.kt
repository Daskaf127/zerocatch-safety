package eu.zerocatch.safety.data

import android.content.Context
import eu.zerocatch.safety.domain.PhoneNumbers
import eu.zerocatch.safety.domain.PinHasher
import eu.zerocatch.safety.domain.RescueFriends
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.util.UUID

class SafetyRepository(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = SafetyPreferences(appContext)
    private val pinStore by lazy { SecurePinStore(appContext) }
    private val pinEpoch = MutableStateFlow(0)

    val settings: Flow<SafetySettings> = combine(preferences.settings, pinEpoch) { stored, _ ->
        stored.copy(
            realPinConfigured = pinStore.hasRealPin(),
            fakePinConfigured = pinStore.hasFakePin(),
        )
    }.flowOn(Dispatchers.IO)

    val sosState: Flow<SosRuntimeState> = preferences.sosState
    val homeSafeState: Flow<HomeSafeRuntimeState> = preferences.homeSafeState

    val snapshot: Flow<Pair<SafetySettings, SosRuntimeState>> = combine(settings, sosState) { settings, sos ->
        settings to sos
    }

    suspend fun currentSettings(): SafetySettings {
        return preferences.currentSettings().copy(
            realPinConfigured = pinStore.hasRealPin(),
            fakePinConfigured = pinStore.hasFakePin(),
        )
    }

    suspend fun currentSos(): SosRuntimeState = preferences.currentSos()

    suspend fun currentHomeSafe(): HomeSafeRuntimeState = preferences.currentHomeSafe()

    suspend fun updateSettings(transform: (SafetySettings) -> SafetySettings) {
        preferences.updateSettings(transform)
    }

    suspend fun saveRescueFriend(contact: EmergencyContact): EmergencyContact? {
        val prepared = RescueFriends.fromContact(contact) ?: RescueFriends.fromManual(contact.name, contact.phone)
            ?: return null
        preferences.updateSettings { it.copy(rescueFriend = prepared) }
        val stored = preferences.currentSettings().rescueFriend ?: return null
        return stored.takeIf {
            PhoneNumbers.normalize(it.phone) == PhoneNumbers.normalize(prepared.phone)
        }
    }

    suspend fun setSosState(state: SosRuntimeState) = preferences.setSosState(state)

    suspend fun setHomeSafeState(state: HomeSafeRuntimeState) = preferences.setHomeSafeState(state)

    suspend fun markLowBatterySent(sent: Boolean) = preferences.markLowBatterySent(sent)

    suspend fun wasLowBatterySent(): Boolean = preferences.wasLowBatterySent()

    fun saveRealPin(pin: String) {
        require(PinHasher.isValidPinFormat(pin))
        pinStore.setRealPin(pin)
        pinEpoch.value = pinEpoch.value + 1
    }

    fun saveFakePin(pin: String) {
        require(PinHasher.isValidPinFormat(pin))
        pinStore.setFakePin(pin)
        pinEpoch.value = pinEpoch.value + 1
    }

    fun clearFakePin() {
        pinStore.clearFakePin()
        pinEpoch.value = pinEpoch.value + 1
    }

    fun checkPin(pin: String): PinCheckResult = pinStore.check(pin)

    fun newContactId(): String = UUID.randomUUID().toString()

    companion object {
        @Volatile
        private var instance: SafetyRepository? = null

        fun get(context: Context): SafetyRepository {
            return instance ?: synchronized(this) {
                instance ?: SafetyRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
