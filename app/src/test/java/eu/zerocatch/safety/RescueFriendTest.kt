package eu.zerocatch.safety

import eu.zerocatch.safety.data.EmergencyContact
import eu.zerocatch.safety.domain.RescueFriends
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RescueFriendTest {
    private val maria = EmergencyContact("contact-1", "Maria", "+30 691 234 5678")
    private val nikos = EmergencyContact("contact-2", "Nikos", "2101234567")

    @Test
    fun selectingSavedContactCreatesRescueFriend() {
        val selected = RescueFriends.select(listOf(maria, nikos), "contact-1")
        assertNotNull(selected)
        assertEquals("Maria", selected!!.name)
        assertEquals("+306912345678", selected.phone)
        assertTrue(RescueFriends.isSelected(selected, maria))
        assertFalse(RescueFriends.isSelected(selected, nikos))
    }

    @Test
    fun persistedRescueFriendSurvivesReloadAndMatchesByPhone() {
        val selected = RescueFriends.fromContact(maria)!!
        val stored = RescueFriends.persist(selected)
        val restored = RescueFriends.restore(stored)
        assertNotNull(restored)
        assertEquals(selected.name, restored!!.name)
        assertEquals(selected.phone, restored.phone)
        assertTrue(RescueFriends.isSelected(restored, maria))
    }

    @Test
    fun legacyRescueIdStillMatchesContactByPhone() {
        val legacy = EmergencyContact("rescue", "Maria", "+306912345678")
        val stored = RescueFriends.persist(legacy)
        val restored = RescueFriends.restore(stored)
        assertTrue(RescueFriends.isSelected(restored, maria))
    }

    @Test
    fun invalidManualRescueFriendIsRejected() {
        assertNull(RescueFriends.fromManual("", "6912345678"))
        assertNull(RescueFriends.fromManual("Maria", "123"))
        assertNotNull(RescueFriends.fromManual("Maria", "6912345678"))
    }
}
