package dz.techvision.noor.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorAuroraBackground
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorFullLogo
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.NoorTopBar
import dz.techvision.noor.ui.design.OrnamentalRule

@Composable
fun AboutNoorScreen(
    versionName: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NoorDesign.colors
    Box(modifier.fillMaxSize()) {
        NoorAuroraBackground()
        Column(Modifier.fillMaxSize()) {
            NoorTopBar(
                title = stringResource(R.string.settings_about_title),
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
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.size(NoorSpacing.sm))
                NoorFullLogo(markSize = 92.dp)

                if (versionName != null) {
                    Box(
                        Modifier
                            .background(colors.primarySoft, CircleShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        NoorText(
                            text = "${stringResource(R.string.settings_version_title)} $versionName",
                            style = NoorDesign.type.caption,
                            color = colors.onPrimarySoft,
                        )
                    }
                }

                OrnamentalRule(
                    Modifier
                        .fillMaxWidth(0.6f)
                        .size(width = 160.dp, height = 20.dp),
                )

                GlassPane(modifier = Modifier.fillMaxWidth(), elevated = false) {
                    Column(
                        Modifier.padding(NoorSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NoorText(
                            text = stringResource(R.string.settings_about_body),
                            style = NoorDesign.type.body,
                            color = colors.textSecondary,
                        )
                    }
                }

                GlassPane(modifier = Modifier.fillMaxWidth(), tint = colors.primarySoft.copy(alpha = 0.7f), elevated = false) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(NoorSpacing.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        NoorText(
                            text = stringResource(R.string.developer_credit),
                            style = NoorDesign.type.footnote,
                            color = colors.onPrimarySoft,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.size(NoorSpacing.xs))

                NoorText(
                    text = stringResource(R.string.quran_source_attribution),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                )
                NoorText(
                    text = stringResource(R.string.quran_audio_attribution),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                )
                NoorText(
                    text = stringResource(R.string.adhan_audio_attribution),
                    style = NoorDesign.type.caption,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
