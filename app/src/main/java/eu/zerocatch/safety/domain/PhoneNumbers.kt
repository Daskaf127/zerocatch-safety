package eu.zerocatch.safety.domain

object PhoneNumbers {
    fun normalize(raw: String): String {
        val trimmed = raw.trim()
        val builder = StringBuilder()
        trimmed.forEachIndexed { index, char ->
            when {
                char.isDigit() -> builder.append(char)
                char == '+' && index == 0 -> builder.append(char)
            }
        }
        return builder.toString()
    }

    fun isValid(raw: String): Boolean {
        val normalized = normalize(raw)
        val digits = normalized.filter { it.isDigit() }
        return digits.length in 6..15
    }
}
