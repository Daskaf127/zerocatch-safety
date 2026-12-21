package eu.zerocatch.safety.ui.ice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.zerocatch.safety.R
import eu.zerocatch.safety.data.IceCard

@Composable
fun IceCardSheet(card: IceCard, onClose: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
    ) {
        Text(stringResource(R.string.ice_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.ice_local_note), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(16.dp))
        IceRow(stringResource(R.string.ice_name), card.fullName)
        IceRow(stringResource(R.string.ice_blood), card.bloodType)
        IceRow(stringResource(R.string.ice_allergies), card.allergies)
        IceRow(stringResource(R.string.ice_medications), card.medications)
        IceRow(stringResource(R.string.ice_conditions), card.conditions)
        IceRow(stringResource(R.string.ice_contact), listOf(card.emergencyName, card.emergencyPhone).filter { it.isNotBlank() }.joinToString(" · "))
        IceRow(stringResource(R.string.ice_notes), card.notes)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_close))
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}

@Composable
private fun IceRow(label: String, value: String) {
    Text(label, style = MaterialTheme.typography.labelLarge)
    Text(value.ifBlank { stringResource(R.string.ice_empty) }, style = MaterialTheme.typography.bodyLarge)
    Spacer(Modifier.height(10.dp))
}
