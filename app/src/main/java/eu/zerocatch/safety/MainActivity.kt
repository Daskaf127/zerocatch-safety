package eu.zerocatch.safety

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.zerocatch.safety.service.SafetyController
import eu.zerocatch.safety.ui.SafetyViewModel
import eu.zerocatch.safety.ui.navigation.ZeroCatchNav
import eu.zerocatch.safety.ui.theme.ZeroCatchTheme
import eu.zerocatch.safety.util.PermissionHelper

class MainActivity : AppCompatActivity() {
    private val viewModel: SafetyViewModel by viewModels()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val smsGranted = results[Manifest.permission.SEND_SMS]
            ?: PermissionHelper.granted(this, Manifest.permission.SEND_SMS)
        if (!smsGranted) {
            viewModel.onSmsPermissionDenied()
        } else {
            viewModel.refreshSmsPermission()
        }
    }

    private val micLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setAudioRecording(granted)
        if (!granted) {
            viewModel.showMessage(getString(R.string.mic_permission_denied))
        }
    }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.toggleSiren()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        maybeHandleWidget(intent)
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            ZeroCatchTheme {
                ZeroCatchNav(
                    state = state,
                    viewModel = viewModel,
                    onRequestCorePermissions = { requestCorePermissions() },
                    onRequestMic = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                    onToggleSiren = { toggleSiren() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        maybeHandleWidget(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSiren()
        viewModel.refreshRecordings()
        viewModel.refreshSmsPermission()
        SafetyController.syncTriggers(this)
    }

    private fun maybeHandleWidget(intent: Intent?) {
        if (intent?.action == ACTION_WIDGET_SOS) {
            viewModel.showMessage(getString(R.string.widget_sos_hint))
        }
    }

    private fun requestCorePermissions() {
        val missing = PermissionHelper.missingCore(this)
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun toggleSiren() {
        if (!PermissionHelper.granted(this, Manifest.permission.CAMERA)) {
            cameraLauncher.launch(Manifest.permission.CAMERA)
        } else {
            viewModel.toggleSiren()
        }
    }

    companion object {
        const val ACTION_WIDGET_SOS = "eu.zerocatch.safety.WIDGET_SOS"
    }
}
