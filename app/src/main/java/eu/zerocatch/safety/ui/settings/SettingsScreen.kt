package eu.zerocatch.safety.ui.settings

import android.Manifest
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.zerocatch.safety.R
import eu.zerocatch.safety.data.DisguiseMode
import eu.zerocatch.safety.data.EmergencyContact
import eu.zerocatch.safety.data.IceCard
import eu.zerocatch.safety.domain.PhoneNumbers
import eu.zerocatch.safety.domain.RescueFriends
import eu.zerocatch.safety.ui.SafetyUiState
import eu.zerocatch.safety.ui.SafetyViewModel
import eu.zerocatch.safety.ui.permissions.SmsPermissionCard
import eu.zerocatch.safety.ui.permissions.rememberSmsPermissionGranted
import eu.zerocatch.safety.util.BatteryOptimization
import eu.zerocatch.safety.util.LocaleHelper
import eu.zerocatch.safety.util.PermissionHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SafetyUiState,
    viewModel: SafetyViewModel,
    onBack: () -> Unit,
    onRequestMic: () -> Unit,
    onRequestSms: () -> Unit,
) {
    val context = LocalContext.current
    val smsGranted = rememberSmsPermissionGranted()
    var contactName by remember { mutableStateOf("") }
    var contactPhone by remember { mutableStateOf("") }
    var rescueName by remember { mutableStateOf("") }
    var rescuePhone by remember { mutableStateOf("") }
    var rescueHydrated by remember { mutableStateOf(false) }
    var realPin by remember { mutableStateOf("") }
    var fakePin by remember { mutableStateOf("") }
    var caller by remember { mutableStateOf(state.settings.fakeCallerName) }
    var ice by remember { mutableStateOf(state.settings.ice) }
    var pinMessage by remember { mutableStateOf<String?>(null) }
    var contactMessage by remember { mutableStateOf<String?>(null) }
    var rescueMessage by remember { mutableStateOf<String?>(null) }
    var savingPins by remember { mutableStateOf(false) }
    var savingRescue by remember { mutableStateOf(false) }
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface,
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    )
    val chipBorder: @Composable (Boolean) -> BorderStroke? = { selected ->
        FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outline,
            selectedBorderColor = MaterialTheme.colorScheme.primary,
            borderWidth = 1.5.dp,
            selectedBorderWidth = 2.dp,
        )
    }

    LaunchedEffect(state.settings.rescueFriend?.name, state.settings.rescueFriend?.phone) {
        val saved = state.settings.rescueFriend
        if (saved != null) {
            rescueName = saved.name
            rescuePhone = saved.phone
            rescueHydrated = true
        } else if (!rescueHydrated) {
            rescueHydrated = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (!smsGranted) {
                SmsPermissionCard(onRequestPermission = onRequestSms)
            }

            Section(stringResource(R.string.settings_language))
            LocaleHelper.supportedTags.chunked(4).forEach { row ->
                Row {
                    row.forEach { tag ->
                        FilterChip(
                            selected = (state.settings.languageTag.ifBlank { LocaleHelper.currentTag() }) == tag,
                            onClick = { viewModel.setLanguage(tag) },
                            label = { Text(tag.uppercase()) },
                            colors = chipColors,
                            border = chipBorder((state.settings.languageTag.ifBlank { LocaleHelper.currentTag() }) == tag),
                            modifier = Modifier.padding(end = 6.dp, bottom = 6.dp),
                        )
                    }
                }
            }

            Section(stringResource(R.string.settings_contacts))
            state.settings.contacts.forEach { contact ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${contact.name}  ${contact.phone}", modifier = Modifier.weight(1f))
                    Button(onClick = { viewModel.removeContact(contact.id) }) {
                        Text(stringResource(R.string.contact_remove))
                    }
                }
            }
            OutlinedTextField(contactName, { contactName = it }, label = { Text(stringResource(R.string.contact_name)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(contactPhone, { contactPhone = it }, label = { Text(stringResource(R.string.contact_phone)) }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    when {
                        state.settings.contacts.size >= 5 -> contactMessage = context.getString(R.string.contact_limit)
                        contactName.isBlank() || !PhoneNumbers.isValid(contactPhone) -> {
                            contactMessage = context.getString(R.string.contact_invalid)
                        }
                        else -> {
                            viewModel.addOrUpdateContact(
                                EmergencyContact(viewModel.newContactId(), contactName.trim(), PhoneNumbers.normalize(contactPhone)),
                            )
                            contactName = ""
                            contactPhone = ""
                            contactMessage = context.getString(R.string.contact_saved)
                        }
                    }
                },
                enabled = state.settings.contacts.size < 5,
            ) { Text(stringResource(R.string.contact_add)) }
            contactMessage?.let { Text(it) }

            Section(stringResource(R.string.tutorial_rescue_friend))
            Text(stringResource(R.string.rescue_pick_hint))
            Spacer(Modifier.height(8.dp))
            val savedRescue = state.settings.rescueFriend
            if (savedRescue != null) {
                Text(stringResource(R.string.rescue_current, savedRescue.name, savedRescue.phone))
            } else {
                Text(stringResource(R.string.rescue_none))
            }
            Spacer(Modifier.height(8.dp))
            state.settings.contacts.forEach { contact ->
                FilterChip(
                    selected = RescueFriends.isSelected(savedRescue, contact),
                    onClick = {
                        savingRescue = true
                        viewModel.selectRescueFriend(contact.id) { ok ->
                            savingRescue = false
                            rescueMessage = context.getString(
                                if (ok) R.string.rescue_saved else R.string.rescue_save_failed,
                            )
                        }
                    },
                    label = { Text("${contact.name}  ${contact.phone}") },
                    colors = chipColors,
                    border = chipBorder(RescueFriends.isSelected(savedRescue, contact)),
                    modifier = Modifier.padding(bottom = 6.dp),
                    enabled = !savingRescue,
                )
            }
            OutlinedTextField(rescueName, { rescueName = it }, label = { Text(stringResource(R.string.contact_name)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(rescuePhone, { rescuePhone = it }, label = { Text(stringResource(R.string.contact_phone)) }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    val prepared = RescueFriends.fromManual(rescueName, rescuePhone)
                    if (prepared == null) {
                        rescueMessage = context.getString(R.string.contact_invalid)
                    } else {
                        savingRescue = true
                        viewModel.saveRescueFriend(prepared) { ok ->
                            savingRescue = false
                            rescueMessage = context.getString(
                                if (ok) R.string.rescue_saved else R.string.rescue_save_failed,
                            )
                        }
                    }
                },
                enabled = !savingRescue,
            ) { Text(stringResource(R.string.rescue_save)) }
            rescueMessage?.let { Text(it) }

            Section(stringResource(R.string.settings_home_default))
            Row {
                listOf(10, 20, 30).forEach { minutes ->
                    FilterChip(
                        selected = state.settings.homeSafeMinutes == minutes,
                        onClick = { viewModel.setHomeSafeMinutes(minutes) },
                        label = { Text(stringResource(R.string.minutes_short, minutes)) },
                        colors = chipColors,
                        border = chipBorder(state.settings.homeSafeMinutes == minutes),
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }

            ToggleRow(stringResource(R.string.settings_silent), state.settings.silentSos, viewModel::setSilent)
            ToggleRow(stringResource(R.string.settings_low_battery), state.settings.lowBatteryAlert, viewModel::setLowBattery)
            ToggleRow(stringResource(R.string.settings_triggers), state.settings.volumeShakeTrigger, viewModel::setTriggers)
            ToggleRow(
                title = stringResource(R.string.settings_audio),
                checked = state.settings.audioRecording,
                onChecked = { enabled ->
                    if (enabled && !PermissionHelper.granted(context, Manifest.permission.RECORD_AUDIO)) {
                        onRequestMic()
                    } else {
                        viewModel.setAudioRecording(enabled)
                    }
                },
            )

            Section(stringResource(R.string.settings_pins))
            OutlinedTextField(realPin, { realPin = it.filter(Char::isDigit).take(8) }, label = { Text(stringResource(R.string.pin_real)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(fakePin, { fakePin = it.filter(Char::isDigit).take(8) }, label = { Text(stringResource(R.string.pin_fake)) }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    savingPins = true
                    viewModel.savePins(realPin, fakePin.ifBlank { null }) { result ->
                        savingPins = false
                        pinMessage = when (result) {
                            "invalid_pin" -> context.getString(R.string.pin_format_error)
                            "pins_must_differ" -> context.getString(R.string.pin_differ_error)
                            "pin_save_failed" -> context.getString(R.string.pin_save_failed)
                            else -> context.getString(R.string.pin_saved)
                        }
                        if (result == null) {
                            realPin = ""
                            fakePin = ""
                        }
                    }
                },
                enabled = !savingPins,
            ) { Text(stringResource(R.string.pin_save)) }
            pinMessage?.let { Text(it) }
            if (state.settings.realPinConfigured) {
                Text(stringResource(R.string.pin_ready))
            }

            Section(stringResource(R.string.settings_disguise))
            Row {
                DisguiseMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.settings.disguiseMode == mode,
                        onClick = { viewModel.setDisguise(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    DisguiseMode.NORMAL -> stringResource(R.string.disguise_normal)
                                    DisguiseMode.WEATHER -> stringResource(R.string.disguise_weather_name)
                                    DisguiseMode.NOTES -> stringResource(R.string.disguise_notes_name)
                                },
                            )
                        },
                        colors = chipColors,
                        border = chipBorder(state.settings.disguiseMode == mode),
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }

            Section(stringResource(R.string.settings_caller))
            OutlinedTextField(
                value = caller,
                onValueChange = { caller = it },
                label = { Text(stringResource(R.string.settings_caller)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { viewModel.setCallerName(caller) }) {
                Text(stringResource(R.string.action_save))
            }

            Section(stringResource(R.string.ice_title))
            IceEditor(ice) { ice = it }
            Button(onClick = { viewModel.setIce(ice) }) { Text(stringResource(R.string.action_save)) }

            Section(stringResource(R.string.settings_recordings))
            if (state.recordings.isEmpty()) {
                Text(stringResource(R.string.recordings_empty))
            } else {
                state.recordings.forEach { file ->
                    Text(file.name)
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(onClick = {
                val intent = if (BatteryOptimization.isIgnoring(context)) {
                    BatteryOptimization.settingsIntent()
                } else {
                    BatteryOptimization.requestIntent(context)
                }
                runCatching { context.startActivity(intent) }
            }) { Text(stringResource(R.string.tutorial_battery_button)) }

            Spacer(Modifier.height(8.dp))
            Button(onClick = { viewModel.replayOnboarding() }) {
                Text(stringResource(R.string.settings_replay))
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(18.dp))
    Text(title, style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun IceEditor(card: IceCard, onChange: (IceCard) -> Unit) {
    OutlinedTextField(card.fullName, { onChange(card.copy(fullName = it)) }, label = { Text(stringResource(R.string.ice_name)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.bloodType, { onChange(card.copy(bloodType = it)) }, label = { Text(stringResource(R.string.ice_blood)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.allergies, { onChange(card.copy(allergies = it)) }, label = { Text(stringResource(R.string.ice_allergies)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.medications, { onChange(card.copy(medications = it)) }, label = { Text(stringResource(R.string.ice_medications)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.conditions, { onChange(card.copy(conditions = it)) }, label = { Text(stringResource(R.string.ice_conditions)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.emergencyName, { onChange(card.copy(emergencyName = it)) }, label = { Text(stringResource(R.string.ice_contact_name)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.emergencyPhone, { onChange(card.copy(emergencyPhone = it)) }, label = { Text(stringResource(R.string.ice_contact_phone)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(card.notes, { onChange(card.copy(notes = it)) }, label = { Text(stringResource(R.string.ice_notes)) }, modifier = Modifier.fillMaxWidth())
}
