package dz.techvision.noor.presentation.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.quran.QuranAudioPlaybackState
import dz.techvision.noor.domain.model.quran.Reciter
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorBottomSheet
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorRadio
import dz.techvision.noor.ui.design.NoorSlider
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorSpinner
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.noorPressable

/**
 * Floating glass player under the reader.
 *
 * Play/pause acts on the ayah the reader is focused on; prev/next step through
 * the surah; repeat restarts the surah when it ends.
 */
@Composable
fun QuranAudioBar(
    state: QuranAudioPlaybackState,
    reciters: List<Reciter>,
    onTogglePlayback: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onRepeatChange: (Boolean) -> Unit,
    onReciterSelected: (Reciter) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showReciterSheet by remember { mutableStateOf(false) }
    val colors = NoorDesign.colors
    val isActive = state.currentAyah != null
    val playLabel = if (state.isPlaying) {
        stringResource(R.string.quran_audio_pause)
    } else {
        stringResource(R.string.quran_audio_play)
    }

    GlassPane(
        modifier = modifier
            .fillMaxWidth()
            .testTag("quran_audio_bar"),
        tint = if (colors.isDark) {
            colors.surfaceSecondary.copy(alpha = 0.94f)
        } else {
            colors.glassTintStrong
        },
    ) {
        Column(Modifier.padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)) {
            state.error?.let { error ->
                NoorText(
                    text = stringResource(error.messageRes),
                    style = NoorDesign.type.caption,
                    color = colors.danger,
                    modifier = Modifier.testTag("quran_audio_error"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AudioControl(
                    icon = NoorIcons.Previous,
                    enabled = isActive,
                    label = stringResource(R.string.quran_audio_previous),
                    testTag = "quran_audio_previous",
                    onClick = onPrevious,
                )
                PlayControl(
                    isPlaying = state.isPlaying,
                    loading = state.isBuffering,
                    label = playLabel,
                    onClick = onTogglePlayback,
                )
                AudioControl(
                    icon = NoorIcons.Next,
                    enabled = isActive,
                    label = stringResource(R.string.quran_audio_next),
                    testTag = "quran_audio_next",
                    onClick = onNext,
                )
                AudioControl(
                    icon = NoorIcons.Repeat,
                    enabled = true,
                    label = stringResource(R.string.quran_audio_repeat),
                    testTag = "quran_audio_repeat",
                    active = state.repeatCurrentSurah,
                    onClick = { onRepeatChange(!state.repeatCurrentSurah) },
                )
                Spacer(Modifier.weight(1f))
                ReciterButton(
                    reciter = state.reciter,
                    onClick = { showReciterSheet = true },
                )
            }

            AudioSeekRow(state = state, onSeek = onSeek)
        }
    }

    if (showReciterSheet) {
        NoorBottomSheet(
            onDismissRequest = { showReciterSheet = false },
            title = stringResource(R.string.quran_audio_reciter_sheet_title),
        ) {
            Column(Modifier.fillMaxWidth()) {
                NoorText(
                    text = stringResource(R.string.quran_audio_reciter_sheet_note),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                val selectedLabel = stringResource(R.string.quran_audio_reciter_selected)
                reciters.forEach { reciter ->
                    val selected = reciter.id == state.reciter.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .background(
                                if (selected) {
                                    colors.primarySoft.copy(alpha = 0.6f)
                                } else {
                                    Color.Transparent
                                },
                                CircleShape,
                            )
                            .noorPressable(
                                role = androidx.compose.ui.semantics.Role.RadioButton,
                                onClick = {
                                    onReciterSelected(reciter)
                                    showReciterSheet = false
                                },
                            )
                            .padding(horizontal = 14.dp)
                            .testTag("quran_reciter_${reciter.id}")
                            .semantics { stateDescription = selectedLabel },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        NoorRadio(selected = selected)
                        Column {
                            NoorText(
                                text = stringResource(reciter.nameKey.labelRes),
                                style = NoorDesign.type.body,
                                color = colors.textPrimary,
                            )
                            NoorText(
                                text = stringResource(reciter.style.labelRes),
                                style = NoorDesign.type.caption,
                                color = colors.textTertiary,
                            )
                        }
                    }
                }
                Spacer(Modifier.size(NoorSpacing.xs))
            }
        }
    }
}

@Composable
private fun AudioControl(
    icon: ImageVector,
    enabled: Boolean,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    val colors = NoorDesign.colors
    val tint = when {
        active -> colors.primary
        enabled -> colors.textPrimary
        else -> colors.textTertiary.copy(alpha = 0.4f)
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .noorPressable(
                enabled = enabled,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = onClick,
            )
            .testTag(testTag)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        NoorIcon(icon, null, tint = tint, size = 19.dp)
    }
}

@Composable
private fun PlayControl(
    isPlaying: Boolean,
    loading: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val colors = NoorDesign.colors
    Box(
        modifier = Modifier
            .size(46.dp)
            .background(
                Brush.verticalGradient(listOf(colors.primary, colors.heroMiddle)),
                CircleShape,
            )
            .noorPressable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .testTag("quran_audio_toggle")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            NoorSpinner(color = colors.onPrimary, size = 18.dp, strokeWidth = 2.dp)
        } else {
            NoorIcon(
                icon = if (isPlaying) NoorIcons.Pause else NoorIcons.Play,
                contentDescription = null,
                tint = colors.onPrimary,
                size = 18.dp,
            )
        }
    }
}

@Composable
private fun AudioSeekRow(
    state: QuranAudioPlaybackState,
    onSeek: (Long) -> Unit,
) {
    val colors = NoorDesign.colors
    val duration = state.durationMs.coerceAtLeast(0L)
    val position = state.positionMs.coerceIn(0L, duration.coerceAtLeast(0L))
    val hasQueue = state.currentAyah != null
    val positionLabel = stringResource(
        R.string.quran_audio_position_fmt,
        formatAudioTimestamp(position),
        formatAudioTimestamp(duration),
    )
    Column(Modifier.fillMaxWidth()) {
        NoorSlider(
            value = position.toFloat(),
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..duration.coerceAtLeast(1L).toFloat(),
            enabled = hasQueue && duration > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quran_audio_seek")
                .clearAndSetSemantics { contentDescription = positionLabel },
        )
        NoorText(
            text = positionLabel,
            style = NoorDesign.type.caption,
            color = colors.textTertiary,
        )
    }
}

@Composable
private fun ReciterButton(reciter: Reciter, onClick: () -> Unit) {
    val colors = NoorDesign.colors
    val reciterName = stringResource(reciter.nameKey.labelRes)
    val label = stringResource(R.string.quran_audio_reciter_fmt, reciterName)

    Row(
        modifier = Modifier
            .background(colors.primarySoft, CircleShape)
            .noorPressable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("quran_audio_reciter_button")
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        NoorText(
            text = reciterName,
            style = NoorDesign.type.caption,
            color = colors.onPrimarySoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 88.dp),
        )
        NoorIcon(
            NoorIcons.ChevronDown,
            null,
            tint = colors.onPrimarySoft,
            size = 12.dp,
        )
    }
}
