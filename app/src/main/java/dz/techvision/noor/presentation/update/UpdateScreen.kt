package dz.techvision.noor.presentation.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.ui.fluent.FluentIcon
import dz.techvision.noor.ui.fluent.FluentIconButton
import dz.techvision.noor.ui.fluent.FluentLoadingState
import dz.techvision.noor.ui.fluent.FluentOutlinedButton
import dz.techvision.noor.ui.fluent.FluentScaffold
import dz.techvision.noor.ui.fluent.FluentSpacing
import dz.techvision.noor.ui.fluent.FluentText
import dz.techvision.noor.ui.fluent.FluentTheme
import dz.techvision.noor.ui.fluent.FluentTopBar
import dz.techvision.noor.update.UpdateStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The dedicated Update App screen.
 *
 * The screen is a pure projection of [UpdateViewModel] state: it never decides
 * whether an update exists, whether it is mandatory, or whether a download is
 * trustworthy.
 */
@Composable
fun UpdateScreen(
    viewModel: UpdateViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.onResumed() }

    FluentScaffold(
        modifier = modifier,
        topBar = {
            FluentTopBar(
                title = {
                    FluentText(
                        text = stringResource(R.string.update_screen_title),
                        style = FluentTheme.typography.titleLarge,
                        color = FluentTheme.colors.onSurface,
                    )
                },
                navigationIcon = {
                    FluentIconButton(onClick = onBack) {
                        FluentIcon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        },
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = FluentSpacing.l, vertical = FluentSpacing.l),
            verticalArrangement = Arrangement.spacedBy(FluentSpacing.m),
        ) {
            UpdateVersionSummary(state)

            if (state.status is UpdateStatus.Checking || state.status is UpdateStatus.Idle) {
                FluentLoadingState(
                    modifier = Modifier.fillMaxWidth(),
                    message = stringResource(R.string.update_checking),
                )
            } else {
                val release = (state.status as? UpdateStatus.Available)?.release
                if (release != null && (state.status as UpdateStatus.Available).mandatory) {
                    FluentText(
                        text = stringResource(R.string.update_mandatory_notice),
                        style = FluentTheme.typography.bodyMedium,
                        color = FluentTheme.colors.error,
                    )
                }

                UpdateActionArea(
                    state = state,
                    onStart = viewModel::startUpdate,
                    onCancel = viewModel::cancelDownload,
                    onRetryCheck = viewModel::checkForUpdates,
                    onOpenInstallSettings = {
                        runCatching {
                            context.startActivity(viewModel.installPermissionIntent())
                        }
                    },
                )

                if (release != null) {
                    ReleaseNotesSection(notes = release.releaseNotes)
                }

                UpdateCheckFooter(
                    lastCheckedAt = state.lastCheckedAt,
                    enabled = !state.isBusy,
                    onCheckAgain = viewModel::checkForUpdates,
                )
            }
        }
    }
}

/** "Last checked …" line plus the manual check action. */
@Composable
private fun UpdateCheckFooter(
    lastCheckedAt: Long?,
    enabled: Boolean,
    onCheckAgain: () -> Unit,
) {
    val lastCheckedText = lastCheckedAt?.let { millis ->
        runCatching {
            Instant.ofEpochMilli(millis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
        }.getOrNull()
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(FluentSpacing.m),
    ) {
        FluentText(
            text = lastCheckedText?.let { stringResource(R.string.update_last_checked, it) }
                ?: stringResource(R.string.update_never_checked),
            style = FluentTheme.typography.bodySmall,
            color = FluentTheme.colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        FluentOutlinedButton(onClick = onCheckAgain, enabled = enabled) {
            FluentIcon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            androidx.compose.foundation.layout.Spacer(Modifier.size(FluentSpacing.s))
            FluentText(
                text = stringResource(R.string.update_check_again),
                style = FluentTheme.typography.labelLarge,
            )
        }
    }
}
