package dz.techvision.noor.domain.usecase

import dz.techvision.noor.domain.model.AppSettings
import dz.techvision.noor.domain.model.AsrSchool
import dz.techvision.noor.domain.model.CalculationMethod
import dz.techvision.noor.domain.model.Language
import dz.techvision.noor.domain.model.LocationMode
import dz.techvision.noor.domain.model.ThemeMode
import dz.techvision.noor.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Exposes the current [AppSettings] as a single observable stream.
 */
private data class SettingsState(
    val language: Language,
    val themeMode: ThemeMode,
    val onboardingComplete: Boolean,
    val calculationMethod: CalculationMethod = CalculationMethod.DEFAULT,
    val asrSchool: AsrSchool = AsrSchool.DEFAULT,
    val locationMode: LocationMode = LocationMode.DEFAULT,
    val manualLatitude: Double? = null,
    val manualLongitude: Double? = null,
    val notificationsEnabled: Boolean = true,
    val prayerRemindersEnabled: Boolean = true,
    val fajrAdhanEnabled: Boolean = true,
    val dhuhrAdhanEnabled: Boolean = true,
    val asrAdhanEnabled: Boolean = true,
    val maghribAdhanEnabled: Boolean = true,
    val ishaAdhanEnabled: Boolean = true,
    val adhanAudioChoice: String = "default",
)

class ObserveSettingsUseCase(
    private val repository: SettingsRepository,
) {
    operator fun invoke(): Flow<AppSettings> =
        combine(
            repository.language,
            repository.themeMode,
            repository.onboardingComplete,
        ) { language, themeMode, onboardingComplete ->
            SettingsState(
                language = language,
                themeMode = themeMode,
                onboardingComplete = onboardingComplete,
            )
        }
            .combine(repository.prayerCalculationMethod) { state, calculationMethod ->
                state.copy(calculationMethod = calculationMethod)
            }
            .combine(repository.prayerAsrSchool) { state, asrSchool ->
                state.copy(asrSchool = asrSchool)
            }
            .combine(repository.prayerLocationMode) { state, locationMode ->
                state.copy(locationMode = locationMode)
            }
            .combine(repository.prayerManualLatitude) { state, manualLatitude ->
                state.copy(manualLatitude = manualLatitude)
            }
            .combine(repository.prayerManualLongitude) { state, manualLongitude ->
                state.copy(manualLongitude = manualLongitude)
            }
            .combine(repository.notificationsEnabled) { state, notificationsEnabled ->
                state.copy(notificationsEnabled = notificationsEnabled)
            }
            .combine(repository.prayerRemindersEnabled) { state, prayerRemindersEnabled ->
                state.copy(prayerRemindersEnabled = prayerRemindersEnabled)
            }
            .combine(repository.fajrAdhanEnabled) { state, fajrAdhanEnabled ->
                state.copy(fajrAdhanEnabled = fajrAdhanEnabled)
            }
            .combine(repository.dhuhrAdhanEnabled) { state, dhuhrAdhanEnabled ->
                state.copy(dhuhrAdhanEnabled = dhuhrAdhanEnabled)
            }
            .combine(repository.asrAdhanEnabled) { state, asrAdhanEnabled ->
                state.copy(asrAdhanEnabled = asrAdhanEnabled)
            }
            .combine(repository.maghribAdhanEnabled) { state, maghribAdhanEnabled ->
                state.copy(maghribAdhanEnabled = maghribAdhanEnabled)
            }
            .combine(repository.ishaAdhanEnabled) { state, ishaAdhanEnabled ->
                state.copy(ishaAdhanEnabled = ishaAdhanEnabled)
            }
            .combine(repository.adhanAudioChoice) { state, adhanAudioChoice ->
                state.copy(adhanAudioChoice = adhanAudioChoice)
            }
            .map { state ->
                AppSettings(
                    language = state.language,
                    themeMode = state.themeMode,
                    onboardingComplete = state.onboardingComplete,
                    calculationMethod = state.calculationMethod,
                    asrSchool = state.asrSchool,
                    locationMode = state.locationMode,
                    manualLatitude = state.manualLatitude,
                    manualLongitude = state.manualLongitude,
                    notificationsEnabled = state.notificationsEnabled,
                    prayerRemindersEnabled = state.prayerRemindersEnabled,
                    fajrAdhanEnabled = state.fajrAdhanEnabled,
                    dhuhrAdhanEnabled = state.dhuhrAdhanEnabled,
                    asrAdhanEnabled = state.asrAdhanEnabled,
                    maghribAdhanEnabled = state.maghribAdhanEnabled,
                    ishaAdhanEnabled = state.ishaAdhanEnabled,
                    adhanAudioChoice = state.adhanAudioChoice,
                )
            }
}
