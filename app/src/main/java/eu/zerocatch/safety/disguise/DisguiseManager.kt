package eu.zerocatch.safety.disguise

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import eu.zerocatch.safety.data.DisguiseMode

object DisguiseManager {
    private const val NORMAL = "eu.zerocatch.safety.LauncherNormal"
    private const val WEATHER = "eu.zerocatch.safety.LauncherWeather"
    private const val NOTES = "eu.zerocatch.safety.LauncherNotes"

    fun apply(context: Context, mode: DisguiseMode) {
        setEnabled(context, NORMAL, mode == DisguiseMode.NORMAL)
        setEnabled(context, WEATHER, mode == DisguiseMode.WEATHER)
        setEnabled(context, NOTES, mode == DisguiseMode.NOTES)
    }

    private fun setEnabled(context: Context, className: String, enabled: Boolean) {
        val state = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context.packageName, className),
            state,
            PackageManager.DONT_KILL_APP,
        )
    }
}
