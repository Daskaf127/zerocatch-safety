package eu.zerocatch.safety.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import eu.zerocatch.safety.data.EmergencyContact

class SmsDispatcher(private val context: Context) {
    fun hasPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun send(contacts: List<EmergencyContact>, message: String): SmsSendReport {
        if (!hasPermission()) {
            return SmsSendReport(sent = 0, failed = contacts.size, skippedPermission = true)
        }
        val manager = smsManager()
        var sent = 0
        var failed = 0
        contacts.forEach { contact ->
            val phone = contact.phone.trim()
            if (phone.isBlank()) {
                failed += 1
                return@forEach
            }
            val result = runCatching {
                val parts = manager.divideMessage(message)
                if (parts.size == 1) {
                    manager.sendTextMessage(phone, null, message, null, null)
                } else {
                    manager.sendMultipartTextMessage(phone, null, parts, null, null)
                }
            }
            if (result.isSuccess) sent += 1 else failed += 1
        }
        return SmsSendReport(sent = sent, failed = failed, skippedPermission = false)
    }

    private fun smsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
    }
}

data class SmsSendReport(
    val sent: Int,
    val failed: Int,
    val skippedPermission: Boolean,
)
