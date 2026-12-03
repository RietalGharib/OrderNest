package com.rietalgharib.ordernest.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingPage(
    @StringRes val title: Int,
    @StringRes val body: Int,
    val demo: IntroDemo,
)

private enum class IntroDemo { Dashboard, Customer, Order }

@Composable
fun OnboardingScreen(
    language: String,
    onLanguageChange: (String) -> Unit,
    onComplete: () -> Unit,
) {
    val pages = listOf(
        OnboardingPage(R.string.onboarding_title_one, R.string.onboarding_body_one, IntroDemo.Dashboard),
        OnboardingPage(R.string.onboarding_title_two, R.string.onboarding_body_two, IntroDemo.Customer),
        OnboardingPage(R.string.onboarding_title_three, R.string.onboarding_body_three, IntroDemo.Order),
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OrderNestBrandIcon(
                darkVariant = MaterialTheme.colorScheme.background.luminance() < .5f,
                modifier = Modifier.size(54.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LanguageChip("EN", language == "en") { onLanguageChange("en") }
                LanguageChip("ع", language == "ar") { onLanguageChange("ar") }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) { index ->
            val page = pages[index]
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 1.dp,
                ) {
                    IntroDemoCard(page.demo, pagerState.currentPage == index)
                }
                Spacer(Modifier.height(44.dp))
                Text(
                    stringResource(page.title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(page.body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            pages.indices.forEach { index ->
                val width by animateFloatAsState(if (pagerState.currentPage == index) 26f else 8f, label = "indicator")
                Box(
                    Modifier.padding(horizontal = 4.dp).height(8.dp).width(width.dp).clip(CircleShape)
                        .background(if (pagerState.currentPage == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                if (pagerState.currentPage == pages.lastIndex) onComplete()
                else scope.launch {
                    pagerState.animateScrollToPage(
                        pagerState.currentPage + 1,
                        animationSpec = tween(560, easing = FastOutSlowInEasing),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(10.dp),
        ) {
            Text(stringResource(if (pagerState.currentPage == pages.lastIndex) R.string.get_started else R.string.next))
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(19.dp))
        }
        TextButton(onClick = onComplete, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(R.string.skip))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun IntroDemoCard(demo: IntroDemo, active: Boolean) {
    val progress = remember(demo) { Animatable(0f) }
    LaunchedEffect(active, demo) {
        progress.snapTo(0f)
        if (active && demo != IntroDemo.Dashboard) {
            while (true) {
                progress.animateTo(1f, tween(4200, easing = LinearEasing))
                delay(450)
                progress.snapTo(0f)
            }
        }
    }
    Box(Modifier.fillMaxSize().padding(18.dp)) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.width(92.dp).height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .16f)))
                Box(Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = .18f)))
            }
            when (demo) {
                IntroDemo.Dashboard -> DashboardDemo(active)
                IntroDemo.Customer -> CustomerDemo(progress.value)
                IntroDemo.Order -> OrderDemo(progress.value)
            }
        }
    }
}

@Composable
private fun DashboardDemo(active: Boolean) {
    var animationStarted by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (active) {
            animationStarted = false
            delay(180)
            animationStarted = true
        }
    }
    val growth by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 0f,
        animationSpec = tween(1050, easing = FastOutSlowInEasing),
        label = "dashboardGrowth",
    )
    val targetHeights = listOf(22f, 39f, 29f, 52f, 35f, 61f)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(2) { index ->
            Surface(
                Modifier.weight(1f).height(66.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(10.dp)) {
                    Box(Modifier.width(48.dp).height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .13f)))
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.width((34 + growth * 22 + index * 5).dp).height(15.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = .72f)))
                }
            }
        }
    }
    Surface(Modifier.fillMaxWidth().height(82.dp), RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = .08f)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            targetHeights.forEach { target ->
                Box(
                    Modifier.weight(1f).height((8f + (target - 8f) * growth).dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = .42f + growth * .38f)),
                )
            }
        }
    }
}

@Composable
private fun CustomerDemo(progress: Float) {
    val saved = progress > .58f
    Surface(Modifier.fillMaxWidth().height(44.dp), RoundedCornerShape(9.dp), color = MaterialTheme.colorScheme.background) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Person, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Box(Modifier.width((42 + progress.coerceAtMost(.5f) * 130).dp).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .20f)))
        }
    }
    Surface(
        Modifier.fillMaxWidth().height(72.dp).graphicsLayer { alpha = if (saved) 1f else .25f; scaleX = if (saved) 1f else .96f; scaleY = scaleX },
        RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = .09f),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Icon(if (saved) Icons.Default.Check else Icons.Default.Add, null, Modifier.padding(8.dp).size(18.dp), tint = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.width(92.dp).height(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .27f)))
                Box(Modifier.width(126.dp).height(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .12f)))
            }
        }
    }
}

@Composable
private fun OrderDemo(progress: Float) {
    val stage = (progress * 3).toInt().coerceAtMost(2)
    Surface(Modifier.fillMaxWidth().height(78.dp), RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.width(96.dp).height(9.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = .25f)))
                Text("#1042", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { index ->
                    val segmentProgress = (progress * 3f - index).coerceIn(0f, 1f)
                    Box(
                        Modifier.weight(1f).height(7.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            Modifier.fillMaxHeight().fillMaxWidth(segmentProgress)
                                .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(listOf(R.string.status_pending, R.string.status_in_progress, R.string.status_completed)[stage]), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.padding(9.dp).size(18.dp), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
        ),
    )
}
