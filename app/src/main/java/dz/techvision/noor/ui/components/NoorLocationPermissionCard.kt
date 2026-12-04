package dz.techvision.noor.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.presentation.common.LocationPermissionUiState
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.theme.noorTitle
import dz.techvision.noor.ui.fluent.*

/**
 * Polished, non-alarming location permission card shared by Prayer and
 * Qibla. Explains why location is needed, offers a grant action and —
 * after a permanent denial — a route to app settings. Never loops dialogs.
 */
@Composable
fun NoorLocationPermissionCard(
    permission: LocationPermissionUiState,
    body: String,
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "location_permission_card",
) {
    NoorGlassCard(modifier = modifier.testTag(testTag)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            FluentSurface(
                color = FluentTheme.colors.primaryContainer.copy(alpha = 0.6f),
                shape = FluentTheme.shapes.extraLarge,
                modifier = Modifier.size(NoorDimens.IconCircle),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    FluentIcon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = FluentTheme.colors.onPrimaryContainer,
                        modifier = Modifier.size(NoorDimens.Sm + 8.dp),
                    )
                }
            }

            Spacer(Modifier.size(NoorDimens.Lg))

            FluentText(
                text = stringResource(R.string.location_permission_title),
                style = FluentTheme.typography.noorTitle,
                color = FluentTheme.colors.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.size(NoorDimens.Sm))

            FluentText(
                text = body,
                style = FluentTheme.typography.bodyMedium,
                color = FluentTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (permission == LocationPermissionUiState.DENIED_PERMANENT) {
                Spacer(Modifier.size(NoorDimens.Md))
                FluentText(
                    text = stringResource(R.string.location_denied_body),
                    style = FluentTheme.typography.bodySmall,
                    color = FluentTheme.colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.size(NoorDimens.Lg))

            when (permission) {
                LocationPermissionUiState.DENIED_PERMANENT ->
                    NoorPrimaryButton(
                        text = stringResource(R.string.action_open_settings),
                        onClick = onOpenSettings,
                        testTag = "location_open_settings",
                    )

                else ->
                    NoorPrimaryButton(
                        text = stringResource(R.string.action_grant_location),
                        onClick = onGrant,
                        testTag = "location_grant",
                    )
            }
        }
    }
}
