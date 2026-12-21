package eu.zerocatch.safety.ui.permissions

import android.Manifest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import eu.zerocatch.safety.R
import eu.zerocatch.safety.util.AppSettingsIntents
import eu.zerocatch.safety.util.PermissionHelper

@Composable
fun rememberSmsPermissionGranted(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(PermissionHelper.granted(context, Manifest.permission.SEND_SMS))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = PermissionHelper.granted(context, Manifest.permission.SEND_SMS)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return granted
}

@Composable
fun SmsPermissionSteps(modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(stringResource(R.string.sms_permission_help), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.sms_permission_step_1), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.sms_permission_step_2), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.sms_permission_step_3), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.sms_permission_step_4), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.sms_permission_play_note), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun SmsPermissionCard(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.sms_permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.height(8.dp))
            SmsPermissionSteps()
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { AppSettingsIntents.openApplicationDetails(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.sms_permission_open_app_settings))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSecondaryContainer),
            ) {
                Text(stringResource(R.string.sms_permission_grant))
            }
        }
    }
}
