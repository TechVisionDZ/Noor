package dz.techvision.noor.presentation.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dz.techvision.noor.R
import dz.techvision.noor.domain.model.Language
import dz.techvision.noor.ui.design.GlassPane
import dz.techvision.noor.ui.design.NoorDesign
import dz.techvision.noor.ui.design.NoorFullLogo
import dz.techvision.noor.ui.design.NoorIcon
import dz.techvision.noor.ui.design.NoorIcons
import dz.techvision.noor.ui.design.NoorPrimaryButton
import dz.techvision.noor.ui.design.NoorSpacing
import dz.techvision.noor.ui.design.NoorText
import dz.techvision.noor.ui.design.noorPressable
import kotlinx.coroutines.launch

private const val ONBOARDING_PAGE_COUNT = 3

/**
 * First-run experience.
 *
 * Onboarding sits on the same deep emerald gradient as the hero panes, with
 * the official mark untouched at the centre. It is intentionally
 * theme-independent: the identity should be the first thing the reader sees.
 */
@Composable
fun OnboardingScreen(
    selectedLanguage: Language,
    onLanguageSelected: (Language) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { ONBOARDING_PAGE_COUNT })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage >= ONBOARDING_PAGE_COUNT - 1
    val colors = NoorDesign.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.heroTop, colors.heroMiddle, colors.heroBottom),
                ),
            ),
    ) {
        // Soft light fields, kept behind every page.
        Box(
            Modifier
                .size(360.dp)
                .padding(0.dp)
                .blur(90.dp)
                .background(
                    Brush.radialGradient(
                        listOf(colors.heroAccent.copy(alpha = 0.22f), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 260.dp)
                .blur(110.dp)
                .background(
                    Brush.radialGradient(
                        listOf(colors.primary.copy(alpha = 0.30f), Color.Transparent),
                    ),
                    CircleShape,
                ),
        )

        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { page ->
                when (page) {
                    0 -> BrandPage()
                    1 -> FeaturesPage()
                    else -> LanguagePage(
                        selectedLanguage = selectedLanguage,
                        onLanguageSelected = onLanguageSelected,
                    )
                }
            }

            PageDots(
                count = ONBOARDING_PAGE_COUNT,
                currentIndex = pagerState.currentPage,
            )

            NoorPrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = {
                    if (isLastPage) {
                        onContinue()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier
                    .padding(horizontal = NoorSpacing.lg)
                    .testTag("onboarding_continue"),
                containerColor = Color.White,
                contentColor = colors.heroBottom,
            )

            Spacer(Modifier.height(NoorSpacing.xl))
        }
    }
}

@Composable
private fun BrandPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NoorFullLogo(markSize = 112.dp, color = Color.White)
        Spacer(Modifier.height(NoorSpacing.lg))
        NoorText(
            text = stringResource(R.string.onboarding_tagline),
            style = NoorDesign.type.body,
            color = Color.White.copy(alpha = 0.82f),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
    }
}

@Composable
private fun FeaturesPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Spacer(Modifier.height(NoorSpacing.lg))
        NoorText(
            text = stringResource(R.string.onboarding_features_title),
            style = NoorDesign.type.title1,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
        )
        Spacer(Modifier.height(NoorSpacing.xs))

        FeatureRow(
            icon = NoorIcons.Book,
            title = stringResource(R.string.nav_quran),
            description = stringResource(R.string.feat_quran_desc),
        )
        FeatureRow(
            icon = NoorIcons.Clock,
            title = stringResource(R.string.prayer_title),
            description = stringResource(R.string.feat_prayer_desc),
        )
        FeatureRow(
            icon = NoorIcons.Compass,
            title = stringResource(R.string.nav_qibla),
            description = stringResource(R.string.feat_qibla_desc),
        )
        FeatureRow(
            icon = NoorIcons.Sparkle,
            title = stringResource(R.string.nav_athkar),
            description = stringResource(R.string.feat_athkar_desc),
        )
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, description: String) {
    GlassPane(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp),
        tint = Color.White.copy(alpha = 0.08f),
        borderColor = Color.White.copy(alpha = 0.16f),
        elevated = false,
    ) {
        Row(
            modifier = Modifier.padding(NoorSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                NoorIcon(icon, null, tint = NoorDesign.colors.heroAccent, size = 19.dp)
            }
            Column(Modifier.weight(1f)) {
                NoorText(
                    text = title,
                    style = NoorDesign.type.headline,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NoorText(
                    text = description,
                    style = NoorDesign.type.caption,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun LanguagePage(
    selectedLanguage: Language,
    onLanguageSelected: (Language) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        NoorText(
            text = stringResource(R.string.onboarding_language_title),
            style = NoorDesign.type.title1,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 340.dp),
        )
        Spacer(Modifier.height(NoorSpacing.xl))

        Row(
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Language.entries.forEach { language ->
                LanguageChip(
                    label = stringResource(language.displayNameRes),
                    selected = language == selectedLanguage,
                    onClick = { onLanguageSelected(language) },
                )
            }
        }
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = NoorDesign.colors
    val container by animateColorAsState(
        targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(200),
        label = "onboarding_language",
    )
    Box(
        modifier = Modifier
            .background(container, CircleShape)
            .noorPressable(role = androidx.compose.ui.semantics.Role.RadioButton, onClick = onClick)
            .padding(horizontal = NoorSpacing.md, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        NoorText(
            text = label,
            style = NoorDesign.type.footnote,
            color = if (selected) colors.heroBottom else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PageDots(count: Int, currentIndex: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NoorSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val active = index == currentIndex
            val width by animateDpAsState(
                targetValue = if (active) 22.dp else 7.dp,
                animationSpec = tween(220),
                label = "onboarding_dot",
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .width(width)
                    .height(7.dp)
                    .background(
                        if (active) Color.White else Color.White.copy(alpha = 0.35f),
                        CircleShape,
                    ),
            )
        }
    }
}
