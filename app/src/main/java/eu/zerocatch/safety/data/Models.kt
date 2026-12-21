package eu.zerocatch.safety.data

enum class DisguiseMode {
    NORMAL,
    WEATHER,
    NOTES,
}

enum class PinCheckResult {
    REAL,
    FAKE,
    INVALID,
}

data class EmergencyContact(
    val id: String,
    val name: String,
    val phone: String,
)

data class IceCard(
    val fullName: String = "",
    val bloodType: String = "",
    val allergies: String = "",
    val medications: String = "",
    val conditions: String = "",
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val notes: String = "",
)

data class SafetySettings(
    val onboardingComplete: Boolean = false,
    val languageTag: String = "",
    val contacts: List<EmergencyContact> = emptyList(),
    val rescueFriend: EmergencyContact? = null,
    val homeSafeMinutes: Int = 20,
    val silentSos: Boolean = false,
    val lowBatteryAlert: Boolean = true,
    val volumeShakeTrigger: Boolean = false,
    val audioRecording: Boolean = false,
    val disguiseMode: DisguiseMode = DisguiseMode.NORMAL,
    val ice: IceCard = IceCard(),
    val fakeCallerName: String = "",
    val realPinConfigured: Boolean = false,
    val fakePinConfigured: Boolean = false,
)

data class SosRuntimeState(
    val active: Boolean = false,
    val duress: Boolean = false,
    val testMode: Boolean = false,
    val startedAtEpochMs: Long = 0L,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val lastSmsEpochMs: Long? = null,
    val recording: Boolean = false,
    val lastError: String? = null,
)

data class HomeSafeRuntimeState(
    val active: Boolean = false,
    val endsAtEpochMs: Long = 0L,
    val minutes: Int = 20,
)

data class AppRuntimeState(
    val sos: SosRuntimeState = SosRuntimeState(),
    val homeSafe: HomeSafeRuntimeState = HomeSafeRuntimeState(),
    val sirenActive: Boolean = false,
    val fakeCallPending: Boolean = false,
)
