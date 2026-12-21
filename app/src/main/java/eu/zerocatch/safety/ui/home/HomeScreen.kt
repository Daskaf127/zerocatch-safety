package eu.zerocatch.safety.ui.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.zerocatch.safety.R
import eu.zerocatch.safety.data.DisguiseMode
import eu.zerocatch.safety.data.PinCheckResult
import eu.zerocatch.safety.ui.SafetyUiState
import eu.zerocatch.safety.ui.SafetyViewModel
import eu.zerocatch.safety.sms.SmsComposerLauncher
import eu.zerocatch.safety.ui.ice.IceCardSheet
import eu.zerocatch.safety.ui.permissions.SmsPermissionCard
import eu.zerocatch.safety.ui.permissions.SmsPermissionSteps
import eu.zerocatch.safety.ui.pin.PinPad
import eu.zerocatch.safety.util.AppSettingsIntents
import eu.zerocatch.safety.ui.theme.CallAmber
import eu.zerocatch.safety.ui.theme.CallAmberOn
import eu.zerocatch.safety.ui.theme.FakeViolet
import eu.zerocatch.safety.ui.theme.HomeBlue
import eu.zerocatch.safety.ui.theme.ReadyGreen
import eu.zerocatch.safety.ui.theme.SirenTeal
import eu.zerocatch.safety.ui.theme.SosRed
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: SafetyUiState,
    viewModel: SafetyViewModel,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSupport: () -> Unit,
    onToggleSiren: () -> Unit,
    onRequestSms: () -> Unit,
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showPin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showHomeSafe by remember { mutableStateOf(false) }
    var showIce by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val sosVisible = state.sos.active && !state.sos.duress
    val title = when (state.settings.disguiseMode) {
        DisguiseMode.WEATHER -> stringResource(R.string.disguise_weather_name)
        DisguiseMode.NOTES -> stringResource(R.string.disguise_notes_name)
        DisguiseMode.NORMAL -> stringResource(R.string.app_name)
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.smsComposer) {
        state.smsComposer?.let { request ->
            SmsComposerLauncher.open(context, request.phones, request.body)
            viewModel.clearSmsComposer()
        }
    }
    LaunchedEffect(state.homeSafe.active) {
        while (state.homeSafe.active) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(title) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.home_offline_ok), style = MaterialTheme.typography.labelLarge)
                StatusPill(active = sosVisible)
            }
            if (state.smsPermissionHelp) {
                Spacer(Modifier.height(12.dp))
                SmsPermissionCard(onRequestPermission = onRequestSms)
            }
            if (state.settings.contacts.isEmpty() || !state.settings.realPinConfigured) {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(16.dp),
                ) {
                    Text(
                        stringResource(R.string.home_setup_banner_title),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.home_setup_banner_body),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.home_setup_banner_action))
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            SosButton(
                enabled = true,
                active = sosVisible,
                onTriggered = { viewModel.startSos(testMode = false) },
                onActiveTap = { showPin = true },
            )
            if (state.homeSafe.active) {
                val remaining = ((state.homeSafe.endsAtEpochMs - now) / 1000L).coerceAtLeast(0)
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(
                        R.string.home_safe_remaining,
                        (remaining / 60).toInt(),
                        (remaining % 60).toInt(),
                    ),
                    fontWeight = FontWeight.SemiBold,
                )
                Button(onClick = { viewModel.checkInHomeSafe() }) {
                    Text(stringResource(R.string.home_safe_check_in))
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    modifier = Modifier.weight(1f),
                    color = HomeBlue,
                    icon = Icons.Filled.Home,
                    label = stringResource(R.string.action_got_home),
                    onClick = { showHomeSafe = true },
                )
                ActionTile(
                    modifier = Modifier.weight(1f),
                    color = CallAmber,
                    contentColor = CallAmberOn,
                    icon = Icons.Filled.PhoneInTalk,
                    label = stringResource(R.string.action_call_me),
                    onClick = {
                        viewModel.sendCallMe(
                            template = context.getString(R.string.sms_call_me_template),
                            missingFriend = context.getString(R.string.error_no_rescue_friend),
                            sent = context.getString(R.string.call_me_sent),
                            failed = context.getString(R.string.error_sms_failed),
                        )
                    },
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile(
                    modifier = Modifier.weight(1f),
                    color = FakeViolet,
                    icon = Icons.Filled.Call,
                    label = stringResource(R.string.action_fake_call),
                    onClick = {
                        val caller = state.settings.fakeCallerName.ifBlank {
                            context.getString(R.string.default_caller_name)
                        }
                        viewModel.scheduleFakeCall(caller)
                        viewModel.showMessage(context.getString(R.string.fake_call_scheduled))
                    },
                )
                ActionTile(
                    modifier = Modifier.weight(1f),
                    color = SirenTeal,
                    icon = Icons.Filled.Warning,
                    label = if (state.sirenActive) {
                        stringResource(R.string.action_siren_stop)
                    } else {
                        stringResource(R.string.action_siren)
                    },
                    onClick = onToggleSiren,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SosRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(stringResource(R.string.action_112))
                }
                Button(
                    onClick = { showIce = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.MedicalServices, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.action_ice))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenPrivacy) { Text(stringResource(R.string.privacy_title)) }
                TextButton(onClick = onOpenSupport) { Text(stringResource(R.string.support_title)) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (state.smsPermissionHelp) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSmsPermissionHelp() },
            title = { Text(stringResource(R.string.sms_permission_title)) },
            text = { SmsPermissionSteps() },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            confirmButton = {
                TextButton(onClick = {
                    AppSettingsIntents.openApplicationDetails(context)
                    viewModel.dismissSmsPermissionHelp()
                }) { Text(stringResource(R.string.sms_permission_open_app_settings)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    onRequestSms()
                    viewModel.dismissSmsPermissionHelp()
                }) { Text(stringResource(R.string.sms_permission_grant)) }
            },
        )
    }

    if (showPin) {
        AlertDialog(
            onDismissRequest = { showPin = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            confirmButton = {},
            text = {
                PinPad(
                    title = stringResource(R.string.pin_cancel_title),
                    error = pinError,
                    onSubmit = { pin ->
                        when (viewModel.handlePin(pin, testMode = false)) {
                            PinCheckResult.REAL, PinCheckResult.FAKE -> {
                                pinError = null
                                showPin = false
                            }
                            PinCheckResult.INVALID -> pinError = context.getString(R.string.pin_invalid)
                        }
                    },
                    onDismiss = { showPin = false },
                )
            },
        )
    }

    if (showHomeSafe) {
        AlertDialog(
            onDismissRequest = { showHomeSafe = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text(stringResource(R.string.action_got_home)) },
            text = { Text(stringResource(R.string.home_safe_pick)) },
            confirmButton = {
                Row {
                    listOf(10, 20, 30).forEach { minutes ->
                        TextButton(onClick = {
                            viewModel.startHomeSafe(minutes)
                            showHomeSafe = false
                        }) { Text(stringResource(R.string.minutes_short, minutes)) }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHomeSafe = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showIce) {
        ModalBottomSheet(onDismissRequest = { showIce = false }) {
            IceCardSheet(card = state.settings.ice, onClose = { showIce = false })
        }
    }
}

@Composable
private fun StatusPill(active: Boolean) {
    val color = if (active) SosRed else ReadyGreen
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = if (active) stringResource(R.string.status_active) else stringResource(R.string.status_ready),
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ActionTile(
    modifier: Modifier,
    color: Color,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    contentColor: Color = Color.White,
) {
    Column(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, contentDescription = null, tint = contentColor)
        Text(label, color = contentColor, fontWeight = FontWeight.SemiBold)
    }
}
