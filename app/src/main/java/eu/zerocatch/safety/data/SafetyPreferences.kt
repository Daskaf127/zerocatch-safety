package eu.zerocatch.safety.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import eu.zerocatch.safety.domain.ContactJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.safetyDataStore by preferencesDataStore(name = "zerocatch_safety")

class SafetyPreferences(private val context: Context) {
    val settings: Flow<SafetySettings> = context.safetyDataStore.data.map { prefs ->
        prefs.toSettings()
    }

    val sosState: Flow<SosRuntimeState> = context.safetyDataStore.data.map { prefs ->
        prefs.toSosState()
    }

    val homeSafeState: Flow<HomeSafeRuntimeState> = context.safetyDataStore.data.map { prefs ->
        prefs.toHomeSafeState()
    }

    suspend fun currentSettings(): SafetySettings = settings.first()

    suspend fun currentSos(): SosRuntimeState = sosState.first()

    suspend fun currentHomeSafe(): HomeSafeRuntimeState = homeSafeState.first()

    suspend fun updateSettings(transform: (SafetySettings) -> SafetySettings) {
        context.safetyDataStore.edit { prefs ->
            val updated = transform(prefs.toSettings())
            prefs[Keys.ONBOARDING] = updated.onboardingComplete
            prefs[Keys.LANGUAGE] = updated.languageTag
            prefs[Keys.CONTACTS] = contactsToJson(updated.contacts)
            prefs[Keys.RESCUE] = updated.rescueFriend?.let { ContactJson.encode(it) } ?: ""
            prefs[Keys.HOME_MINUTES] = updated.homeSafeMinutes
            prefs[Keys.SILENT] = updated.silentSos
            prefs[Keys.LOW_BATTERY] = updated.lowBatteryAlert
            prefs[Keys.TRIGGERS] = updated.volumeShakeTrigger
            prefs[Keys.AUDIO] = updated.audioRecording
            prefs[Keys.DISGUISE] = updated.disguiseMode.name
            prefs[Keys.ICE] = iceToJson(updated.ice)
            prefs[Keys.CALLER] = updated.fakeCallerName
        }
    }

    suspend fun setSosState(state: SosRuntimeState) {
        context.safetyDataStore.edit { prefs ->
            prefs[Keys.SOS_ACTIVE] = state.active
            prefs[Keys.SOS_DURESS] = state.duress
            prefs[Keys.SOS_TEST] = state.testMode
            prefs[Keys.SOS_STARTED] = state.startedAtEpochMs
            state.lastLatitude?.let { prefs[Keys.SOS_LAT] = it } ?: prefs.remove(Keys.SOS_LAT)
            state.lastLongitude?.let { prefs[Keys.SOS_LON] = it } ?: prefs.remove(Keys.SOS_LON)
            state.lastSmsEpochMs?.let { prefs[Keys.SOS_SMS_AT] = it } ?: prefs.remove(Keys.SOS_SMS_AT)
            prefs[Keys.SOS_RECORDING] = state.recording
            prefs[Keys.SOS_ERROR] = state.lastError.orEmpty()
        }
    }

    suspend fun setHomeSafeState(state: HomeSafeRuntimeState) {
        context.safetyDataStore.edit { prefs ->
            prefs[Keys.HOME_ACTIVE] = state.active
            prefs[Keys.HOME_ENDS] = state.endsAtEpochMs
            prefs[Keys.HOME_RUNTIME_MINUTES] = state.minutes
        }
    }

    suspend fun markLowBatterySent(sent: Boolean) {
        context.safetyDataStore.edit { prefs ->
            prefs[Keys.LOW_BATTERY_SENT] = sent
        }
    }

    suspend fun wasLowBatterySent(): Boolean {
        return context.safetyDataStore.data.first()[Keys.LOW_BATTERY_SENT] ?: false
    }

    private fun Preferences.toSettings(): SafetySettings {
        return SafetySettings(
            onboardingComplete = this[Keys.ONBOARDING] ?: false,
            languageTag = this[Keys.LANGUAGE].orEmpty(),
            contacts = contactsFromJson(this[Keys.CONTACTS].orEmpty()),
            rescueFriend = decodeContact(this[Keys.RESCUE].orEmpty()),
            homeSafeMinutes = this[Keys.HOME_MINUTES] ?: 20,
            silentSos = this[Keys.SILENT] ?: false,
            lowBatteryAlert = this[Keys.LOW_BATTERY] ?: true,
            volumeShakeTrigger = this[Keys.TRIGGERS] ?: false,
            audioRecording = this[Keys.AUDIO] ?: false,
            disguiseMode = runCatching {
                DisguiseMode.valueOf(this[Keys.DISGUISE] ?: DisguiseMode.NORMAL.name)
            }.getOrDefault(DisguiseMode.NORMAL),
            ice = iceFromJson(this[Keys.ICE].orEmpty()),
            fakeCallerName = this[Keys.CALLER].orEmpty(),
        )
    }

    private fun Preferences.toSosState(): SosRuntimeState {
        return SosRuntimeState(
            active = this[Keys.SOS_ACTIVE] ?: false,
            duress = this[Keys.SOS_DURESS] ?: false,
            testMode = this[Keys.SOS_TEST] ?: false,
            startedAtEpochMs = this[Keys.SOS_STARTED] ?: 0L,
            lastLatitude = this[Keys.SOS_LAT],
            lastLongitude = this[Keys.SOS_LON],
            lastSmsEpochMs = this[Keys.SOS_SMS_AT],
            recording = this[Keys.SOS_RECORDING] ?: false,
            lastError = this[Keys.SOS_ERROR]?.ifBlank { null },
        )
    }

    private fun Preferences.toHomeSafeState(): HomeSafeRuntimeState {
        return HomeSafeRuntimeState(
            active = this[Keys.HOME_ACTIVE] ?: false,
            endsAtEpochMs = this[Keys.HOME_ENDS] ?: 0L,
            minutes = this[Keys.HOME_RUNTIME_MINUTES] ?: 20,
        )
    }

    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding")
        val LANGUAGE = stringPreferencesKey("language")
        val CONTACTS = stringPreferencesKey("contacts")
        val RESCUE = stringPreferencesKey("rescue")
        val HOME_MINUTES = intPreferencesKey("home_minutes")
        val SILENT = booleanPreferencesKey("silent")
        val LOW_BATTERY = booleanPreferencesKey("low_battery")
        val TRIGGERS = booleanPreferencesKey("triggers")
        val AUDIO = booleanPreferencesKey("audio")
        val DISGUISE = stringPreferencesKey("disguise")
        val ICE = stringPreferencesKey("ice")
        val CALLER = stringPreferencesKey("caller")
        val SOS_ACTIVE = booleanPreferencesKey("sos_active")
        val SOS_DURESS = booleanPreferencesKey("sos_duress")
        val SOS_TEST = booleanPreferencesKey("sos_test")
        val SOS_STARTED = longPreferencesKey("sos_started")
        val SOS_LAT = doublePreferencesKey("sos_lat")
        val SOS_LON = doublePreferencesKey("sos_lon")
        val SOS_SMS_AT = longPreferencesKey("sos_sms_at")
        val SOS_RECORDING = booleanPreferencesKey("sos_recording")
        val SOS_ERROR = stringPreferencesKey("sos_error")
        val HOME_ACTIVE = booleanPreferencesKey("home_active")
        val HOME_ENDS = longPreferencesKey("home_ends")
        val HOME_RUNTIME_MINUTES = intPreferencesKey("home_runtime_minutes")
        val LOW_BATTERY_SENT = booleanPreferencesKey("low_battery_sent")
    }

    companion object {
        fun contactsToJson(contacts: List<EmergencyContact>): String {
            val array = JSONArray()
            contacts.forEach { array.put(JSONObject(ContactJson.encode(it))) }
            return array.toString()
        }

        fun contactsFromJson(raw: String): List<EmergencyContact> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        decodeContact(array.getJSONObject(i).toString())?.let { add(it) }
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun contactToJson(contact: EmergencyContact): String = ContactJson.encode(contact)

        fun contactFromJson(raw: String): EmergencyContact? = decodeContact(raw)

        private fun decodeContact(raw: String): EmergencyContact? {
            ContactJson.decode(raw)?.let { return it }
            if (raw.isBlank()) return null
            return runCatching {
                val obj = JSONObject(raw)
                val phone = obj.optString("phone")
                if (phone.isBlank()) return@runCatching null
                EmergencyContact(
                    id = obj.optString("id"),
                    name = obj.optString("name"),
                    phone = phone,
                )
            }.getOrNull()
        }

        fun iceToJson(card: IceCard): String {
            return JSONObject()
                .put("fullName", card.fullName)
                .put("bloodType", card.bloodType)
                .put("allergies", card.allergies)
                .put("medications", card.medications)
                .put("conditions", card.conditions)
                .put("emergencyName", card.emergencyName)
                .put("emergencyPhone", card.emergencyPhone)
                .put("notes", card.notes)
                .toString()
        }

        fun iceFromJson(raw: String): IceCard {
            if (raw.isBlank()) return IceCard()
            return runCatching {
                val obj = JSONObject(raw)
                IceCard(
                    fullName = obj.optString("fullName"),
                    bloodType = obj.optString("bloodType"),
                    allergies = obj.optString("allergies"),
                    medications = obj.optString("medications"),
                    conditions = obj.optString("conditions"),
                    emergencyName = obj.optString("emergencyName"),
                    emergencyPhone = obj.optString("emergencyPhone"),
                    notes = obj.optString("notes"),
                )
            }.getOrDefault(IceCard())
        }
    }
}
