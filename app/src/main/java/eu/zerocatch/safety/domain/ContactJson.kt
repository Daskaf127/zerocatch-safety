package eu.zerocatch.safety.domain

import eu.zerocatch.safety.data.EmergencyContact

object ContactJson {
    fun encode(contact: EmergencyContact): String {
        return buildString {
            append('{')
            append("\"id\":").append(quote(contact.id)).append(',')
            append("\"name\":").append(quote(contact.name)).append(',')
            append("\"phone\":").append(quote(contact.phone))
            append('}')
        }
    }

    fun decode(raw: String): EmergencyContact? {
        if (raw.isBlank()) return null
        val id = readField(raw, "id") ?: return null
        val name = readField(raw, "name") ?: return null
        val phone = readField(raw, "phone") ?: return null
        if (phone.isBlank()) return null
        return EmergencyContact(id = id, name = name, phone = phone)
    }

    private fun quote(value: String): String {
        val escaped = buildString(value.length + 2) {
            value.forEach { char ->
                when (char) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(char)
                }
            }
        }
        return "\"$escaped\""
    }

    private fun readField(raw: String, key: String): String? {
        val marker = "\"$key\""
        val keyIndex = raw.indexOf(marker)
        if (keyIndex < 0) return null
        val colon = raw.indexOf(':', keyIndex + marker.length)
        if (colon < 0) return null
        var index = colon + 1
        while (index < raw.length && raw[index].isWhitespace()) index += 1
        if (index >= raw.length || raw[index] != '"') return null
        index += 1
        val value = StringBuilder()
        while (index < raw.length) {
            val char = raw[index]
            if (char == '\\' && index + 1 < raw.length) {
                when (val next = raw[index + 1]) {
                    '\\', '"' -> value.append(next)
                    'n' -> value.append('\n')
                    'r' -> value.append('\r')
                    't' -> value.append('\t')
                    else -> value.append(next)
                }
                index += 2
                continue
            }
            if (char == '"') return value.toString()
            value.append(char)
            index += 1
        }
        return null
    }
}
