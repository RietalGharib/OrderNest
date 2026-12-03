package com.rietalgharib.ordernest.ui.dashboard

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.ui.TestTags
import com.rietalgharib.ordernest.ui.components.EmptyState
import com.rietalgharib.ordernest.ui.components.IconContainer
import com.rietalgharib.ordernest.ui.components.dateLabel
import com.rietalgharib.ordernest.ui.components.money
import com.rietalgharib.ordernest.ui.components.statusColors
import com.rietalgharib.ordernest.ui.orders.DueState
import com.rietalgharib.ordernest.ui.orders.classifyDueState

@Composable
fun DashboardScreen(
    merchantName: String, orders: List<Order>, customers: List<Customer>, currencyCode: String,
    navigate: (Int) -> Unit, openOverdueOrders: () -> Unit, onCreateFirstOrder: () -> Unit,
    onAddCustomer: () -> Unit, onShowTour: () -> Unit,
) {
    val mode = dashboardMode(customers.size, orders.size)
    if (mode != DashboardMode.BusinessDashboard) {
        ActivationDashboard(merchantName, mode, onCreateFirstOrder, onAddCustomer, onShowTour)
        return
    }
    val openOrders = orders.count { it.status != OrderStatus.Completed.name }
    val pendingOrders = orders.count { it.status == OrderStatus.Pending.name }
    val inProgressOrders = orders.count { it.status == OrderStatus.InProgress.name }
    val completedOrders = orders.count { it.status == OrderStatus.Completed.name }
    val overdueOrders = orders.count { classifyDueState(it) == DueState.Overdue }
    val revenue = orders.filter { it.status == OrderStatus.Completed.name }.sumOf { it.amountCents }
    val collected = orders.filter { it.paymentLedgerInitialized }.sumOf { it.paidCents }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            WelcomeCard(merchantName)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(R.string.open_orders, openOrders.toString(), stringResource(R.string.order_breakdown, pendingOrders, inProgressOrders), Icons.AutoMirrored.Filled.List, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f)) { navigate(1) }
                MetricCard(R.string.customers, customers.size.toString(), null, Icons.Default.Person, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f)) { navigate(2) }
            }
        }
        item {
            OverdueMetric(overdueOrders, openOverdueOrders)
        }
        item { RevenueCard(revenue, completedOrders, currencyCode) }
        item { CollectedCard(collected, currencyCode) }
        item { SectionHeader(R.string.recent_activity, orders.isNotEmpty()) { navigate(1) } }
        if (orders.isEmpty()) item { EmptyState(Icons.AutoMirrored.Filled.List, R.string.recent_activity, R.string.add_first_activity) }
        else items(orders.take(4), key = { it.id }) {
            ActivityRow(it, currencyCode, Modifier.animateItem(fadeInSpec = tween(420), placementSpec = spring(stiffness = Spring.StiffnessMediumLow), fadeOutSpec = tween(180)))
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun ActivationDashboard(
    merchantName: String,
    mode: DashboardMode,
    onCreateFirstOrder: () -> Unit,
    onAddCustomer: () -> Unit,
    onShowTour: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        WelcomeCard(merchantName)
        Surface(
            Modifier.fillMaxWidth(), RoundedCornerShape(18.dp), MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 2.dp,
        ) {
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                IconContainer(Icons.AutoMirrored.Filled.List, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, 52.dp)
                Text(
                    stringResource(if (mode == DashboardMode.EmptyAccount) R.string.empty_dashboard_title else R.string.customers_ready_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    stringResource(if (mode == DashboardMode.EmptyAccount) R.string.empty_dashboard_body else R.string.customers_ready_body),
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onCreateFirstOrder, Modifier.fillMaxWidth().height(54.dp).semantics { testTag = TestTags.CreateFirstOrder }) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.create_first_order))
                }
                if (mode == DashboardMode.EmptyAccount) OutlinedButton(onAddCustomer, Modifier.fillMaxWidth().height(50.dp)) {
                    Text(stringResource(R.string.new_customer))
                }
                TextButton(onShowTour, Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.show_me_around)) }
            }
        }
    }
}

@Composable private fun CollectedCard(collected: Long, currencyCode: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { testTag = TestTags.CollectedMetric },
        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { Text(stringResource(R.string.collected), style = MaterialTheme.typography.titleMedium); Text(stringResource(R.string.collected_caption), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(money(collected, currencyCode), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable private fun WelcomeCard(userName: String) {
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 1.dp) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.good_to_see_you), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(userName, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconContainer(Icons.Default.Home, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, 48.dp)
        }
    }
}

@Composable private fun MetricCard(@StringRes label: Int, value: String, supporting: String?, icon: ImageVector, accent: Color, softColor: Color, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Surface(modifier.height(164.dp).scale(if (pressed) .975f else 1f).clickable(interaction, LocalIndication.current, onClick = onClick), RoundedCornerShape(10.dp), MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 2.dp) {
        Column(Modifier.padding(16.dp), Arrangement.SpaceBetween) {
            IconContainer(icon, accent, softColor, 36.dp)
            Column {
                Text(value, style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!supporting.isNullOrBlank()) Text(supporting, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp)); ViewAllAction(onClick)
            }
        }
    }
}

@Composable private fun OverdueMetric(count: Int, onClick: () -> Unit) {
    val accent = if (count > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        modifier = Modifier.fillMaxWidth().semantics { testTag = TestTags.OverdueMetric }.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (count > 0) MaterialTheme.colorScheme.error.copy(alpha = .22f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconContainer(Icons.Default.DateRange, accent, if (count > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.overdue_orders), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.overdue_orders_caption), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(count.toString(), style = MaterialTheme.typography.headlineMedium, color = accent)
        }
    }
}

@Composable private fun RevenueCard(revenue: Long, completedOrders: Int, currencyCode: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(22.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column {
                Text(stringResource(R.string.completed_revenue), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp)); Text(money(revenue, currencyCode), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(5.dp)); Text(stringResource(R.string.order_count, completedOrders), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.revenue_caption), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
            IconContainer(Icons.Default.Star, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, 54.dp)
        }
    }
}

@Composable private fun ActivityRow(order: Order, currencyCode: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            IconContainer(Icons.AutoMirrored.Filled.List, statusColors(order.status).first, statusColors(order.status).second, 40.dp)
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) {
                Text(order.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(order.customerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(dateLabel(order.createdAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(money(order.amountCents, currencyCode), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable private fun SectionHeader(@StringRes title: Int, showAction: Boolean, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text(stringResource(title), style = MaterialTheme.typography.titleLarge); if (showAction) ViewAllAction(onAction) }
}

@Composable private fun ViewAllAction(onClick: () -> Unit) {
    TextButton(onClick, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp), colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)) {
        Text(stringResource(R.string.view_all), style = MaterialTheme.typography.labelMedium); Spacer(Modifier.width(4.dp)); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(15.dp))
    }
}
