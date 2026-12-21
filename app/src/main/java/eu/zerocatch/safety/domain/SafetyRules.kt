package eu.zerocatch.safety.domain

object SafetyRules {
    const val SOS_HOLD_MS = 2_000L
    const val SOS_REPEAT_MS = 3 * 60 * 1_000L
    const val FAKE_CALL_DELAY_MS = 15_000L
    const val LOW_BATTERY_PERCENT = 5
    const val MAX_CONTACTS = 5
    const val MIN_CONTACTS = 1
    val HOME_SAFE_OPTIONS = listOf(10, 20, 30)

    fun isHomeSafeMinutes(value: Int): Boolean = value in HOME_SAFE_OPTIONS

    fun canArmSos(contactCount: Int, realPinConfigured: Boolean): Boolean {
        return contactCount in MIN_CONTACTS..MAX_CONTACTS && realPinConfigured
    }
}
