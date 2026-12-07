package dz.techvision.noor.presentation.tasbih

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.tasbih.TasbihSession
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorChip
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorDialog
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorProgressRing
import dz.techvision.noor.ui.design.NoorScreen
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTextButton
import dz.techvision.noor.ui.design.NoorTextField
import dz.techvision.noor.ui.design.noorPressable

/**
 * The tasbih counter.
 *
 * A single large circular target, a live ring, and the two corrections a
 * person actually needs (undo, reset). The layout is static on purpose: rapid
 * tapping must never wait for an animation.
 */
@Composable
fun TasbihScreen(
    modifier: Modifier = Modifier,
    viewModel: TasbihViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = NoorDesign.colors
    var showCustomTarget by remember { mutableStateOf(false) }

    NoorScreen(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
    ) {
        Column(Modifier.fillMaxWidth()) {
            NoorText(
                text = stringResource(R.string.tasbih_title),
                style = NoorDesign.type.largeTitle,
                color = colors.textPrimary,
            )
            NoorText(
                text = stringResource(R.string.tasbih_target_title),
                style = NoorDesign.type.subheadline,
                color = colors.textSecondary,
            )
        }

        TasbihCounter(
            count = state.count,
            target = state.target,
            fraction = state.fraction,
            isComplete = state.isComplete,
            onIncrement = viewModel::increment,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CorrectionButton(
                icon = NoorIcons.Minus,
                label = stringResource(R.string.tasbih_undo_desc),
                enabled = state.canDecrement,
                onClick = viewModel::decrement,
                testTag = "tasbih_undo",
            )
            Spacer(Modifier.weight(1f))
            CorrectionButton(
                icon = NoorIcons.Refresh,
                label = stringResource(R.string.tasbih_reset_desc),
                enabled = true,
                onClick = viewModel::reset,
                testTag = "tasbih_reset",
            )
        }

        GlassPane(onClick = null, modifier = Modifier.fillMaxWidth(), elevated = false) {
            Column(Modifier.padding(NoorSpacing.md)) {
                NoorText(
                    text = stringResource(R.string.tasbih_target_title).uppercase(),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                )
                Spacer(Modifier.size(NoorSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.presets.forEach { preset ->
                        NoorChip(
                            label = preset.toString(),
                            selected = preset == state.target,
                            onClick = { viewModel.setTarget(preset) },
                            modifier = Modifier.testTag("tasbih_target_$preset"),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    NoorTextButton(
                        text = if (TasbihSession.PRESETS.contains(state.target)) {
                            stringResource(R.string.tasbih_target_custom)
                        } else {
                            stringResource(R.string.tasbih_target_current_fmt, state.target)
                        },
                        onClick = { showCustomTarget = true },
                        modifier = Modifier.testTag("tasbih_target_custom"),
                    )
                }
            }
        }
    }

    if (showCustomTarget) {
        CustomTargetDialog(
            current = state.target,
            onDismiss = { showCustomTarget = false },
            onConfirm = { value ->
                viewModel.setTarget(value)
                showCustomTarget = false
            },
        )
    }
}

@Composable
private fun TasbihCounter(
    count: Int,
    target: Int,
    fraction: Float,
    isComplete: Boolean,
    onIncrement: () -> Unit,
) {
    val colors = NoorDesign.colors
    val tapLabel = stringResource(R.string.tasbih_tap_desc, count, target)
    val progressLabel = if (isComplete) {
        stringResource(R.string.tasbih_complete, target)
    } else {
        stringResource(R.string.tasbih_remaining_fmt, target - count, target)
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .size(268.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.primarySoft.copy(alpha = 0.5f),
                                Color.Transparent,
                            ),
                        ),
                        CircleShape,
                    ),
            )
            NoorProgressRing(
                progress = fraction,
                modifier = Modifier
                    .size(260.dp)
                    .testTag("tasbih_progress"),
                strokeWidth = 12.dp,
                color = if (isComplete) colors.accent else colors.primary,
            )
            Box(
                modifier = Modifier
                    .size(216.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.glassTintStrong,
                                colors.glassTint,
                            ),
                        ),
                        CircleShape,
                    )
                    .noorPressable(
                        role = androidx.compose.ui.semantics.Role.Button,
                        onClick = onIncrement,
                    )
                    .testTag("tasbih_tap_area")
                    .semantics {
                        contentDescription = tapLabel
                        liveRegion = LiveRegionMode.Polite
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NoorText(
                        text = count.toString(),
                        style = NoorDesign.type.numeric.copy(
                            fontSize = NoorDesign.type.numeric.fontSize * 2.1f,
                        ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("tasbih_count"),
                    )
                    NoorText(
                        text = "/ $target",
                        style = NoorDesign.type.footnote,
                        color = colors.textTertiary,
                    )
                }
            }
        }

        NoorText(
            text = progressLabel,
            style = NoorDesign.type.callout,
            color = if (isComplete) colors.accent else colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tasbih_progress_label"),
        )
    }
}

@Composable
private fun CorrectionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colors = NoorDesign.colors
    Box(
        modifier = Modifier
            .size(56.dp)
            .background(if (enabled) colors.glassTint else colors.glassTint.copy(alpha = 0.3f), CircleShape)
            .noorPressable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        NoorIcon(
            icon = icon,
            contentDescription = null,
            tint = if (enabled) colors.textPrimary else colors.textTertiary,
            size = 20.dp,
        )
    }
}

@Composable
private fun CustomTargetDialog(
    current: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(current.toString()) }
    val parsed = text.trim().toIntOrNull()
    val isValid = parsed != null && parsed in TasbihSession.MIN_TARGET..TasbihSession.MAX_TARGET

    NoorDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.tasbih_target_dialog_title),
        body = {
            NoorTextField(
                value = text,
                onValueChange = { input -> text = input.filter { it.isDigit() }.take(5) },
                label = stringResource(R.string.tasbih_target_dialog_label),
                isError = text.isNotEmpty() && !isValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                inputModifier = Modifier.testTag("tasbih_target_input"),
            )
        },
        confirmLabel = stringResource(R.string.action_save),
        onConfirm = { parsed?.let(onConfirm) },
        confirmEnabled = isValid,
        dismissLabel = stringResource(R.string.action_cancel),
    )
}
