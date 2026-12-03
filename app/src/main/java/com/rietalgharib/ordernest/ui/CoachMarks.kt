package com.rietalgharib.ordernest.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import kotlin.math.roundToInt

enum class TourAction { Informational }

data class TourStep(
    val target: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val action: TourAction,
)

class TourTargetRegistry {
    internal val targets = mutableStateMapOf<String, Rect>()
    fun bounds(id: String): Rect? = targets[id]
}

@Composable
fun rememberTourTargetRegistry() = remember { TourTargetRegistry() }

fun Modifier.tourTarget(registry: TourTargetRegistry, id: String): Modifier = this.then(
    Modifier.onGloballyPositioned { registry.targets[id] = it.boundsInWindow() },
)

object TourTargets {
    const val CustomersNav = "customers_nav"
    const val CustomerList = "customer_list"
    const val AddCustomer = "add_customer"
    const val CustomerName = "customer_name"
    const val CustomerEmail = "customer_email"
    const val CustomerPhone = "customer_phone"
    const val SaveCustomer = "save_customer"
}

fun customerTourSteps() = listOf(
    TourStep(TourTargets.CustomersNav, R.string.tour_customers_tab_title, R.string.tour_customers_tab_body, TourAction.Informational),
    TourStep(TourTargets.CustomerList, R.string.tour_customer_list_title, R.string.tour_customer_list_body, TourAction.Informational),
    TourStep(TourTargets.AddCustomer, R.string.tour_add_customer_title, R.string.tour_add_customer_body, TourAction.Informational),
    TourStep(TourTargets.CustomerName, R.string.tour_name_title, R.string.tour_name_body, TourAction.Informational),
    TourStep(TourTargets.CustomerEmail, R.string.tour_email_title, R.string.tour_email_body, TourAction.Informational),
    TourStep(TourTargets.CustomerPhone, R.string.tour_phone_title, R.string.tour_phone_body, TourAction.Informational),
    TourStep(TourTargets.SaveCustomer, R.string.tour_save_title, R.string.tour_save_body, TourAction.Informational),
)

@Composable
fun SpotlightTourOverlay(
    registry: TourTargetRegistry,
    step: TourStep,
    stepIndex: Int,
    stepCount: Int,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    val target = registry.bounds(step.target) ?: return
    val paddingPx = with(LocalDensity.current) { 7.dp.toPx() }
    val desired = Rect(target.left - paddingPx, target.top - paddingPx, target.right + paddingPx, target.bottom + paddingPx)
    val left by animateFloatAsState(desired.left, tween(360), label = "tourLeft")
    val top by animateFloatAsState(desired.top, tween(360), label = "tourTop")
    val right by animateFloatAsState(desired.right, tween(360), label = "tourRight")
    val bottom by animateFloatAsState(desired.bottom, tween(360), label = "tourBottom")
    val spotlight = Rect(left, top, right, bottom)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val tooltipWidthPx = with(density) { 304.dp.toPx() }
        val tooltipHeightPx = with(density) { 190.dp.toPx() }
        val gapPx = with(density) { 16.dp.toPx() }
        val edgePx = with(density) { 16.dp.toPx() }

        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(Color.Black.copy(alpha = .70f))
            drawRoundRect(Color.Transparent, spotlight.topLeft, spotlight.size, CornerRadius(18.dp.toPx()), blendMode = BlendMode.Clear)
            drawRoundRect(Color(0xFFC69BE4).copy(alpha = .72f), spotlight.topLeft, spotlight.size, CornerRadius(18.dp.toPx()), style = Stroke(2.dp.toPx()))
        }

        val tooltipX = (spotlight.center.x - tooltipWidthPx / 2f).coerceIn(edgePx, screenWidthPx - tooltipWidthPx - edgePx)
        val placeBelow = spotlight.bottom + gapPx + tooltipHeightPx < screenHeightPx - edgePx
        val tooltipY = if (placeBelow) spotlight.bottom + gapPx else (spotlight.top - gapPx - tooltipHeightPx).coerceAtLeast(edgePx)

        Surface(
            modifier = Modifier.width(304.dp).offset { IntOffset(tooltipX.roundToInt(), tooltipY.roundToInt()) },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 14.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("${stepIndex + 1} ${stringResource(R.string.tour_of)} $stepCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(stepCount) { index ->
                            Box(Modifier.width(if (index == stepIndex) 18.dp else 5.dp).height(5.dp).background(if (index <= stepIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, CircleShape))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(stringResource(step.title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(step.description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    TextButton(onClick = onSkip) { Text(stringResource(R.string.skip)) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (stepIndex > 0) TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                        TextButton(onClick = onNext) { Text(stringResource(if (stepIndex == stepCount - 1) R.string.tour_finish else R.string.next)) }
                    }
                }
            }
        }
    }
}
