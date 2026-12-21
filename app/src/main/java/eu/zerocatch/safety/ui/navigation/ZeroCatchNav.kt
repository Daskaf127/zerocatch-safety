package eu.zerocatch.safety.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import eu.zerocatch.safety.ui.SafetyUiState
import eu.zerocatch.safety.ui.SafetyViewModel
import eu.zerocatch.safety.ui.home.HomeScreen
import eu.zerocatch.safety.ui.onboarding.OnboardingScreen
import eu.zerocatch.safety.ui.privacy.PrivacyScreen
import eu.zerocatch.safety.ui.settings.SettingsScreen
import eu.zerocatch.safety.ui.support.SupportScreen

@Composable
fun ZeroCatchNav(
    state: SafetyUiState,
    viewModel: SafetyViewModel,
    onRequestCorePermissions: () -> Unit,
    onRequestMic: () -> Unit,
    onToggleSiren: () -> Unit,
) {
    if (!state.settings.onboardingComplete) {
        OnboardingScreen(
            state = state,
            viewModel = viewModel,
            onRequestCorePermissions = onRequestCorePermissions,
        )
        return
    }

    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                state = state,
                viewModel = viewModel,
                onOpenSettings = { nav.navigate("settings") },
                onOpenPrivacy = { nav.navigate("privacy") },
                onOpenSupport = { nav.navigate("support") },
                onToggleSiren = onToggleSiren,
                onRequestSms = onRequestCorePermissions,
            )
        }
        composable("settings") {
            SettingsScreen(
                state = state,
                viewModel = viewModel,
                onBack = { nav.popBackStack() },
                onRequestMic = onRequestMic,
                onRequestSms = onRequestCorePermissions,
            )
        }
        composable("privacy") { PrivacyScreen(onBack = { nav.popBackStack() }) }
        composable("support") { SupportScreen(onBack = { nav.popBackStack() }) }
    }
}
