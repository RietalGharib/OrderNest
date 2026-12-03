package com.rietalgharib.ordernest.ui.customers

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.paymentSummary
import com.rietalgharib.ordernest.ui.SpotlightTourOverlay
import com.rietalgharib.ordernest.ui.TourStep
import com.rietalgharib.ordernest.ui.TourTargetRegistry
import com.rietalgharib.ordernest.ui.TourTargets
import com.rietalgharib.ordernest.ui.components.DialogField
import com.rietalgharib.ordernest.ui.components.CompactCustomerContactActions
import com.rietalgharib.ordernest.ui.components.EmptyState
import com.rietalgharib.ordernest.ui.components.SearchField
import com.rietalgharib.ordernest.ui.components.avatarColor
import com.rietalgharib.ordernest.ui.components.dateLabel
import com.rietalgharib.ordernest.ui.components.initials
import com.rietalgharib.ordernest.ui.components.money
import com.rietalgharib.ordernest.ui.components.statusColors
import com.rietalgharib.ordernest.ui.components.statusLabel
import com.rietalgharib.ordernest.ui.theme.Purple700
import com.rietalgharib.ordernest.ui.tourTarget

@Composable
fun CustomersScreen(customers: List<Customer>, registry: TourTargetRegistry, onCustomer: (Customer) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = customers.filter { it.name.contains(query, true) || it.email.contains(query, true) || it.phone.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).tourTarget(registry, TourTargets.CustomerList)) {
        SearchField(query, { query = it }, R.string.search_customers)
        Spacer(Modifier.height(16.dp))
        if (filtered.isEmpty()) EmptyState(Icons.Default.Person, R.string.no_customers, R.string.no_customers_body)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 104.dp)) {
            item { Text(stringResource(R.string.customer_count, filtered.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(filtered, key = { it.id }) { customer ->
                CustomerCard(customer, Modifier.animateItem(fadeInSpec = tween(420), placementSpec = spring(stiffness = Spring.StiffnessMediumLow), fadeOutSpec = tween(180))) { onCustomer(customer) }
            }
        }
    }
}

@Composable private fun CustomerCard(customer: Customer, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }; val pressed by interaction.collectIsPressedAsState()
    Surface(modifier.fillMaxWidth().scale(if (pressed) .985f else 1f).clickable(interaction, LocalIndication.current, onClick = onClick), RoundedCornerShape(14.dp), MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(avatarColor()), contentAlignment = Alignment.Center) { Text(initials(customer.name), style = MaterialTheme.typography.titleMedium, color = Purple700) }
            Spacer(Modifier.width(13.dp)); Column(Modifier.weight(1f)) {
                Text(customer.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (customer.email.isNotBlank()) Text(customer.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (customer.phone.isNotBlank()) Text(customer.phone, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(7.dp)); ActiveChip()
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .55f))
        }
    }
}

@Composable private fun ActiveChip() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) { Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary)); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.active), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary) } }
}

@Composable
fun CustomerDialog(initialCustomer: Customer?, tourRegistry: TourTargetRegistry, tourStep: Int, tourSteps: List<TourStep>, onTourNext: () -> Unit, onTourBack: () -> Unit, onTourSkip: () -> Unit, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember(initialCustomer) { mutableStateOf(initialCustomer?.name.orEmpty()) }; var email by remember(initialCustomer) { mutableStateOf(initialCustomer?.email.orEmpty()) }; var phone by remember(initialCustomer) { mutableStateOf(initialCustomer?.phone.orEmpty()) }
    Dialog(onDismissRequest = { if (tourStep !in 3..6) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().imePadding()) {
            Surface(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp).widthIn(max = 420.dp), RoundedCornerShape(18.dp), MaterialTheme.colorScheme.surface, tonalElevation = 6.dp, shadowElevation = 12.dp) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(if (initialCustomer == null) R.string.new_customer else R.string.edit_customer), style = MaterialTheme.typography.headlineMedium)
                    DialogField(name, { name = it }, R.string.name, modifier = Modifier.tourTarget(tourRegistry, TourTargets.CustomerName))
                    DialogField(email, { email = it }, R.string.email, KeyboardType.Email, Modifier.tourTarget(tourRegistry, TourTargets.CustomerEmail))
                    DialogField(phone, { phone = it }, R.string.phone, KeyboardType.Phone, Modifier.tourTarget(tourRegistry, TourTargets.CustomerPhone))
                    Row(Modifier.fillMaxWidth(), Arrangement.End) { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) }; Button({ onSave(name, email, phone) }, enabled = name.isNotBlank(), modifier = Modifier.tourTarget(tourRegistry, TourTargets.SaveCustomer)) { Text(stringResource(R.string.save_customer)) } }
                }
            }
            if (tourStep in 3..6) SpotlightTourOverlay(tourRegistry, tourSteps[tourStep], tourStep, tourSteps.size, onTourNext, onTourBack, onTourSkip)
        }
    }
}

@Composable
fun CustomerDetailDialog(customer: Customer, orders: List<Order>, currencyCode: String, onOrder: (Order) -> Unit, onCreateOrder: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit, onActionUnavailable: () -> Unit) {
    val summary = customerOrderSummary(orders)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(avatarColor()), contentAlignment = Alignment.Center) { Text(initials(customer.name), style = MaterialTheme.typography.titleLarge, color = Purple700) } },
        title = { Text(customer.name) },
        text = { Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.contact_details), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (customer.email.isNotBlank()) ContactRow(Icons.Default.Email, customer.email)
            if (customer.phone.isNotBlank()) ContactRow(Icons.Default.Phone, customer.phone)
            if (customer.email.isBlank() && customer.phone.isBlank()) Text(stringResource(R.string.no_contact_details))
            CompactCustomerContactActions(customer, onActionUnavailable)
            HorizontalDivider(); Text(stringResource(R.string.customer_orders), style = MaterialTheme.typography.titleMedium)
            CustomerHistorySummary(summary, currencyCode)
            if (orders.isEmpty()) Text(stringResource(R.string.no_customer_orders), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            orders.sortedByDescending { it.createdAt }.forEach { order -> CustomerOrderHistoryRow(order, currencyCode) { onOrder(order) } }
            Button(onCreateOrder, Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.new_order)) }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TextButton(onDelete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }; TextButton(onEdit) { Text(stringResource(R.string.edit_customer)) } }
        } },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } }, shape = RoundedCornerShape(18.dp),
    )
}

@Composable
private fun CustomerHistorySummary(summary: CustomerOrderSummary, currencyCode: String) {
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(12.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            HistoryMetric(R.string.total_orders, summary.totalOrders.toString())
            HorizontalDivider(); HistoryMetric(R.string.active_orders, summary.activeOrders.toString())
            HorizontalDivider(); HistoryMetric(R.string.completed_orders, summary.completedOrders.toString())
            HorizontalDivider(); HistoryMetric(R.string.total_order_value, money(summary.totalValueCents, currencyCode))
            HorizontalDivider(); HistoryMetric(R.string.outstanding_balance, summary.outstandingBalanceCents?.let { money(it, currencyCode) } ?: stringResource(R.string.balance_unavailable))
        }
    }
}

@Composable
private fun HistoryMetric(@androidx.annotation.StringRes label: Int, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CustomerOrderHistoryRow(order: Order, currencyCode: String, onClick: () -> Unit) {
    val remaining = order.takeIf { it.paymentLedgerInitialized && it.status != OrderStatus.Cancelled.name }
        ?.let { paymentSummary(it.amountCents, it.paidCents).remainingCents }
    Surface(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        RoundedCornerShape(10.dp),
        MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(order.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(statusLabel(order.status), style = MaterialTheme.typography.labelMedium, color = statusColors(order.status).first)
                    Spacer(Modifier.width(8.dp)); Icon(Icons.Default.DateRange, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp)); Text(if (order.dueAt > 0) dateLabel(order.dueAt) else stringResource(R.string.no_due_date), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(money(order.amountCents, currencyCode), style = MaterialTheme.typography.labelLarge)
                Text(remaining?.let { stringResource(R.string.remaining_amount, money(it, currencyCode)) } ?: stringResource(R.string.not_available_short), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable private fun ContactRow(icon: ImageVector, value: String) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp)); Text(value, style = MaterialTheme.typography.bodyMedium) } }
