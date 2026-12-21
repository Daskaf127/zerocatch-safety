package eu.zerocatch.safety

import eu.zerocatch.safety.domain.PhoneNumbers
import eu.zerocatch.safety.domain.SafetyRules
import eu.zerocatch.safety.domain.SmsComposer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsComposerTest {
    @Test
    fun mapsUrlUsesGoogleMapsQuery() {
        val url = SmsComposer.mapsUrl(37.98381, 23.727539)
        assertEquals("https://maps.google.com/?q=37.983810,23.727539", url)
    }

    @Test
    fun sosTemplateInsertsLocation() {
        val message = SmsComposer.sosMessage(
            "SOS. Location: {location}",
            "https://maps.google.com/?q=1.000000,2.000000",
        )
        assertTrue(message.contains("https://maps.google.com/?q=1.000000,2.000000"))
    }

    @Test
    fun phoneNormalizationKeepsLeadingPlus() {
        assertEquals("+306912345678", PhoneNumbers.normalize("+30 691 234 5678"))
        assertTrue(PhoneNumbers.isValid("+30 691 234 5678"))
        assertFalse(PhoneNumbers.isValid("123"))
    }

    @Test
    fun homeSafeOptionsAreFixed() {
        assertTrue(SafetyRules.isHomeSafeMinutes(10))
        assertTrue(SafetyRules.isHomeSafeMinutes(20))
        assertTrue(SafetyRules.isHomeSafeMinutes(30))
        assertFalse(SafetyRules.isHomeSafeMinutes(15))
        assertTrue(SafetyRules.canArmSos(1, true))
        assertFalse(SafetyRules.canArmSos(0, true))
        assertFalse(SafetyRules.canArmSos(2, false))
    }
}
