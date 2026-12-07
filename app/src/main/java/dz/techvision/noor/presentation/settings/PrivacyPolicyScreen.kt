package dz.techvision.noor.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorAuroraBackground
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    Box(modifier.fillMaxSize()) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = stringResource(R.string.settings_privacy_menu_title),
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NoorSpacing.screenPadding)
                    .padding(bottom = NoorSpacing.xxl),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                PrivacySection(
                    heading = stringResource(R.string.privacy_policy_header),
                    body = stringResource(R.string.privacy_policy_body),
                )
                PrivacySection(
                    heading = stringResource(R.string.privacy_policy_permissions_heading),
                    body = stringResource(R.string.privacy_policy_permissions_body),
                )
            }
        }
    }
}

@Composable
private fun PrivacySection(heading: String, body: String) {
    val colors = NoorDesign.colors
    GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
        Column(
            Modifier.padding(NoorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
        ) {
            NoorText(
                text = heading,
                style = NoorDesign.type.headline,
                color = colors.accent,
            )
            NoorText(
                text = body,
                style = NoorDesign.type.body,
                color = colors.textSecondary,
            )
        }
    }
}
