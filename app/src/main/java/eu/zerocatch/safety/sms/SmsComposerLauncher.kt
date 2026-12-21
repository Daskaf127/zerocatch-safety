package eu.zerocatch.safety.sms

import android.content.Context
import android.content.Intent
import android.net.Uri

object SmsComposerLauncher {
    fun smstoUri(phones: List<String>): String {
        val cleaned = phones.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return "smsto:${cleaned.joinToString(";")}"
    }

    fun open(context: Context, phones: List<String>, body: String): Boolean {
        val uri = smstoUri(phones)
        if (uri == "smsto:") return false
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse(uri)).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
