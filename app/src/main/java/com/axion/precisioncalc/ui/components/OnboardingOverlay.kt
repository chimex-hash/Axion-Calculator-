package com.axion.precisioncalc.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axion.precisioncalc.R
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class OnboardingSlide(
    val titleRes: Int,
    val descRes: Int
)

private val MatteBlack = Color(0xFF0A0D12)
private val PanelSurface = Color(0xFF10151E)
private val CardSurface = Color(0xFF141923)
private val TealSurface = Color(0xFF16222E)
private val SlateBorder = Color(0xFF232D3F)
private val ElectricTeal = Color(0xFF00E5FF)
private val CrispWhite = Color(0xFFF1F5F9)
private val SlateMuted = Color(0xFF94A3B8)

@Composable
fun AnimatedOnboardingOverlay(
    visible: Boolean,
    hapticsEnabled: Boolean,
    onComplete: () -> Unit
) {
    val triggerHaptic = rememberAxionHapticTrigger(hapticsEnabled)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val slides = remember {
        listOf(
            OnboardingSlide(R.string.onboarding_title_1, R.string.onboarding_desc_1),
            OnboardingSlide(R.string.onboarding_title_2, R.string.onboarding_desc_2),
            OnboardingSlide(R.string.onboarding_title_3, R.string.onboarding_desc_3)
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(220))
    ) {
        val pagerState = rememberPagerState(pageCount = { slides.size })
        val slideSpring = remember { spring<Float>(dampingRatio = 0.8f, stiffness = 450f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MatteBlack)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar: Brand Tag + Skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_brand_tag),
                        color = ElectricTeal,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    TextButton(
                        onClick = {
                            triggerHaptic()
                            onComplete()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            color = SlateMuted,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Swipeable HorizontalPager with hero illustration parallax
                HorizontalPager(
                    state = pagerState,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapAnimationSpec = slideSpring
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val slide = slides[page]
                    val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = abs(pageOffset).coerceIn(0f, 1f)
                    val heroParallaxPx = with(density) { (pageOffset * -34f).dp.toPx() }
                    val textParallaxPx = with(density) { (pageOffset * 14f).dp.toPx() }
                    val heroScale = 1f - (absOffset * 0.08f)
                    val heroAlpha = (1f - absOffset * 0.45f).coerceIn(0f, 1f)
                    val textAlpha = (1f - absOffset * 0.72f).coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(204.dp)
                                .graphicsLayer {
                                    translationX = heroParallaxPx
                                    scaleX = heroScale
                                    scaleY = heroScale
                                    alpha = heroAlpha
                                }
                        ) {
                            when (page) {
                                0 -> CurrencyAndUnitsHeroCard()
                                1 -> StudentHubHeroCard()
                                else -> EverydayMoneyHeroCard()
                            }
                        }

                        Spacer(modifier = Modifier.height(30.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    translationX = textParallaxPx
                                    alpha = textAlpha
                                },
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = stringResource(slide.titleRes),
                                color = CrispWhite,
                                fontSize = 24.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(slide.descRes),
                                color = SlateMuted,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }

                // Bottom Navigation: Indicator Pills + Next / Get Started CTA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(slides.size) { index ->
                            val selected = pagerState.currentPage == index
                            val dotWidth by animateDpAsState(
                                targetValue = if (selected) 28.dp else 8.dp,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
                                label = "onboardingPillWidth"
                            )
                            val dotColor by animateColorAsState(
                                targetValue = if (selected) ElectricTeal else SlateBorder,
                                animationSpec = tween(180),
                                label = "onboardingPillColor"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .clickable {
                                        triggerHaptic()
                                        scope.launch {
                                            pagerState.animateScrollToPage(
                                                page = index,
                                                animationSpec = slideSpring
                                            )
                                        }
                                    }
                            )
                        }
                    }

                    val isLastPage = pagerState.currentPage >= slides.lastIndex
                    val ctaInteraction = remember { MutableInteractionSource() }
                    val ctaPressed by ctaInteraction.collectIsPressedAsState()
                    val ctaScale by animateFloatAsState(
                        targetValue = if (ctaPressed) 0.96f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 700f),
                        label = "onboardingCtaScale"
                    )

                    Surface(
                        onClick = {
                            triggerHaptic()
                            if (isLastPage) {
                                onComplete()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = pagerState.currentPage + 1,
                                        animationSpec = slideSpring
                                    )
                                }
                            }
                        },
                        interactionSource = ctaInteraction,
                        shape = RoundedCornerShape(14.dp),
                        color = ElectricTeal,
                        modifier = Modifier.graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                    ) {
                        Text(
                            text = stringResource(
                                if (isLastPage) R.string.onboarding_get_started else R.string.onboarding_next
                            ),
                            color = Color(0xFF04131A),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroIllustrationFrame(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = PanelSurface,
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricTeal.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.78f, size.height * 0.25f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.78f, size.height * 0.25f),
                    radius = size.maxDimension * 0.65f
                )

                val gridColor = Color(0xFF1E293B).copy(alpha = 0.32f)
                val step = 28.dp.toPx()
                var x = step
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            }
            content()
        }
    }
}

@Composable
private fun CurrencyAndUnitsHeroCard() {
    HeroIllustrationFrame {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE & OFFLINE SYNC",
                    color = SlateMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = TealSurface,
                    border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.48f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ElectricTeal)
                        )
                        Text(
                            text = "OFFLINE CACHED",
                            color = ElectricTeal,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp
                        )
                    }
                }
            }

            // Layered conversion cards + curved Canvas connector arrow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("USD", color = SlateMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "$ 100",
                                color = CrispWhite,
                                fontSize = 17.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = TealSurface,
                        border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1.25f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text("NGN", color = ElectricTeal, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "₦ 136,310",
                                color = ElectricTeal,
                                fontSize = 17.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Native Canvas arrow bridging the two currency cards
                Canvas(modifier = Modifier.size(width = 36.dp, height = 22.dp)) {
                    val startX = 2.dp.toPx()
                    val endX = size.width - 4.dp.toPx()
                    val midY = size.height / 2f
                    val path = Path().apply {
                        moveTo(startX, midY)
                        cubicTo(
                            size.width * 0.35f, midY - 7.dp.toPx(),
                            size.width * 0.65f, midY - 7.dp.toPx(),
                            endX, midY
                        )
                    }
                    drawPath(
                        path = path,
                        color = ElectricTeal,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawLine(
                        color = ElectricTeal,
                        start = Offset(endX - 5.dp.toPx(), midY - 4.dp.toPx()),
                        end = Offset(endX, midY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = ElectricTeal,
                        start = Offset(endX - 5.dp.toPx(), midY + 4.dp.toPx()),
                        end = Offset(endX, midY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Stacked Unit Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroUnitPill(text = "1 km", highlight = true, modifier = Modifier.weight(0.85f))
                Text("=", color = SlateMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                HeroUnitPill(text = "1,000 m", highlight = false, modifier = Modifier.weight(1.1f))
                HeroUnitPill(text = "3,280 ft", highlight = false, modifier = Modifier.weight(1.1f))
            }
        }
    }
}

@Composable
private fun HeroUnitPill(
    text: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) TealSurface else CardSurface,
        border = BorderStroke(
            1.dp,
            if (highlight) ElectricTeal.copy(alpha = 0.45f) else SlateBorder
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = if (highlight) ElectricTeal else CrispWhite,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun StudentHubHeroCard() {
    HeroIllustrationFrame {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circular GPA Progress Ring rendered natively via Compose Canvas
            Box(
                modifier = Modifier.size(124.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 10.dp.toPx()
                    val inset = strokePx / 2f + 4.dp.toPx()
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val sweep = (4.82f / 5.00f) * 360f

                    drawArc(
                        color = SlateBorder,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ElectricTeal.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ElectricTeal,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "GPA",
                        color = ElectricTeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "4.82",
                        color = CrispWhite,
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "/ 5.00",
                        color = SlateMuted,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Floating Step-by-Step Equation Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "STEP SOLVER",
                        color = ElectricTeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "ax² + bx + c = 0",
                        color = CrispWhite,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    HorizontalDivider(color = SlateBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TealSurface,
                            border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "Δ > 0",
                                color = ElectricTeal,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "2 real roots",
                            color = SlateMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EverydayMoneyHeroCard() {
    HeroIllustrationFrame {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Bill-Split & Discount/VAT tags card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.weight(0.95f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "BILL & TAX",
                        color = SlateMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TealSurface,
                            border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "-15%",
                                color = ElectricTeal,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TealSurface,
                            border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "+7.5%",
                                color = ElectricTeal,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = SlateBorder)
                    Text(
                        text = "Split & VAT ready",
                        color = CrispWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Right: Itemized Expense Scratchpad receipt totaling 6,000
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardSurface,
                border = BorderStroke(1.dp, ElectricTeal.copy(alpha = 0.42f)),
                modifier = Modifier.weight(1.1f)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SCRATCHPAD",
                        color = ElectricTeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Transport", color = SlateMuted, fontSize = 11.sp)
                        Text(
                            "1,500",
                            color = CrispWhite,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Books", color = SlateMuted, fontSize = 11.sp)
                        Text(
                            "4,500",
                            color = CrispWhite,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    HorizontalDivider(color = SlateBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total",
                            color = CrispWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "6,000",
                            color = ElectricTeal,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
