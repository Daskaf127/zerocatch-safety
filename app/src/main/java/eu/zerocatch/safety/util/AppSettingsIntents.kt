package eu.zerocatch.safety.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

object AppSettingsIntents {
    fun applicationDetails(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openApplicationDetails(context: Context) {
        runCatching { context.startActivity(applicationDetails(context)) }
    }
}
