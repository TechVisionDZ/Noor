package dz.techvision.noor.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import dz.techvision.noor.R
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.fluent.*
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FluentScaffold(
        modifier = modifier,
        topBar = {
            FluentTopBar(
                title = { FluentText(stringResource(R.string.settings_privacy_menu_title)) },
                navigationIcon = {
                    FluentIconButton(onClick = onBack) {
                        FluentIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(NoorDimens.Md),
            verticalArrangement = Arrangement.spacedBy(NoorDimens.Md),
        ) {
            FluentCard(
                modifier = Modifier.fillMaxWidth(),
                colors = FluentCardDefaults.cardColors(
                    containerColor = FluentTheme.colors.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(NoorDimens.Md),
                    verticalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                ) {
                    FluentText(
                        text = stringResource(R.string.privacy_policy_header),
                        style = FluentTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = FluentTheme.colors.primary,
                    )
                    FluentText(
                        text = stringResource(R.string.privacy_policy_body),
                        style = FluentTheme.typography.bodyLarge,
                        color = FluentTheme.colors.onSurfaceVariant,
                    )
                }
            }

            FluentCard(
                modifier = Modifier.fillMaxWidth(),
                colors = FluentCardDefaults.cardColors(
                    containerColor = FluentTheme.colors.surfaceVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(NoorDimens.Md),
                    verticalArrangement = Arrangement.spacedBy(NoorDimens.Sm),
                ) {
                    FluentText(
                        text = stringResource(R.string.privacy_policy_permissions_heading),
                        style = FluentTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = FluentTheme.colors.primary,
                    )
                    FluentText(
                        text = stringResource(R.string.privacy_policy_permissions_body),
                        style = FluentTheme.typography.bodyLarge,
                        color = FluentTheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
