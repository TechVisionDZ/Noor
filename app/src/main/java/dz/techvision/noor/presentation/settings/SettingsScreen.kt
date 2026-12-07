package dz.techvision.noor.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.AsrSchool
import dz.techvision.noor.domain.model.CalculationMethod
import dz.techvision.noor.domain.model.CalculationMethodConfig
import dz.techvision.noor.domain.model.Language
import dz.techvision.noor.domain.model.LocationMode
import dz.techvision.noor.domain.model.ThemeMode
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorBottomSheet
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorDialog
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorInsetDivider
import dz.techvision.noor.ui.design.NoorListRow
import dz.techvision.noor.ui.design.NoorRadio
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSectionHeader
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTextField
import dz.techvision.noor.ui.design.noorPressable

private enum class SettingsSheet {
    THEME, LANGUAGE, METHOD, ASR, LOCATION, NONE
}

/**
 * Settings, reorganised as iOS-style grouped lists on glass.
 *
 * Each group is a single pane with hairline-inset rows; choices open a bottom
 * sheet rather than a dialog, so the gesture to dismiss is the familiar one.
 */
@Composable
fun SettingsScreen(
    language: Language,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
    calculationMethod: CalculationMethod = CalculationMethodConfig.defaultMethod,
    asrSchool: AsrSchool = AsrSchool.DEFAULT,
    locationMode: LocationMode = LocationMode.DEFAULT,
    manualLatitude: Double? = null,
    manualLongitude: Double? = null,
    versionName: String? = null,
    onLanguageSelected: (Language) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onCalculationMethodSelected: (CalculationMethod) -> Unit = {},
    onAsrSchoolSelected: (AsrSchool) -> Unit = {},
    onLocationModeSelected: (LocationMode) -> Unit = {},
    onManualLocationSelected: (Double, Double) -> Unit = { _, _ -> },
    onOpenAbout: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
) {
    var sheet by remember { mutableStateOf(SettingsSheet.NONE) }
    var showManualLocation by remember { mutableStateOf(false) }
    val colors = NoorDesign.colors
    val context = LocalContext.current

    val locationSummary = if (
        locationMode == LocationMode.MANUAL &&
        manualLatitude != null &&
        manualLongitude != null
    ) {
        stringResource(R.string.manual_location_coordinates, manualLatitude, manualLongitude)
    } else {
        stringResource(locationMode.displayNameRes)
    }

    NoorScreen(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                NoorText(
                    text = stringResource(R.string.nav_settings),
                    style = NoorDesign.type.largeTitle,
                    color = colors.textPrimary,
                )
                if (versionName != null) {
                    NoorText(
                        text = stringResource(R.string.settings_version_title) + " " + versionName,
                        style = NoorDesign.type.caption,
                        color = colors.textTertiary,
                    )
                }
            }
            Box(
                Modifier
                    .size(44.dp)
                    .background(colors.primarySoft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                NoorIcon(NoorIcons.Settings, null, tint = colors.primary, size = 20.dp)
            }
        }

        SettingsGroup(title = stringResource(R.string.settings_section_appearance)) {
            NoorListRow(
                title = stringResource(R.string.pref_theme),
                subtitle = stringResource(themeMode.displayNameRes),
                icon = NoorIcons.Palette,
                onClick = { sheet = SettingsSheet.THEME },
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_section_language)) {
            NoorListRow(
                title = stringResource(R.string.pref_language),
                subtitle = stringResource(language.displayNameRes),
                icon = NoorIcons.Globe,
                onClick = { sheet = SettingsSheet.LANGUAGE },
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_section_prayer)) {
            NoorListRow(
                title = stringResource(R.string.pref_prayer_calculation_method),
                subtitle = stringResource(calculationMethod.displayNameRes),
                icon = NoorIcons.Calendar,
                onClick = { sheet = SettingsSheet.METHOD },
            )
            NoorInsetDivider(startIndent = 66.dp)
            NoorListRow(
                title = stringResource(R.string.pref_prayer_asr_school),
                subtitle = stringResource(asrSchool.displayNameRes),
                icon = NoorIcons.Clock,
                onClick = { sheet = SettingsSheet.ASR },
            )
            NoorInsetDivider(startIndent = 66.dp)
            NoorListRow(
                title = stringResource(R.string.pref_prayer_location),
                subtitle = locationSummary,
                icon = NoorIcons.Location,
                onClick = { sheet = SettingsSheet.LOCATION },
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_privacy_menu_title)) {
            NoorListRow(
                title = stringResource(R.string.settings_privacy_menu_title),
                subtitle = stringResource(R.string.privacy_policy_header),
                icon = NoorIcons.Shield,
                onClick = onOpenPrivacy,
            )
            NoorInsetDivider(startIndent = 66.dp)
            NoorListRow(
                title = stringResource(R.string.settings_permissions_menu_title),
                subtitle = stringResource(R.string.permissions_screen_title),
                icon = NoorIcons.Shield,
                onClick = onOpenPermissions,
            )
            NoorInsetDivider(startIndent = 66.dp)
            NoorListRow(
                title = stringResource(R.string.settings_notifications_menu_title),
                subtitle = stringResource(R.string.notification_master_switch),
                icon = NoorIcons.Bell,
                onClick = onOpenNotifications,
            )
        }

        SettingsGroup(title = stringResource(R.string.settings_section_about)) {
            NoorListRow(
                title = stringResource(R.string.settings_share_title),
                subtitle = stringResource(R.string.settings_share_subtitle),
                icon = NoorIcons.Share,
                onClick = { ShareApp.share(context) },
            )
            NoorInsetDivider(startIndent = 66.dp)
            NoorListRow(
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_about_body),
                icon = NoorIcons.Info,
                onClick = onOpenAbout,
            )
            NoorInsetDivider(startIndent = 66.dp)
            NoorListRow(
                title = stringResource(R.string.settings_version_title),
                subtitle = versionName ?: "—",
                icon = NoorIcons.Star,
                showChevron = false,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = NoorSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NoorText(
                text = stringResource(R.string.developer_credit),
                style = NoorDesign.type.footnote,
                color = colors.accent,
                textAlign = TextAlign.Center,
            )
            NoorText(
                text = "${stringResource(R.string.app_name)} • v${versionName ?: "1.5.0"}",
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
            )
        }
    }

    // ---- Sheets ----------------------------------------------------------

    if (sheet == SettingsSheet.THEME) {
        OptionSheet(
            title = stringResource(R.string.pref_theme),
            options = ThemeMode.entries.map { stringResource(it.displayNameRes) },
            selectedIndex = ThemeMode.entries.indexOf(themeMode),
            onSelect = { index ->
                onThemeSelected(ThemeMode.entries[index])
                sheet = SettingsSheet.NONE
            },
            onDismiss = { sheet = SettingsSheet.NONE },
        )
    }

    if (sheet == SettingsSheet.LANGUAGE) {
        OptionSheet(
            title = stringResource(R.string.pref_language),
            options = Language.entries.map { stringResource(it.displayNameRes) },
            selectedIndex = Language.entries.indexOf(language),
            onSelect = { index ->
                onLanguageSelected(Language.entries[index])
                sheet = SettingsSheet.NONE
            },
            onDismiss = { sheet = SettingsSheet.NONE },
        )
    }

    if (sheet == SettingsSheet.METHOD) {
        OptionSheet(
            title = stringResource(R.string.pref_prayer_calculation_method),
            options = CalculationMethod.entries.map { stringResource(it.displayNameRes) },
            selectedIndex = CalculationMethod.entries.indexOf(calculationMethod),
            onSelect = { index ->
                onCalculationMethodSelected(CalculationMethod.entries[index])
                sheet = SettingsSheet.NONE
            },
            onDismiss = { sheet = SettingsSheet.NONE },
        )
    }

    if (sheet == SettingsSheet.ASR) {
        OptionSheet(
            title = stringResource(R.string.pref_prayer_asr_school),
            options = AsrSchool.entries.map { stringResource(it.displayNameRes) },
            selectedIndex = AsrSchool.entries.indexOf(asrSchool),
            onSelect = { index ->
                onAsrSchoolSelected(AsrSchool.entries[index])
                sheet = SettingsSheet.NONE
            },
            onDismiss = { sheet = SettingsSheet.NONE },
        )
    }

    if (sheet == SettingsSheet.LOCATION) {
        OptionSheet(
            title = stringResource(R.string.pref_prayer_location),
            options = LocationMode.entries.map { stringResource(it.displayNameRes) },
            selectedIndex = LocationMode.entries.indexOf(locationMode),
            onSelect = { index ->
                val selected = LocationMode.entries[index]
                onLocationModeSelected(selected)
                sheet = SettingsSheet.NONE
                if (selected == LocationMode.MANUAL) showManualLocation = true
            },
            onDismiss = { sheet = SettingsSheet.NONE },
        )
    }

    if (showManualLocation) {
        ManualLocationDialog(
            latitude = manualLatitude?.toString().orEmpty(),
            longitude = manualLongitude?.toString().orEmpty(),
            onSave = { latitude, longitude ->
                onManualLocationSelected(latitude, longitude)
                showManualLocation = false
            },
            onDismiss = { showManualLocation = false },
        )
    }
}

/** A labelled group of rows inside one glass pane. */
@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NoorSectionHeader(title = title)
        GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
            Column(Modifier.padding(vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun OptionSheet(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = NoorDesign.colors
    NoorBottomSheet(onDismissRequest = onDismiss, title = title) {
        Column(Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .background(
                            if (index == selectedIndex) {
                                colors.primarySoft.copy(alpha = 0.6f)
                            } else {
                                androidx.compose.ui.graphics.Color.Transparent
                            },
                            androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                        )
                        .noorPressable(
                            role = androidx.compose.ui.semantics.Role.RadioButton,
                            onClick = { onSelect(index) },
                        )
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NoorRadio(selected = index == selectedIndex)
                    NoorText(
                        text = option,
                        style = NoorDesign.type.body,
                        color = colors.textPrimary,
                    )
                }
            }
            Spacer(Modifier.size(NoorSpacing.sm))
        }
    }
}

@Composable
private fun ManualLocationDialog(
    latitude: String,
    longitude: String,
    onSave: (Double, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var latitudeText by remember(latitude) { mutableStateOf(latitude) }
    var longitudeText by remember(longitude) { mutableStateOf(longitude) }
    var invalid by remember { mutableStateOf(false) }
    val colors = NoorDesign.colors

    NoorDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.pref_prayer_location),
        body = {
            Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                NoorText(
                    text = stringResource(R.string.manual_location_help),
                    style = NoorDesign.type.subheadline,
                    color = colors.textSecondary,
                )
                NoorTextField(
                    value = latitudeText,
                    onValueChange = { latitudeText = it; invalid = false },
                    label = stringResource(R.string.latitude),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                NoorTextField(
                    value = longitudeText,
                    onValueChange = { longitudeText = it; invalid = false },
                    label = stringResource(R.string.longitude),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (invalid) {
                    NoorText(
                        text = stringResource(R.string.manual_location_invalid),
                        style = NoorDesign.type.caption,
                        color = colors.danger,
                    )
                }
            }
        },
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = {
            val lat = latitudeText.replace(',', '.').toDoubleOrNull()
            val lng = longitudeText.replace(',', '.').toDoubleOrNull()
            if (lat != null && lng != null && lat.isFinite() && lng.isFinite() &&
                lat in -90.0..90.0 && lng in -180.0..180.0
            ) {
                onSave(lat, lng)
            } else {
                invalid = true
            }
        },
        dismissLabel = stringResource(R.string.action_cancel),
    )
}
