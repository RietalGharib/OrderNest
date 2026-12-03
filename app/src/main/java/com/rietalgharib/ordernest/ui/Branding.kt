package com.rietalgharib.ordernest.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rietalgharib.ordernest.R
import kotlinx.coroutines.delay

private val BrandNight = Color(0xFF1C1028)
private val BrandPlum = Color(0xFF4B285F)
private val BrandViolet = Color(0xFF9B72D2)
private val BrandIvory = Color(0xFFF7F6F2)

@Composable
fun OrderNestBrandIcon(
    darkVariant: Boolean,
    modifier: Modifier = Modifier,
) {
    OrderNestMark(darkVariant = darkVariant, modifier = modifier)
}

@Composable
private fun OrderNestMark(darkVariant: Boolean, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ordernest_mark),
        contentDescription = stringResource(R.string.brand_name),
        colorFilter = if (darkVariant) null else ColorFilter.tint(BrandPlum),
        modifier = modifier,
    )
}

@Composable
fun OrderNestSplash(moveLogoToHeader: Boolean, onFinished: () -> Unit) {
    val tagline = stringResource(R.string.brand_tagline)
    val destinationBackground = MaterialTheme.colorScheme.background
    val destinationIsDark = destinationBackground.luminance() < .5f
    var charactersShown by remember { mutableIntStateOf(0) }
    var typedWidth by remember { mutableFloatStateOf(0f) }
    var fullTaglineWidth by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val cursorPosition = remember { Animatable(0f) }
    val logoTravel = remember { Animatable(0f) }
    LaunchedEffect(tagline, fullTaglineWidth) {
        if (fullTaglineWidth == 0f) return@LaunchedEffect
        charactersShown = 0
        typedWidth = 0f
        cursorPosition.snapTo(0f)
        delay(350)
        cursorPosition.animateTo(-fullTaglineWidth / 2f, tween(550, easing = FastOutSlowInEasing))
        delay(100)
        tagline.indices.forEach {
            charactersShown = it + 1
            delay(43)
        }
        delay(420)
        if (moveLogoToHeader) {
            logoTravel.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
            delay(80)
        }
        onFinished()
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(lerp(BrandNight, destinationBackground, logoTravel.value)),
        contentAlignment = Alignment.Center,
    ) {
        val travelX = -maxWidth / 2 + 51.dp
        val safeTop = with(density) { WindowInsets.safeDrawing.getTop(this).toDp() }
        val travelY = -maxHeight / 2 + safeTop + 12.dp + 27.dp
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(x = travelX * logoTravel.value, y = travelY * logoTravel.value)
                .size(112.dp - 58.dp * logoTravel.value),
        ) {
            OrderNestMark(
                darkVariant = true,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    alpha = if (destinationIsDark) 1f else 1f - logoTravel.value
                },
            )
            if (!destinationIsDark) {
                OrderNestMark(
                    darkVariant = false,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = logoTravel.value },
                )
            }
        }
        Column(
            modifier = Modifier.offset(y = 84.dp).graphicsLayer { alpha = 1f - logoTravel.value },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Order", color = BrandIvory, fontSize = 38.sp, fontWeight = FontWeight.SemiBold)
                Text("Nest", color = BrandViolet, fontSize = 38.sp, fontWeight = FontWeight.Normal)
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.height(28.dp).width(300.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = tagline,
                    color = Color.Transparent,
                    style = MaterialTheme.typography.bodyMedium,
                    letterSpacing = .25.sp,
                    onTextLayout = { fullTaglineWidth = it.size.width.toFloat() },
                )
                Text(
                    text = tagline.take(charactersShown),
                    color = BrandIvory.copy(alpha = .84f),
                    style = MaterialTheme.typography.bodyMedium,
                    letterSpacing = .25.sp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 150.dp - with(density) { (fullTaglineWidth / 2f).toDp() }),
                    onTextLayout = { typedWidth = it.size.width.toFloat() },
                )
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .offset(x = with(density) { (cursorPosition.value + typedWidth).toDp() })
                        .width(1.5.dp)
                        .height(21.dp)
                        .background(BrandViolet),
                )
            }
        }
    }
}
