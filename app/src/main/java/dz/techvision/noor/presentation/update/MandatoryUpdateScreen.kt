package dz.techvision.noor.presentation.update

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.ui.fluent.FluentCard
import dz.techvision.noor.ui.fluent.FluentIcon
import dz.techvision.noor.ui.fluent.FluentScaffold
import dz.techvision.noor.ui.fluent.FluentSpacing
import dz.techvision.noor.ui.fluent.FluentSurface
import dz.techvision.noor.ui.fluent.FluentText
import dz.techvision.noor.ui.fluent.FluentTheme
import dz.techvision.noor.update.MandatoryGate

/**
 * Full-screen mandatory update gate.
 *
 * The gate is shown instead of the application, not on top of it, and it
 * cannot be dismissed: back is consumed, there is no close affordance and the
 * screen offers only download/install plus a retry. It disappears when the
 * installed versionCode reaches the required version, which is verified by
 * re-reading the package — not by trusting the download or the installer.
 */
@Composable
fun MandatoryUpdateScreen(
    viewModel: UpdateViewModel,
    gate: MandatoryGate,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = FluentTheme.colors

    BackHandler(enabled = true) {
        // Deliberately ignored: the required build must be installed first.
    }

    FluentScaffold(
        modifier = modifier,
        containerColor = colors.background,
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = FluentSpacing.l, vertical = FluentSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FluentSpacing.m),
        ) {
            FluentSurface(
                modifier = Modifier.size(56.dp),
                shape = dz.techvision.noor.ui.fluent.FluentShapes.circle,
                color = colors.errorContainer,
                contentColor = colors.onErrorContainer,
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    FluentIcon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            FluentText(
                text = stringResource(R.string.update_mandatory_screen_title),
                style = FluentTheme.typography.headlineSmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )

            FluentText(
                text = stringResource(
                    R.string.update_mandatory_screen_body,
                    gate.release.versionName,
                ),
                style = FluentTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = FluentSpacing.readingMax),
            )

            FluentCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = FluentSpacing.l,
            ) {
                FluentText(
                    text = stringResource(R.string.update_mandatory_why),
                    style = FluentTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(FluentSpacing.s))
                RequiredVersionLine(gate.release)
                Spacer(Modifier.height(FluentSpacing.xs))
                UpdateInfoRow(
                    label = stringResource(R.string.update_current_version_label),
                    value = gate.installed.versionName.ifBlank { "—" },
                )
            }

            UpdateActionArea(
                state = state,
                onStart = viewModel::startUpdate,
                onCancel = viewModel::cancelDownload,
                onRetryCheck = viewModel::checkForUpdates,
                onOpenInstallSettings = {
                    runCatching { context.startActivity(viewModel.installPermissionIntent()) }
                },
                modifier = Modifier.fillMaxWidth(),
                releaseOverride = gate.release,
            )

            ReleaseNotesSection(
                notes = gate.release.releaseNotes,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                FluentText(
                    text = stringResource(R.string.update_mandatory_footer),
                    style = FluentTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
