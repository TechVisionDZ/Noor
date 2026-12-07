package dz.techvision.noor.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText

/**
 * Calm, shared location explanation used by Prayer and Qibla. It never
 * re-prompts in a loop: a permanent denial offers the system settings instead.
 */
@Composable
fun LocationPermissionCardUi(
    permission: LocationPermissionUiState,
    body: String,
    onGrant: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "location_permission_card",
) {
    val colors = NoorDesign.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(76.dp)
                    .background(colors.primarySoft, CircleShape),
            )
            NoorIcon(
                NoorIcons.Location,
                null,
                tint = colors.primary,
                size = 28.dp,
            )
        }

        NoorText(
            text = stringResource(R.string.location_permission_title),
            style = NoorDesign.type.title3,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        NoorText(
            text = body,
            style = NoorDesign.type.subheadline,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (permission == LocationPermissionUiState.DENIED_PERMANENT) {
            NoorText(
                text = stringResource(R.string.location_denied_body),
                style = NoorDesign.type.caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
            )
        }

        Box(Modifier.padding(top = 6.dp)) {
            if (permission == LocationPermissionUiState.DENIED_PERMANENT) {
                NoorPrimaryButton(
                    text = stringResource(R.string.action_open_settings),
                    onClick = onOpenSettings,
                )
            } else {
                NoorPrimaryButton(
                    text = stringResource(R.string.action_grant_location),
                    onClick = onGrant,
                )
            }
        }
    }
}
