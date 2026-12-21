package eu.zerocatch.safety.domain

import eu.zerocatch.safety.data.EmergencyContact

object RescueFriends {
    const val FALLBACK_ID = "rescue"

    fun fromManual(name: String, phone: String): EmergencyContact? {
        val trimmedName = name.trim()
        val normalized = PhoneNumbers.normalize(phone)
        if (trimmedName.isBlank() || !PhoneNumbers.isValid(normalized)) return null
        return EmergencyContact(FALLBACK_ID, trimmedName, normalized)
    }

    fun fromContact(contact: EmergencyContact): EmergencyContact? {
        val normalized = PhoneNumbers.normalize(contact.phone)
        if (contact.name.isBlank() || !PhoneNumbers.isValid(normalized)) return null
        return EmergencyContact(
            id = contact.id.ifBlank { FALLBACK_ID },
            name = contact.name.trim(),
            phone = normalized,
        )
    }

    fun select(contacts: List<EmergencyContact>, contactId: String): EmergencyContact? {
        val match = contacts.firstOrNull { it.id == contactId } ?: return null
        return fromContact(match)
    }

    fun isSelected(saved: EmergencyContact?, contact: EmergencyContact): Boolean {
        if (saved == null) return false
        if (saved.id.isNotBlank() && saved.id == contact.id && saved.id != FALLBACK_ID) return true
        return PhoneNumbers.normalize(saved.phone) == PhoneNumbers.normalize(contact.phone)
    }

    fun persist(contact: EmergencyContact): String = ContactJson.encode(contact)

    fun restore(raw: String): EmergencyContact? = ContactJson.decode(raw)
}
