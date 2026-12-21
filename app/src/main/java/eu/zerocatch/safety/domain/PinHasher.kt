package eu.zerocatch.safety.domain

import java.security.MessageDigest
import java.security.SecureRandom

object PinHasher {
    private const val SALT_BYTES = 16

    fun newSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hash(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(saltHex.hexToBytes())
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return digest.digest().toHex()
    }

    fun verify(pin: String, saltHex: String, expectedHash: String): Boolean {
        if (pin.isBlank() || saltHex.isBlank() || expectedHash.isBlank()) return false
        val actual = hash(pin, saltHex)
        return constantTimeEquals(actual, expectedHash)
    }

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length in 4..8 && pin.all { it.isDigit() }
    }

    private fun constantTimeEquals(left: String, right: String): Boolean {
        if (left.length != right.length) return false
        var diff = 0
        for (i in left.indices) {
            diff = diff or (left[i].code xor right[i].code)
        }
        return diff == 0
    }

    private fun ByteArray.toHex(): String = joinToString("") { byte ->
        "%02x".format(byte)
    }

    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0) { "Invalid salt" }
        return ByteArray(length / 2) { index ->
            substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }
}
