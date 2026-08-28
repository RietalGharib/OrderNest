package com.rietalgharib.ordernest.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.ui.theme.Lavender100
import com.rietalgharib.ordernest.ui.theme.Lavender300
import com.rietalgharib.ordernest.ui.theme.Purple600
import kotlinx.coroutines.launch

private data class OnboardingPage(
    @StringRes val title: Int,
    @StringRes val body: Int,
    val icon: ImageVector,
)

@Composable
fun OnboardingScreen(
    language: String,
    onLanguageChange: (String) -> Unit,
    onComplete: () -> Unit,
) {
    val pages = listOf(
        OnboardingPage(R.string.onboarding_title_one, R.string.onboarding_body_one, Icons.Default.Home),
        OnboardingPage(R.string.onboarding_title_two, R.string.onboarding_body_two, Icons.Default.Person),
        OnboardingPage(R.string.onboarding_title_three, R.string.onboarding_body_three, Icons.AutoMirrored.Filled.List),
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
            Text(stringResource(R.string.brand_name), style = MaterialTheme.typography.titleMedium, color = Purple600)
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
            val selected = pagerState.currentPage == index
            val scale by animateFloatAsState(if (selected) 1f else 0.88f, label = "pageScale")
            val alpha by animateFloatAsState(if (selected) 1f else 0.55f, label = "pageAlpha")
            val page = pages[index]
            Column(
                Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(54.dp))
                        .background(Brush.linearGradient(listOf(Lavender100, Lavender300))),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
                        Icon(page.icon, null, Modifier.padding(30.dp).size(58.dp), tint = Purple600)
                    }
                }
                Spacer(Modifier.height(44.dp))
                Text(
                    stringResource(page.title),
                    style = MaterialTheme.typography.headlineLarge,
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
                        .background(if (pagerState.currentPage == index) Purple600 else Lavender300),
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = {
                if (pagerState.currentPage == pages.lastIndex) onComplete()
                else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(18.dp),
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
private fun LanguageChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.primary,
        ),
    )
}
