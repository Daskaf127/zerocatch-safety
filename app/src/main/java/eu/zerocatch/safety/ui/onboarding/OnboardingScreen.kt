package eu.zerocatch.safety.ui.onboarding

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.zerocatch.safety.R
import eu.zerocatch.safety.data.PinCheckResult
import eu.zerocatch.safety.ui.SafetyUiState
import eu.zerocatch.safety.ui.SafetyViewModel
import eu.zerocatch.safety.ui.home.SosButton
import eu.zerocatch.safety.ui.permissions.SmsPermissionCard
import eu.zerocatch.safety.ui.permissions.rememberSmsPermissionGranted
import eu.zerocatch.safety.ui.pin.PinPad
import eu.zerocatch.safety.util.BatteryOptimization
import eu.zerocatch.safety.util.LocaleHelper

private data class LanguageOption(val tag: String, val nativeName: String)

private val languages = listOf(
    LanguageOption("el", "Ελληνικά"),
    LanguageOption("en", "English"),
    LanguageOption("es", "Español"),
    LanguageOption("fr", "Français"),
    LanguageOption("de", "Deutsch"),
    LanguageOption("it", "Italiano"),
    LanguageOption("pt", "Português"),
    LanguageOption("nl", "Nederlands"),
    LanguageOption("pl", "Polski"),
    LanguageOption("ro", "Română"),
    LanguageOption("bg", "Български"),
    LanguageOption("sv", "Svenska"),
    LanguageOption("cs", "Čeština"),
    LanguageOption("hu", "Magyar"),
    LanguageOption("hr", "Hrvatski"),
    LanguageOption("da", "Dansk"),
    LanguageOption("fi", "Suomi"),
    LanguageOption("sk", "Slovenčina"),
    LanguageOption("no", "Norsk"),
    LanguageOption("sl", "Slovenščina"),
    LanguageOption("lt", "Lietuvių"),
    LanguageOption("lv", "Latviešu"),
    LanguageOption("et", "Eesti"),
    LanguageOption("uk", "Українська"),
)

private const val LAST_STEP = 3

@Composable
fun OnboardingScreen(
    state: SafetyUiState,
    viewModel: SafetyViewModel,
    onRequestCorePermissions: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    val selected = state.settings.languageTag.ifBlank { LocaleHelper.deviceDefaultTag() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            stringResource(R.string.onboarding_step, step + 1, LAST_STEP + 1),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            when (step) {
                0 -> LanguageStep(selected) { tag -> viewModel.setLanguage(tag) }
                1 -> OverviewStep()
                2 -> PermissionsStep(onRequestCorePermissions, state.smsPermissionHelp)
                else -> TestModeStep(state, viewModel)
            }
            Spacer(Modifier.height(16.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) {
                OutlinedButton(onClick = { step -= 1 }) {
                    Text(stringResource(R.string.tutorial_back))
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }
            TextButton(onClick = { viewModel.completeOnboarding() }) {
                Text(stringResource(R.string.tutorial_skip))
            }
            Button(
                onClick = {
                    if (step < LAST_STEP) {
                        step += 1
                    } else {
                        viewModel.completeOnboarding()
                    }
                },
            ) {
                Text(if (step < LAST_STEP) stringResource(R.string.tutorial_next) else stringResource(R.string.tutorial_finish))
            }
        }
    }
    }
}

@Composable
private fun LanguageStep(selected: String, onSelect: (String) -> Unit) {
    Text(
        stringResource(R.string.onboarding_language_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
        stringResource(R.string.onboarding_language_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(8.dp))
    languages.forEach { language ->
        val isSelected = selected == language.tag
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clickable { onSelect(language.tag) },
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = if (isSelected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            border = BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = { onSelect(language.tag) },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                Text(
                    language.nativeName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun OverviewStep() {
    Text(
        stringResource(R.string.tutorial_overview_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.tutorial_overview_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(12.dp))
    listOf(
        R.string.sos_label,
        R.string.action_got_home,
        R.string.action_call_me,
        R.string.action_fake_call,
        R.string.action_siren,
        R.string.action_112,
        R.string.action_ice,
        R.string.home_offline_ok,
    ).forEach { label ->
        Text(
            "• ${stringResource(label)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.tutorial_offline_note),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(R.string.onboarding_setup_later_hint),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun PermissionsStep(onRequestCorePermissions: () -> Unit, smsPermissionHelp: Boolean) {
    val context = LocalContext.current
    val smsGranted = rememberSmsPermissionGranted()
    Text(
        stringResource(R.string.tutorial_permissions_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.tutorial_permissions_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(12.dp))
    Button(onClick = onRequestCorePermissions, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.permissions_grant))
    }
    if (!smsGranted || smsPermissionHelp) {
        Spacer(Modifier.height(12.dp))
        SmsPermissionCard(onRequestPermission = onRequestCorePermissions)
    }
    Spacer(Modifier.height(8.dp))
    Button(
        onClick = {
            val intent = if (BatteryOptimization.isIgnoring(context)) {
                BatteryOptimization.settingsIntent()
            } else {
                BatteryOptimization.requestIntent(context)
            }
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.tutorial_battery_button))
    }
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(R.string.tutorial_disclaimer_title),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
        stringResource(R.string.tutorial_disclaimer_body),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.onboarding_permissions_optional),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun TestModeStep(state: SafetyUiState, viewModel: SafetyViewModel) {
    var showPin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val active = state.sos.active && state.sos.testMode && !state.sos.duress

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.tutorial_test_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.tutorial_test_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.onboarding_setup_later_hint),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(16.dp))
        SosButton(
            enabled = true,
            active = active,
            onTriggered = { viewModel.startSos(testMode = true) },
            onActiveTap = {
                if (state.settings.realPinConfigured) {
                    showPin = true
                } else {
                    viewModel.stopTestSos()
                }
            },
        )
        if (state.sos.active && state.sos.testMode) {
            Spacer(Modifier.height(12.dp))
            Button(onClick = { viewModel.stopTestSos() }) {
                Text(stringResource(R.string.test_stop))
            }
        }
        if (state.sos.duress && state.sos.testMode) {
            Text(stringResource(R.string.test_duress_active))
        }
        if (showPin) {
            PinPad(
                title = stringResource(R.string.pin_cancel_title),
                error = pinError,
                onSubmit = { pin ->
                    when (viewModel.handlePin(pin, testMode = true)) {
                        PinCheckResult.REAL, PinCheckResult.FAKE -> {
                            pinError = null
                            showPin = false
                        }
                        PinCheckResult.INVALID -> pinError = context.getString(R.string.pin_invalid)
                    }
                },
                onDismiss = { showPin = false },
            )
        }
    }
}
