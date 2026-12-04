package dz.techvision.noor.presentation.update

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.ui.fluent.FluentButton
import dz.techvision.noor.ui.fluent.FluentCard
import dz.techvision.noor.ui.fluent.FluentDivider
import dz.techvision.noor.ui.fluent.FluentIcon
import dz.techvision.noor.ui.fluent.FluentOutlinedButton
import dz.techvision.noor.ui.fluent.FluentPrimaryButton
import dz.techvision.noor.ui.fluent.FluentProgressIndicator
import dz.techvision.noor.ui.fluent.FluentSpacing
import dz.techvision.noor.ui.fluent.FluentStatusPill
import dz.techvision.noor.ui.fluent.FluentStatusTone
import dz.techvision.noor.ui.fluent.FluentSurface
import dz.techvision.noor.ui.fluent.FluentText
import dz.techvision.noor.ui.fluent.FluentTheme
import dz.techvision.noor.update.DownloadFailure
import dz.techvision.noor.update.InstallationFailure
import dz.techvision.noor.update.ReleaseInfo
import dz.techvision.noor.update.UpdateFailure
import dz.techvision.noor.update.UpdateStatus
import dz.techvision.noor.update.UpdateUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Formatting helpers shared by the update screens. */
internal object UpdateFormat {
    fun size(context: android.content.Context, bytes: Long?): String? =
        bytes?.takeIf { it > 0L }?.let { Formatter.formatShortFileSize(context, it) }

    fun date(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        return runCatching {
            Instant.parse(iso)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        }.getOrNull()
    }
}

/** Small labelled value row used inside the version summary card. */
@Composable
internal fun UpdateInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluentText(
            text = label,
            style = FluentTheme.typography.bodyMedium,
            color = FluentTheme.colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        FluentText(
            text = value,
            style = FluentTheme.typography.titleSmall,
            color = FluentTheme.colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Shows the installed build, the published build and the policy badge that
 * applies. This is the shared header of both the update screen and the
 * mandatory gate.
 */
@Composable
internal fun UpdateVersionSummary(
    state: UpdateUiState,
    modifier: Modifier = Modifier,
) {
    val release = when (val status = state.status) {
        is UpdateStatus.Available -> status.release
        is UpdateStatus.Unavailable -> status.cachedRelease
        else -> null
    }
    val mandatory = (state.status as? UpdateStatus.Available)?.mandatory == true
    val colors = FluentTheme.colors

    FluentCard(modifier = modifier, contentPadding = FluentSpacing.l) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FluentSurface(
                modifier = Modifier.size(40.dp),
                shape = FluentShapesCircle,
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    FluentIcon(
                        imageVector = Icons.Rounded.NewReleases,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(FluentSpacing.m))
            Column(Modifier.weight(1f)) {
                val headline = if (release != null) {
                    stringResource(R.string.update_available_title, release.versionName)
                } else {
                    stringResource(R.string.update_current_version_label)
                }
                FluentText(
                    text = headline,
                    style = FluentTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                FluentText(
                    text = stringResource(
                        R.string.update_current_version_value,
                        state.installed.versionName.ifBlank { "—" },
                        state.installed.versionCode,
                    ),
                    style = FluentTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            when {
                mandatory -> FluentStatusPill(
                    text = stringResource(R.string.settings_update_mandatory_badge),
                    tone = FluentStatusTone.Error,
                )
                release != null -> FluentStatusPill(
                    text = stringResource(R.string.settings_update_available_badge),
                    tone = FluentStatusTone.Success,
                )
            }
        }

        if (release != null) {
            Spacer(Modifier.height(FluentSpacing.m))
            FluentDivider()
            Spacer(Modifier.height(FluentSpacing.m))
            UpdateInfoRow(
                label = stringResource(R.string.update_latest_version_label),
                value = release.versionName + " (" + release.versionCode.toString() + ")",
            )
            val published = UpdateFormat.date(release.publishedAt)
            if (published != null) {
                Spacer(Modifier.height(FluentSpacing.xs))
                UpdateInfoRow(
                    label = stringResource(R.string.update_released_on_label),
                    value = published,
                )
            }
            val size = UpdateFormat.size(LocalContext.current, release.apkSizeBytes)
            if (size != null) {
                Spacer(Modifier.height(FluentSpacing.xs))
                UpdateInfoRow(
                    label = stringResource(R.string.update_download_size_label),
                    value = size,
                )
            }
        }
    }
}

/** Renders release notes: headings, bullets and paragraphs, never truncated. */
@Composable
internal fun ReleaseNotesSection(notes: String, modifier: Modifier = Modifier) {
    val text = notes.trim()
    FluentCard(modifier = modifier, contentPadding = FluentSpacing.l) {
        FluentText(
            text = stringResource(R.string.update_release_notes_title),
            style = FluentTheme.typography.titleMedium,
            color = FluentTheme.colors.onSurface,
        )
        Spacer(Modifier.height(FluentSpacing.m))
        if (text.isEmpty()) {
            FluentText(
                text = stringResource(R.string.update_no_release_notes),
                style = FluentTheme.typography.bodyMedium,
                color = FluentTheme.colors.onSurfaceVariant,
            )
        } else {
            text.lines().forEach { rawLine ->
                val line = rawLine.trimEnd()
                when {
                    line.isBlank() -> Spacer(Modifier.height(FluentSpacing.s))
                    line.startsWith("### ") -> FluentText(
                        text = line.removePrefix("### "),
                        style = FluentTheme.typography.titleSmall,
                        color = FluentTheme.colors.onSurface,
                    )
                    line.startsWith("## ") -> FluentText(
                        text = line.removePrefix("## "),
                        style = FluentTheme.typography.titleMedium,
                        color = FluentTheme.colors.onSurface,
                    )
                    line.startsWith("# ") -> FluentText(
                        text = line.removePrefix("# "),
                        style = FluentTheme.typography.titleLarge,
                        color = FluentTheme.colors.onSurface,
                    )
                    line.startsWith("- ") || line.startsWith("* ") -> Row(
                        modifier = Modifier.padding(vertical = 1.dp),
                    ) {
                        FluentText(
                            text = "•",
                            style = FluentTheme.typography.bodyLarge,
                            color = FluentTheme.colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(FluentSpacing.s))
                        FluentText(
                            text = line.drop(2),
                            style = FluentTheme.typography.bodyMedium,
                            color = FluentTheme.colors.onSurface,
                        )
                    }
                    line.startsWith("> ") -> FluentText(
                        text = line.removePrefix("> "),
                        style = FluentTheme.typography.bodyMedium,
                        color = FluentTheme.colors.onSurfaceVariant,
                    )
                    else -> FluentText(
                        text = line,
                        style = FluentTheme.typography.bodyMedium,
                        color = FluentTheme.colors.onSurface,
                    )
                }
            }
        }
    }
}

/**
 * Download/install area: progress, permission guidance, errors and the primary
 * action. Shared so the mandatory gate behaves identically to the normal
 * screen.
 */
@Composable
internal fun UpdateActionArea(
    state: UpdateUiState,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onRetryCheck: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * Release to act on when the status itself is not [UpdateStatus.Available].
     * The mandatory gate passes its confirmed release here so the download
     * action stays reachable when the check failed offline.
     */
    releaseOverride: ReleaseInfo? = null,
) {
    val context = LocalContext.current
    val status = state.status
    val release = releaseOverride ?: (status as? UpdateStatus.Available)?.release
    val colors = FluentTheme.colors

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(FluentSpacing.m)) {
        if (state.installation.needsInstallPermission) {
            FluentCard(
                colors = dz.techvision.noor.ui.fluent.FluentCardDefaults.cardColors(
                    containerColor = colors.tertiaryContainer,
                    contentColor = colors.onTertiaryContainer,
                ),
                contentPadding = FluentSpacing.l,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(FluentSpacing.s))
                    FluentText(
                        text = stringResource(R.string.update_install_permission_title),
                        style = FluentTheme.typography.titleSmall,
                        color = colors.onTertiaryContainer,
                    )
                }
                Spacer(Modifier.height(FluentSpacing.s))
                FluentText(
                    text = stringResource(R.string.update_install_permission_body),
                    style = FluentTheme.typography.bodyMedium,
                    color = colors.onTertiaryContainer,
                )
                Spacer(Modifier.height(FluentSpacing.m))
                FluentOutlinedButton(onClick = onOpenInstallSettings) {
                    FluentIcon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(FluentSpacing.s))
                    FluentText(
                        text = stringResource(R.string.update_open_permission_settings),
                        style = FluentTheme.typography.labelLarge,
                    )
                }
            }
        }

        if (state.download.running) {
            FluentCard(contentPadding = FluentSpacing.l) {
                val fraction = state.download.fraction
                if (fraction != null) {
                    FluentProgressIndicator(progress = { fraction })
                } else {
                    FluentProgressIndicator()
                }
                Spacer(Modifier.height(FluentSpacing.s))
                val downloaded = UpdateFormat.size(context, state.download.downloadedBytes) ?: "0"
                val total = UpdateFormat.size(context, state.download.totalBytes)
                FluentText(
                    text = if (total != null) {
                        stringResource(R.string.update_downloading, downloaded, total)
                    } else {
                        stringResource(R.string.update_downloading_unknown, downloaded)
                    },
                    style = FluentTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(FluentSpacing.m))
                FluentOutlinedButton(onClick = onCancel) {
                    FluentText(
                        text = stringResource(R.string.update_cancel),
                        style = FluentTheme.typography.labelLarge,
                    )
                }
            }
        }

        val downloadFailure = state.download.failure
        if (downloadFailure != null && downloadFailure != DownloadFailure.Cancelled) {
            UpdateProblemCard(
                title = stringResource(R.string.update_error_title),
                body = downloadFailureText(downloadFailure),
            )
        }

        val installFailure = state.installation.failure
        if (installFailure != null) {
            UpdateProblemCard(
                title = stringResource(R.string.update_error_title),
                body = installationFailureText(installFailure),
            )
        }

        if (state.installation.awaitingUserConfirmation) {
            FluentCard(contentPadding = FluentSpacing.l) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon(
                        Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(FluentSpacing.s))
                    FluentText(
                        text = stringResource(R.string.update_awaiting_confirmation),
                        style = FluentTheme.typography.bodyMedium,
                        color = colors.onSurface,
                    )
                }
            }
        }

        if (status is UpdateStatus.Unavailable) {
            UpdateProblemCard(
                title = unavailableTitle(status.failure),
                body = unavailableBody(status.failure, status.cachedMandatory),
            )
            FluentOutlinedButton(
                onClick = onRetryCheck,
                modifier = Modifier.fillMaxWidth(),
            ) {
                FluentText(
                    text = stringResource(R.string.update_retry),
                    style = FluentTheme.typography.labelLarge,
                )
            }
        }

        if (release != null && !state.download.running) {
            FluentPrimaryButton(
                text = stringResource(
                    if (state.download.failure != null || state.installation.failure != null ||
                        state.installation.needsInstallPermission
                    ) {
                        R.string.update_retry_update
                    } else {
                        R.string.update_download_install
                    },
                ),
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (status is UpdateStatus.UpToDate) {
            FluentCard(contentPadding = FluentSpacing.l) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FluentIcon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(FluentSpacing.s))
                    Column {
                        FluentText(
                            text = stringResource(R.string.update_up_to_date_title),
                            style = FluentTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        FluentText(
                            text = stringResource(
                                R.string.update_up_to_date_body,
                                status.current.versionName,
                            ),
                            style = FluentTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateProblemCard(title: String, body: String) {
    val colors = FluentTheme.colors
    FluentCard(
        colors = dz.techvision.noor.ui.fluent.FluentCardDefaults.cardColors(
            containerColor = colors.errorContainer,
            contentColor = colors.onErrorContainer,
        ),
        contentPadding = FluentSpacing.l,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FluentIcon(Icons.Rounded.ErrorOutline, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(FluentSpacing.s))
            FluentText(
                text = title,
                style = FluentTheme.typography.titleSmall,
                color = colors.onErrorContainer,
            )
        }
        Spacer(Modifier.height(FluentSpacing.xs))
        FluentText(
            text = body,
            style = FluentTheme.typography.bodyMedium,
            color = colors.onErrorContainer,
        )
    }
}

@Composable
private fun unavailableTitle(failure: UpdateFailure): String = when (failure) {
    UpdateFailure.Network -> stringResource(R.string.update_error_network_title)
    UpdateFailure.NoRelease -> stringResource(R.string.update_error_no_release_title)
    is UpdateFailure.Http -> stringResource(R.string.update_error_http_title)
    UpdateFailure.RateLimited -> stringResource(R.string.update_error_rate_limit_title)
    is UpdateFailure.InvalidMetadata -> stringResource(R.string.update_error_metadata_title)
    UpdateFailure.MalformedResponse -> stringResource(R.string.update_error_metadata_title)
}

@Composable
private fun unavailableBody(failure: UpdateFailure, cachedMandatory: Boolean): String = when (failure) {
    UpdateFailure.Network -> if (cachedMandatory) {
        stringResource(R.string.update_error_offline_mandatory)
    } else {
        stringResource(R.string.update_error_network_body)
    }
    UpdateFailure.NoRelease -> stringResource(R.string.update_error_no_release_body)
    is UpdateFailure.Http -> stringResource(R.string.update_error_http_body, failure.code)
    UpdateFailure.RateLimited -> stringResource(R.string.update_error_rate_limit_body)
    is UpdateFailure.InvalidMetadata -> stringResource(R.string.update_error_metadata_body, failure.detail)
    UpdateFailure.MalformedResponse -> stringResource(R.string.update_error_metadata_body, "")
}

@Composable
private fun downloadFailureText(failure: DownloadFailure): String = when (failure) {
    DownloadFailure.Network -> stringResource(R.string.update_error_download)
    is DownloadFailure.Http -> stringResource(R.string.update_error_http_body, failure.code)
    DownloadFailure.ChecksumMismatch -> stringResource(R.string.update_error_checksum)
    DownloadFailure.PackageMismatch -> stringResource(R.string.update_error_package)
    DownloadFailure.Downgrade -> stringResource(R.string.update_error_downgrade)
    DownloadFailure.SignatureMismatch -> stringResource(R.string.update_error_signature)
    is DownloadFailure.UnsupportedRelease -> stringResource(R.string.update_error_metadata_body, failure.detail)
    DownloadFailure.Cancelled -> stringResource(R.string.update_error_download)
}

@Composable
private fun installationFailureText(failure: InstallationFailure): String = when (failure) {
    InstallationFailure.PermissionDenied -> stringResource(R.string.update_install_permission_body)
    InstallationFailure.SessionFailed -> stringResource(R.string.update_error_install)
    is InstallationFailure.Rejected -> stringResource(R.string.update_error_install_detail, failure.detail)
}

/** Shared 40dp circle shape so both screens use the same visual language. */
internal val FluentShapesCircle
    get() = dz.techvision.noor.ui.fluent.FluentShapes.circle

/** Divider used to separate the summary from the notes block. */
@Composable
internal fun UpdateSectionGap() {
    Spacer(Modifier.height(FluentSpacing.l))
}

/** Shared cloud-off icon import keeps the unavailable state recognisable. */
internal val UpdateOfflineIcon = Icons.Rounded.CloudOff

/** Kept for call sites that want the manual check button with an icon. */
@Composable
internal fun UpdateCheckAgainButton(onClick: () -> Unit, enabled: Boolean = true) {
    FluentButton(onClick = onClick, enabled = enabled) {
        FluentIcon(
            imageVector = Icons.Rounded.NewReleases,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(FluentSpacing.s))
        FluentText(
            text = stringResource(R.string.update_check_again),
            style = FluentTheme.typography.labelLarge,
        )
    }
}

/** Version-specific label used by the mandatory gate. */
@Composable
internal fun RequiredVersionLine(release: ReleaseInfo) {
    FluentText(
        text = stringResource(
            R.string.update_mandatory_required_version,
            release.requiredVersionCode,
        ),
        style = FluentTheme.typography.bodyMedium,
        color = FluentTheme.colors.onSurfaceVariant,
    )
}
