package dz.techvision.noor.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.ui.theme.NoorDimens
import dz.techvision.noor.ui.fluent.*
@Composable
fun AboutNoorScreen(
    versionName: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FluentScaffold(
        modifier = modifier,
        topBar = {
            FluentTopBar(
                title = { FluentText(stringResource(R.string.settings_about_title)) },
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.size(NoorDimens.Sm))
            FluentIcon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = FluentTheme.colors.primary,
            )
            FluentText(
                text = stringResource(R.string.app_name),
                style = FluentTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = FluentTheme.colors.onSurface,
            )
            if (versionName != null) {
                FluentText(
                    text = "${stringResource(R.string.settings_version_title)} $versionName",
                    style = FluentTheme.typography.titleMedium,
                    color = FluentTheme.colors.primary,
                )
            }

            Spacer(Modifier.size(NoorDimens.Sm))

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
                        text = stringResource(R.string.settings_about_body),
                        style = FluentTheme.typography.bodyLarge,
                        color = FluentTheme.colors.onSurfaceVariant,
                    )
                }
            }

            FluentCard(
                modifier = Modifier.fillMaxWidth(),
                colors = FluentCardDefaults.cardColors(
                    containerColor = FluentTheme.colors.primaryContainer.copy(alpha = 0.3f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(NoorDimens.Md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    FluentText(
                        text = stringResource(R.string.developer_credit),
                        style = FluentTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FluentTheme.colors.primary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(Modifier.size(NoorDimens.Md))

            FluentText(
                text = stringResource(R.string.quran_source_attribution),
                style = FluentTheme.typography.bodySmall,
                color = FluentTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            FluentText(
                text = stringResource(R.string.quran_audio_attribution),
                style = FluentTheme.typography.bodySmall,
                color = FluentTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            FluentText(
                text = stringResource(R.string.adhan_audio_attribution),
                style = FluentTheme.typography.bodySmall,
                color = FluentTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
