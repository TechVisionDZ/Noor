package dz.techvision.noor.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dz.techvision.noor.domain.model.AppSettings
import dz.techvision.noor.domain.model.AsrSchool
import dz.techvision.noor.domain.model.CalculationMethod
import dz.techvision.noor.domain.model.Language
import dz.techvision.noor.domain.model.LocationMode
import dz.techvision.noor.domain.model.ThemeMode
import dz.techvision.noor.presentation.SettingsUiState
import dz.techvision.noor.presentation.prayer.PrayerViewModel
import dz.techvision.noor.presentation.update.MandatoryUpdateScreen
import dz.techvision.noor.presentation.update.UpdateViewModel
import dz.techvision.noor.ui.components.NoorBottomBar
import dz.techvision.noor.ui.fluent.FluentScaffold

@Composable
fun NoorApp(
    settingsState: SettingsUiState,
    prayerViewModel: PrayerViewModel,
    updateViewModel: UpdateViewModel,
    onLanguageSelected: (Language) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onCalculationMethodSelected: (CalculationMethod) -> Unit = {},
    onAsrSchoolSelected: (AsrSchool) -> Unit = {},
    onLocationModeSelected: (LocationMode) -> Unit = {},
    onManualLocationSelected: (Double, Double) -> Unit = { _, _ -> },
    onNotificationsEnabledChanged: (Boolean) -> Unit = {},
    onPrayerRemindersChanged: (Boolean) -> Unit = {},
    onFajrAdhanChanged: (Boolean) -> Unit = {},
    onDhuhrAdhanChanged: (Boolean) -> Unit = {},
    onAsrAdhanChanged: (Boolean) -> Unit = {},
    onMaghribAdhanChanged: (Boolean) -> Unit = {},
    onIshaAdhanChanged: (Boolean) -> Unit = {},
    onOnboardingComplete: () -> Unit,
) {
    val settings: AppSettings = when (val state = settingsState) {
        SettingsUiState.Loading -> return
        is SettingsUiState.Ready -> state.settings
    }

    val gate by updateViewModel.gate.collectAsStateWithLifecycle()

    // Re-verify the installed build and run a throttled check whenever the app
    // comes to the foreground, including after returning from the installer.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        updateViewModel.onResumed()
    }

    val activeGate = gate
    if (activeGate != null && !activeGate.isSatisfied) {
        MandatoryUpdateScreen(
            viewModel = updateViewModel,
            gate = activeGate,
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showsBottomBar = currentRoute in NoorTab.allRoutes

    val startDestination =
        if (settings.onboardingComplete) NoorDestinations.HOME
        else NoorDestinations.ONBOARDING

    FluentScaffold(
        bottomBar = if (showsBottomBar) {
            {
                NoorBottomBar(
                    currentRoute = currentRoute,
                    onTabSelected = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        } else {
            null
        },
    ) { innerPadding ->
        NoorNavHost(
            navController = navController,
            startDestination = startDestination,
            contentPadding = innerPadding,
            settings = settings,
            prayerViewModel = prayerViewModel,
            updateViewModel = updateViewModel,
            onLanguageSelected = onLanguageSelected,
            onThemeSelected = onThemeSelected,
            onCalculationMethodSelected = onCalculationMethodSelected,
            onAsrSchoolSelected = onAsrSchoolSelected,
            onLocationModeSelected = onLocationModeSelected,
            onManualLocationSelected = onManualLocationSelected,
            onNotificationsEnabledChanged = onNotificationsEnabledChanged,
            onPrayerRemindersChanged = onPrayerRemindersChanged,
            onFajrAdhanChanged = onFajrAdhanChanged,
            onDhuhrAdhanChanged = onDhuhrAdhanChanged,
            onAsrAdhanChanged = onAsrAdhanChanged,
            onMaghribAdhanChanged = onMaghribAdhanChanged,
            onIshaAdhanChanged = onIshaAdhanChanged,
            onOpenDestination = { route ->
                navController.navigate(route) {
                    launchSingleTop = true
                }
            },
            onOnboardingComplete = {
                onOnboardingComplete()
                navController.navigate(NoorDestinations.HOME) {
                    launchSingleTop = true
                    popUpTo(NoorDestinations.ONBOARDING) { inclusive = true }
                }
            },
        )
    }
}
