package eu.zerocatch.safety.domain

object SmsComposer {
    fun mapsUrl(latitude: Double, longitude: Double): String {
        return "https://maps.google.com/?q=${formatCoord(latitude)},${formatCoord(longitude)}"
    }

    fun sosMessage(template: String, mapsUrl: String): String {
        return template.replace("{location}", mapsUrl)
    }

    fun callMeMessage(template: String): String = template

    fun lowBatteryMessage(template: String, mapsUrl: String): String {
        return template.replace("{location}", mapsUrl)
    }

    fun homeSafeExpiredMessage(template: String, mapsUrl: String): String {
        return template.replace("{location}", mapsUrl)
    }

    fun formatCoord(value: Double): String = "%.6f".format(java.util.Locale.US, value)
}
