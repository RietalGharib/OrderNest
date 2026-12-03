package com.rietalgharib.ordernest.ui.orders

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.Conversation
import com.rietalgharib.ordernest.data.OrderCreationSource
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.OrderTemplate
import com.rietalgharib.ordernest.data.PaymentStatus
import com.rietalgharib.ordernest.data.trackingLink
import com.rietalgharib.ordernest.data.Payment
import com.rietalgharib.ordernest.data.PaymentMethod
import com.rietalgharib.ordernest.data.paymentSummary
import com.rietalgharib.ordernest.data.ledgerSummary
import com.rietalgharib.ordernest.data.effectivePaymentStatus
import com.rietalgharib.ordernest.ui.TestTags
import com.rietalgharib.ordernest.ui.InlineCustomerState
import com.rietalgharib.ordernest.ui.components.DetailRow
import com.rietalgharib.ordernest.ui.components.DialogField
import com.rietalgharib.ordernest.ui.components.CompactCustomerContactActions
import com.rietalgharib.ordernest.ui.components.DueStateChip
import com.rietalgharib.ordernest.ui.components.EmptyState
import com.rietalgharib.ordernest.ui.components.SearchField
import com.rietalgharib.ordernest.ui.components.dateLabel
import com.rietalgharib.ordernest.ui.components.money
import com.rietalgharib.ordernest.ui.components.normalizedContactPhone
import com.rietalgharib.ordernest.ui.components.minorUnitsInput
import com.rietalgharib.ordernest.ui.components.paymentStatusLabel
import com.rietalgharib.ordernest.ui.components.statusColors
import com.rietalgharib.ordernest.ui.components.statusLabel
import com.rietalgharib.ordernest.ui.communication.CustomerUpdateContent
import com.rietalgharib.ordernest.ui.communication.CustomerUpdateType
import com.rietalgharib.ordernest.ui.communication.generateCustomerUpdateMessage
import java.util.Locale

@Composable
fun OrdersScreen(orders: List<Order>, currencyCode: String, initialDueFilter: DueStateFilter = DueStateFilter.All, onImport: () -> Unit, onTemplate: () -> Unit, onOrder: (Order) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filters by remember(initialDueFilter) { mutableStateOf(OrderFilters(dueState = initialDueFilter)) }
    var sort by remember { mutableStateOf(OrderSort.Newest) }
    var showFilters by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val displayed = presentOrders(orders, query, filters, sort)
    val sections = OrderStatus.entries.map { status -> status to displayed.filter { it.status == status.name } }.filter { it.second.isNotEmpty() }
    val activeFilterCount = listOf(filters.status != null, filters.payment != PaymentFilter.All, filters.dueState != DueStateFilter.All).count { it }
    val activeStatusLabel = filters.status?.let { statusLabel(it.name) }
    val activePaymentLabel = if (filters.payment == PaymentFilter.All) null else paymentFilterLabel(filters.payment)
    val activeDueLabel = if (filters.dueState == DueStateFilter.All) null else dueFilterLabel(filters.dueState)

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SearchField(query, { query = it }, R.string.search_orders, Modifier.testTag(TestTags.OrderSearch))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag(TestTags.ImportFromMessage)) { Text(stringResource(R.string.import_from_message)) }
            TextButton(onClick = onTemplate, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text(stringResource(R.string.order_request_template)) }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = activeFilterCount > 0,
                onClick = { showFilters = true },
                label = { Text(if (activeFilterCount == 0) stringResource(R.string.filters_and_sort) else "${stringResource(R.string.filters_and_sort)} · $activeFilterCount") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null, Modifier.size(18.dp)) },
                modifier = Modifier.testTag(TestTags.OrderFilters),
            )
            FilterChip(selected = sort != OrderSort.Newest, onClick = { showFilters = true }, label = { Text(sortLabel(sort)) }, modifier = Modifier.testTag(TestTags.SortOrders))
        }
        if (activeFilterCount > 0) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                listOfNotNull(activeStatusLabel, activePaymentLabel, activeDueLabel).forEach { label -> Surface(shape = RoundedCornerShape(7.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .55f)) { Text(label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary) } }
                TextButton(onClick = { filters = OrderFilters() }, modifier = Modifier.testTag(TestTags.ClearOrderFilters)) { Text(stringResource(R.string.clear_filters)) }
            }
        }
        if (displayed.isEmpty()) EmptyState(Icons.AutoMirrored.Filled.List, R.string.no_orders, R.string.no_orders_body)
        else LazyColumn(contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp)) {
            item {
                Text(
                    stringResource(if (activeFilterCount > 0 || query.isNotBlank()) R.string.filtered_order_count else R.string.order_count, displayed.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 18.dp),
                )
            }
            sections.forEach { (status, sectionOrders) ->
                item(key = "section_${status.name}") { OrderSectionHeader(status, sectionOrders.size) }
                items(sectionOrders, key = { it.id }) { order ->
                    OrderCard(
                        order = order,
                        onOpen = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onOrder(it) },
                        currencyCode = currencyCode,
                        modifier = Modifier.padding(bottom = 12.dp).animateItem(fadeInSpec = tween(420), placementSpec = spring(stiffness = Spring.StiffnessMediumLow), fadeOutSpec = tween(180)),
                    )
                }
                item(key = "space_${status.name}") { androidx.compose.foundation.layout.Spacer(Modifier.padding(5.dp)) }
            }
        }
    }
    if (showFilters) OrderFilterDialog(
        filters = filters,
        sort = sort,
        onFiltersChange = { filters = it },
        onSortChange = { sort = it },
        onClear = { filters = OrderFilters() },
        onDismiss = { showFilters = false },
    )
}

@Composable private fun OrderSectionHeader(status: OrderStatus, count: Int) {
    val colors = statusColors(status.name)
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(colors.first)); androidx.compose.foundation.layout.Spacer(Modifier.width(9.dp))
        Text(statusLabel(status.name), style = MaterialTheme.typography.titleMedium); androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
        Surface(shape = CircleShape, color = colors.second) { Text(count.toString(), Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium, color = colors.first) }
    }
}

@Composable private fun OrderCard(order: Order, onOpen: (Order) -> Unit, currencyCode: String, modifier: Modifier = Modifier) {
    val colors = statusColors(order.status)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val dueState = classifyDueState(order)
    Surface(modifier.fillMaxWidth().scale(if (pressed) .985f else 1f).clickable(interaction, LocalIndication.current) { onOpen(order) }, RoundedCornerShape(14.dp), MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(order.title, style = MaterialTheme.typography.titleMedium)
                    Text(order.customerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (order.notes.isNotBlank()) Text(order.notes, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(money(order.amountCents, currencyCode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(7.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = colors.second) {
                        AnimatedContent(order.status, transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = .88f)) togetherWith (fadeOut(tween(140)) + scaleOut(targetScale = .92f)) }, label = "orderStatus") { status ->
                            Text(statusLabel(status), Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium, color = colors.first)
                        }
                    }
                    dueState?.let { DueStateChip(it) }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (order.dueAt > 0) dateLabel(order.dueAt) else stringResource(R.string.no_due_date), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.view_details), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable private fun OrderFilterDialog(filters: OrderFilters, sort: OrderSort, onFiltersChange: (OrderFilters) -> Unit, onSortChange: (OrderSort) -> Unit, onClear: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.filters_and_sort)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EnumSelector(R.string.filter_status, filters.status, OrderStatus.entries, { it?.let { statusLabel(it.name) } ?: stringResource(R.string.filter_all) }, { onFiltersChange(filters.copy(status = it)) }, TestTags.StatusFilter)
                EnumSelector(R.string.filter_payment, filters.payment, PaymentFilter.entries, { paymentFilterLabel(it ?: PaymentFilter.All) }, { onFiltersChange(filters.copy(payment = it ?: PaymentFilter.All)) }, TestTags.PaymentFilter, allowAll = false)
                EnumSelector(R.string.filter_due_state, filters.dueState, DueStateFilter.entries, { dueFilterLabel(it) }, { onFiltersChange(filters.copy(dueState = it ?: DueStateFilter.All)) }, TestTags.DueFilter, allowAll = false)
                EnumSelector(R.string.sort_by, sort, OrderSort.entries, { option -> if (option == null) sortLabel(OrderSort.Newest) else sortLabel(option) }, { it?.let(onSortChange) }, TestTags.SortOrders, allowAll = false)
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text(stringResource(R.string.apply)) } },
        dismissButton = { TextButton(onClick = onClear, modifier = Modifier.testTag(TestTags.ClearOrderFilters)) { Text(stringResource(R.string.clear_filters)) } },
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable private fun <T> EnumSelector(@androidx.annotation.StringRes label: Int, selected: T?, options: List<T>, display: @Composable (T?) -> String, onSelect: (T?) -> Unit, tag: String, allowAll: Boolean = true) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }, Modifier.fillMaxWidth().testTag(tag), shape = RoundedCornerShape(10.dp)) { Text(display(selected), Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }
            DropdownMenu(expanded, { expanded = false }) {
                if (allowAll) DropdownMenuItem({ Text(stringResource(R.string.filter_all)) }, { onSelect(null); expanded = false })
                options.forEach { option -> DropdownMenuItem({ Text(display(option)) }, { onSelect(option); expanded = false }) }
            }
        }
    }
}

@Composable private fun dueFilterLabel(filter: DueStateFilter?): String = when (filter) {
    DueStateFilter.Overdue -> stringResource(R.string.due_overdue)
    DueStateFilter.DueToday -> stringResource(R.string.due_today)
    DueStateFilter.Upcoming -> stringResource(R.string.due_upcoming)
    DueStateFilter.NoDueDate -> stringResource(R.string.no_due_date)
    else -> stringResource(R.string.filter_all)
}

@Composable private fun paymentFilterLabel(filter: PaymentFilter): String = when (filter) {
    PaymentFilter.Unpaid -> stringResource(R.string.payment_unpaid)
    PaymentFilter.PartiallyPaid -> stringResource(R.string.payment_partially_paid)
    PaymentFilter.Paid -> stringResource(R.string.payment_paid)
    PaymentFilter.HasPayment -> stringResource(R.string.filter_has_payment)
    PaymentFilter.HasBalance -> stringResource(R.string.filter_has_balance)
    PaymentFilter.All -> stringResource(R.string.filter_all)
}

@Composable private fun sortLabel(sort: OrderSort): String = stringResource(when (sort) {
    OrderSort.Newest -> R.string.sort_newest
    OrderSort.Oldest -> R.string.sort_oldest
    OrderSort.DueSoonest -> R.string.sort_due_soonest
    OrderSort.HighestAmount -> R.string.sort_highest_amount
    OrderSort.LowestAmount -> R.string.sort_lowest_amount
})

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDialog(
    customers: List<Customer>, initialOrder: Order?, preferredCustomer: Customer?, templates: List<OrderTemplate>,
    initialMoreDetailsPreference: Boolean, onMoreDetailsPreferenceChange: (Boolean) -> Unit,
    inlineCustomerState: InlineCustomerState, onAddInlineCustomer: (String, String, String) -> Unit,
    onClearInlineCustomerState: () -> Unit,
    onSaveTemplate: (OrderTemplate, String, String) -> Unit, onDeleteTemplate: (OrderTemplate) -> Unit,
    onDismiss: () -> Unit, onSave: (String, Customer?, String, String, Long, String, PaymentMethod, String) -> Unit,
) {
    var title by rememberSaveable(initialOrder?.id) { mutableStateOf(initialOrder?.title.orEmpty()) }
    var amount by rememberSaveable(initialOrder?.id) { mutableStateOf(initialOrder?.let { minorUnitsInput(it.amountCents) }.orEmpty()) }
    var notes by rememberSaveable(initialOrder?.id) { mutableStateOf(initialOrder?.notes.orEmpty()) }
    var dueAt by rememberSaveable(initialOrder?.id) { mutableLongStateOf(initialOrder?.dueAt ?: 0L) }
    var initialPayment by rememberSaveable(initialOrder?.id) { mutableStateOf("") }
    var initialPaymentNote by rememberSaveable(initialOrder?.id) { mutableStateOf("") }
    var initialPaymentMethod by remember(initialOrder) { mutableStateOf(PaymentMethod.Cash) }
    var customerId by rememberSaveable(initialOrder?.id, preferredCustomer?.id) { mutableStateOf(initialOrder?.customerId ?: preferredCustomer?.id ?: customers.firstOrNull()?.id) }
    var createdCustomer by remember { mutableStateOf<Customer?>(null) }
    val customer = customers.firstOrNull { it.id == customerId } ?: createdCustomer?.takeIf { it.id == customerId }
    var moreDetailsExpanded by rememberSaveable(initialOrder?.id) { mutableStateOf(initialMoreDetailsExpanded(initialMoreDetailsPreference, initialOrder)) }
    var formErrors by remember { mutableStateOf(emptySet<OrderFormError>()) }
    var submitted by remember { mutableStateOf(false) }
    var customerExpanded by remember { mutableStateOf(false) }; var paymentExpanded by remember { mutableStateOf(false) }; var showDatePicker by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<OrderTemplate?>(null) }
    var showTemplateEditor by remember { mutableStateOf(false) }
    var showInlineCustomer by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(inlineCustomerState) {
        if (inlineCustomerState is InlineCustomerState.Success) {
            createdCustomer = inlineCustomerState.customer
            customerId = inlineCustomerState.customer.id
            showInlineCustomer = false
            onClearInlineCustomerState()
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initialOrder == null) R.string.new_order else R.string.edit_order)) },
        text = { Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (initialOrder == null) TextButton(
                onClick = { showTemplates = true }, modifier = Modifier.fillMaxWidth().testTag(TestTags.UseTemplate),
            ) { Text(stringResource(R.string.start_from_template)) }
            DialogField(title, { title = it; formErrors = formErrors - OrderFormError.TitleRequired }, R.string.order_title_required_label, error = formErrors.takeIf { OrderFormError.TitleRequired in it }?.let { stringResource(R.string.order_title_required) })
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.customer_required_label), style = MaterialTheme.typography.labelMedium, color = if (OrderFormError.CustomerRequired in formErrors) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                Box { OutlinedButton({ customerExpanded = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(10.dp)) { Text(customer?.name ?: stringResource(R.string.choose_customer), Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(customerExpanded, { customerExpanded = false }) { customers.forEach { option -> DropdownMenuItem({ Text(option.name) }, { customerId = option.id; formErrors = formErrors - OrderFormError.CustomerRequired; customerExpanded = false }) } } }
                if (OrderFormError.CustomerRequired in formErrors) Text(stringResource(R.string.choose_customer_error), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                TextButton(
                    onClick = { onClearInlineCustomerState(); showInlineCustomer = true },
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp).testTag(TestTags.AddInlineCustomer),
                ) { Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.add_new_customer)) }
            }
            DialogField(amount, { amount = it; formErrors = formErrors - OrderFormError.InvalidAmount }, R.string.amount_required_label, KeyboardType.Decimal, error = formErrors.takeIf { OrderFormError.InvalidAmount in it }?.let { stringResource(R.string.valid_amount_error) })

            val expandedState = stringResource(if (moreDetailsExpanded) R.string.expanded else R.string.collapsed)
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable {
                    moreDetailsExpanded = !moreDetailsExpanded
                    onMoreDetailsPreferenceChange(moreDetailsExpanded)
                }.semantics { role = Role.Button; stateDescription = expandedState },
                shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.more_details_optional), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Icon(Icons.Default.ArrowDropDown, stringResource(if (moreDetailsExpanded) R.string.collapse_more_details else R.string.expand_more_details), Modifier.graphicsLayer { rotationZ = if (moreDetailsExpanded) 180f else 0f })
                }
            }
            AnimatedVisibility(moreDetailsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DialogField(notes, { notes = it }, R.string.notes_optional)
                    OutlinedButton({ showDatePicker = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(10.dp)) { Icon(Icons.Default.DateRange, null); androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp)); Text(if (dueAt > 0) dateLabel(dueAt) else stringResource(R.string.choose_due_date_optional), Modifier.weight(1f)); if (dueAt > 0) IconButton({ dueAt = 0L }) { Icon(Icons.Default.Close, stringResource(R.string.clear_due_date)) } }
                    if (initialOrder == null) {
                        DialogField(initialPayment, { initialPayment = it; formErrors = formErrors - OrderFormError.InvalidInitialPayment }, R.string.initial_payment_amount_optional, KeyboardType.Decimal, error = formErrors.takeIf { OrderFormError.InvalidInitialPayment in it }?.let { stringResource(R.string.valid_payment_amount_error) })
                        AnimatedVisibility(showInitialPaymentDetails(initialPayment)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PaymentMethodSelector(initialPaymentMethod, { initialPaymentMethod = it }, { paymentExpanded = it }, paymentExpanded)
                                DialogField(initialPaymentNote, { initialPaymentNote = it }, R.string.payment_note_optional)
                            }
                        }
                    }
                }
            }
        } },
        confirmButton = { Button(enabled = !submitted, onClick = {
            val errors = validateOrderForm(title, customerId, amount, initialPayment)
            formErrors = errors
            if (errors.isEmpty()) {
                submitted = true
                onSave(title, customer, amount, notes, dueAt, initialPayment, initialPaymentMethod, initialPaymentNote)
            }
        }) { Text(stringResource(R.string.save_order)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }, shape = RoundedCornerShape(18.dp),
    )
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dueAt.takeIf { it > 0 })
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton(onClick = { dueAt = pickerState.selectedDateMillis ?: 0L; showDatePicker = false }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = pickerState) }
    }
    if (showTemplates) OrderTemplatePicker(
        templates = templates,
        onUse = { template ->
            title = template.title
            notes = template.defaultNotes
            template.defaultAmountCents?.let { amount = minorUnitsInput(it) }
            dueAt = templateDueAt(template.defaultDurationDays)
            if (templateRequiresMoreDetails(template)) moreDetailsExpanded = true
            showTemplates = false
        },
        onAdd = { editingTemplate = null; showTemplates = false; showTemplateEditor = true },
        onEdit = { editingTemplate = it; showTemplates = false; showTemplateEditor = true },
        onDelete = onDeleteTemplate,
        onDismiss = { showTemplates = false },
    )
    if (showTemplateEditor) OrderTemplateEditor(
        template = editingTemplate,
        onDismiss = { showTemplateEditor = false; showTemplates = true },
        onSave = { template, defaultAmount, duration ->
            onSaveTemplate(template, defaultAmount, duration)
            showTemplateEditor = false
            showTemplates = true
        },
    )
    if (showInlineCustomer) InlineCustomerDialog(
        state = inlineCustomerState,
        onSave = onAddInlineCustomer,
        onDismiss = { if (inlineCustomerState !is InlineCustomerState.Saving) { showInlineCustomer = false; onClearInlineCustomerState() } },
    )
}

@Composable
private fun InlineCustomerDialog(
    state: InlineCustomerState,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    val saving = state is InlineCustomerState.Saving
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_new_customer)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DialogField(name, { name = it; nameError = false }, R.string.customer_name_required_label, error = if (nameError) stringResource(R.string.customer_name_required) else null)
            DialogField(email, { email = it }, R.string.email_optional, KeyboardType.Email)
            DialogField(phone, { phone = it }, R.string.phone_optional, KeyboardType.Phone)
            if (state is InlineCustomerState.Failure) Text(state.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = {
            Button(
                onClick = { if (name.isBlank()) nameError = true else onSave(name, email, phone) },
                enabled = !saving,
                modifier = Modifier.testTag(TestTags.SaveInlineCustomer),
            ) {
                if (saving) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
                Text(stringResource(R.string.save_customer))
            }
        },
        dismissButton = { TextButton(onDismiss, enabled = !saving) { Text(stringResource(R.string.back_to_order)) } },
    )
}

@Composable
private fun OrderTemplatePicker(
    templates: List<OrderTemplate>, onUse: (OrderTemplate) -> Unit, onAdd: () -> Unit,
    onEdit: (OrderTemplate) -> Unit, onDelete: (OrderTemplate) -> Unit, onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.order_templates)) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (templates.isEmpty()) Text(stringResource(R.string.no_order_templates), color = MaterialTheme.colorScheme.onSurfaceVariant)
                templates.forEach { template ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onUse(template) }.testTag(TestTags.TemplateItemPrefix + template.id),
                        shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(template.title, style = MaterialTheme.typography.titleMedium)
                                val details = listOfNotNull(
                                    template.defaultAmountCents?.let { stringResource(R.string.template_default_price, minorUnitsInput(it)) },
                                    template.defaultDurationDays?.let { stringResource(R.string.template_due_days, it) },
                                ).joinToString(" · ")
                                if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton({ onEdit(template) }) { Icon(Icons.Default.Edit, stringResource(R.string.edit_template)) }
                            IconButton({ onDelete(template) }) { Icon(Icons.Default.Delete, stringResource(R.string.delete_template), tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onAdd, Modifier.testTag(TestTags.AddTemplate)) { Text(stringResource(R.string.new_template)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun OrderTemplateEditor(template: OrderTemplate?, onDismiss: () -> Unit, onSave: (OrderTemplate, String, String) -> Unit) {
    var title by remember(template) { mutableStateOf(template?.title.orEmpty()) }
    var notes by remember(template) { mutableStateOf(template?.defaultNotes.orEmpty()) }
    var amount by remember(template) { mutableStateOf(template?.defaultAmountCents?.let(::minorUnitsInput).orEmpty()) }
    var duration by remember(template) { mutableStateOf(template?.defaultDurationDays?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (template == null) R.string.new_template else R.string.edit_template)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DialogField(title, { title = it }, R.string.order_title)
            DialogField(notes, { notes = it }, R.string.default_notes)
            DialogField(amount, { amount = it }, R.string.optional_default_price, KeyboardType.Decimal)
            DialogField(duration, { duration = it.filter(Char::isDigit) }, R.string.optional_duration_days, KeyboardType.Number)
            Text(stringResource(R.string.template_duration_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } },
        confirmButton = { Button({ onSave((template ?: OrderTemplate()).copy(title = title, defaultNotes = notes), amount, duration) }, Modifier.testTag(TestTags.SaveTemplate)) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun OrderDetailDialog(
    order: Order,
    customer: Customer?,
    payments: List<Payment>,
    currencyCode: String,
    merchantName: String,
    conversation: Conversation?,
    onStatus: (OrderStatus) -> Unit,
    onAddPayment: () -> Unit,
    onEditPayment: (Payment) -> Unit,
    onDeletePayment: (Payment) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onEnableTracking: ((String) -> Unit) -> Unit,
    onActionUnavailable: () -> Unit,
    onDismiss: () -> Unit,
) {
    var statusExpanded by remember { mutableStateOf(false) }
    var showConversation by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val dueState = classifyDueState(order)
    val summary = ledgerSummary(order, payments) ?: paymentSummary(order.amountCents, 0L)
    val statusText = statusLabel(order.status)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 18.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(order.title, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(order.customerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(shape = CircleShape, color = statusColors(order.status).second) { Text(statusText, Modifier.padding(horizontal = 11.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = statusColors(order.status).first) }
                    IconButton(onDismiss) { Icon(Icons.Default.Close, stringResource(R.string.close)) }
                }
                HorizontalDivider()
                LazyColumn(contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 36.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item { CommandSection(R.string.order_progress) { OrderProgress(order.status) } }
                    item { CommandSection(R.string.deadline) { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.DateRange, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp)); Column { Text(if (order.dueAt > 0) dateLabel(order.dueAt) else stringResource(R.string.no_due_date), style = MaterialTheme.typography.titleLarge); Text(if (order.dueAt > 0) stringResource(R.string.due_date) else stringResource(R.string.no_deadline_caption), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } }; dueState?.let { DueStateChip(it) } } } }
                    if (order.notes.isNotBlank()) item { CommandSection(R.string.order_details) { Text(order.notes, style = MaterialTheme.typography.bodyMedium) } }
                    item { CommandSection(R.string.financial_summary) { PaymentTotals(order, summary, currencyCode); Spacer(Modifier.height(10.dp)); DetailRow(R.string.payment_status, paymentStatusLabel(effectivePaymentStatus(order, payments).name)); if (!order.paymentLedgerInitialized) { Spacer(Modifier.height(6.dp)); Text(stringResource(R.string.legacy_payment_notice, paymentStatusLabel(order.paymentStatus)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
                    item {
                        CommandSection(R.string.quick_actions) {
                            Box { Button({ statusExpanded = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.change_status)); Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(statusExpanded, { statusExpanded = false }) { OrderStatus.entries.forEach { status -> DropdownMenuItem({ Text(statusLabel(status.name)) }, { statusExpanded = false; onStatus(status) }) } } }
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { OutlinedButton(onAddPayment, Modifier.weight(1f).testTag(TestTags.AddPayment)) { Text(stringResource(R.string.add_payment)) }; CustomerUpdateAction(order, customer, summary, currencyCode, merchantName, onEnableTracking, onActionUnavailable, Modifier.weight(1f)) }
                            Spacer(Modifier.height(8.dp)); TrackingLinkAction(order, merchantName, onEnableTracking, onActionUnavailable)
                        }
                    }
                    item { CommandSection(R.string.payment_history) { if (payments.isEmpty()) Text(stringResource(R.string.no_payments), color = MaterialTheme.colorScheme.onSurfaceVariant) else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { payments.forEach { payment -> PaymentRow(payment, currencyCode, { onEditPayment(payment) }, { onDeletePayment(payment) }) } } } }
                    item { CommandSection(R.string.customer) { CustomerCommandCard(customer, order.customerName, onActionUnavailable) } }
                    if (order.creationSource == OrderCreationSource.Bot.name || order.conversationId.isNotBlank()) item {
                        CommandSection(R.string.conversation) {
                            DetailRow(R.string.channel, conversation?.channel ?: order.sourceChannel)
                            DetailRow(R.string.automation_status, order.automationStatus)
                            conversation?.lastMessagePreview?.takeIf(String::isNotBlank)?.let { Spacer(Modifier.height(8.dp)); Text(it, style = MaterialTheme.typography.bodyMedium) }
                            order.handoffReason.takeIf(String::isNotBlank)?.let { Spacer(Modifier.height(8.dp)); Text(stringResource(R.string.handoff_reason_value, it), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Spacer(Modifier.height(10.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton({ showConversation = true }, Modifier.weight(1f)) { Text(stringResource(R.string.view_conversation)) }
                                OutlinedButton({
                                    val url = conversation?.externalOpenUrl.orEmpty()
                                    if (url.isBlank()) onActionUnavailable() else runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onFailure { onActionUnavailable() }
                                }, Modifier.weight(1f), enabled = !conversation?.externalOpenUrl.isNullOrBlank()) { Text(stringResource(R.string.open_conversation)) }
                            }
                        }
                    }
                    item { Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { TextButton(onDelete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }; OutlinedButton(onEdit) { Text(stringResource(R.string.edit_order)) } } }
                }
            }
        }
    }
    if (showConversation) AlertDialog(
        onDismissRequest = { showConversation = false },
        title = { Text(stringResource(R.string.conversation)) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.automated_conversation_notice), color = MaterialTheme.colorScheme.onSurfaceVariant)
            DetailRow(R.string.channel, conversation?.channel ?: order.sourceChannel)
            DetailRow(R.string.conversation_status, conversation?.status ?: order.automationStatus)
            conversation?.lastMessagePreview?.takeIf(String::isNotBlank)?.let { Text(it) }
        } },
        confirmButton = { TextButton({ showConversation = false }) { Text(stringResource(R.string.done)) } },
    )
}

@Composable private fun CommandSection(@androidx.annotation.StringRes title: Int, content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), RoundedCornerShape(14.dp), MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Column(Modifier.padding(16.dp)) { Text(stringResource(title), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); Spacer(Modifier.height(10.dp)); content() } }
}

@Composable private fun OrderProgress(status: String) {
    val lifecycle = listOf(OrderStatus.Pending, OrderStatus.Confirmed, OrderStatus.InProgress, OrderStatus.Ready, OrderStatus.Completed)
    if (status == OrderStatus.Cancelled.name) { Text(statusLabel(status), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error); return }
    val current = lifecycle.indexOfFirst { it.name == status }.coerceAtLeast(0)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { lifecycle.forEachIndexed { index, step -> Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { if (index > 0) Box(Modifier.weight(1f).height(2.dp).background(if (index <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)); Box(Modifier.size(if (index == current) 13.dp else 10.dp).clip(CircleShape).background(if (index <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)); if (index < lifecycle.lastIndex) Box(Modifier.weight(1f).height(2.dp).background(if (index < current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)) }; Text(statusLabel(step.name), style = MaterialTheme.typography.labelSmall, maxLines = 2, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } } }
}

@Composable private fun CustomerCommandCard(customer: Customer?, fallbackName: String, onUnavailable: () -> Unit) {
    Text(customer?.name ?: fallbackName, style = MaterialTheme.typography.titleMedium)
    customer?.email?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    customer?.phone?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    if (customer == null || (customer.email.isBlank() && customer.phone.isBlank())) { Spacer(Modifier.height(4.dp)); Text(stringResource(R.string.no_contact_details), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant); return }
    Spacer(Modifier.height(10.dp)); CompactCustomerContactActions(customer, onUnavailable)
}

@Composable
private fun CustomerUpdateAction(
    order: Order,
    customer: Customer?,
    summary: com.rietalgharib.ordernest.data.PaymentSummary,
    currencyCode: String,
    merchantName: String,
    onEnableTracking: ((String) -> Unit) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryType = when (order.status) {
        OrderStatus.Ready.name -> CustomerUpdateType.Ready
        OrderStatus.Completed.name -> CustomerUpdateType.Completed
        else -> CustomerUpdateType.OrderUpdate
    }
    val types = buildList {
        add(primaryType)
        if (order.paymentLedgerInitialized && summary.status != PaymentStatus.Paid) add(CustomerUpdateType.PaymentSummary)
    }.distinct()
    var showChooser by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf<CustomerUpdateType?>(null) }
    var publicLink by remember(order.trackingToken) {
        mutableStateOf(order.trackingToken.takeIf(String::isNotBlank)?.let(::trackingLink).orEmpty())
    }

    fun choose(type: CustomerUpdateType) {
        if (publicLink.isNotBlank()) selectedType = type
        else onEnableTracking { link -> publicLink = link; selectedType = type }
        showChooser = false
    }

    OutlinedButton(
        onClick = { if (types.size == 1) choose(types.first()) else showChooser = true },
        modifier = modifier.testTag(TestTags.SendCustomerUpdate),
    ) {
        Icon(Icons.Default.Send, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.send_update))
    }

    if (showChooser) AlertDialog(
        onDismissRequest = { showChooser = false },
        title = { Text(stringResource(R.string.customer_update_choose)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { type -> OutlinedButton({ choose(type) }, Modifier.fillMaxWidth()) { Text(customerUpdateTypeLabel(type)) } }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton({ showChooser = false }) { Text(stringResource(R.string.cancel)) } },
    )

    selectedType?.let { type ->
        val message = customerUpdateMessage(type, order, customer, summary, currencyCode, merchantName, publicLink)
        val shareTitle = stringResource(R.string.share_order_update)
        val copied = stringResource(R.string.message_copied)
        val phone = customer?.phone?.let(::normalizedContactPhone)

        fun shareSheet() {
            val intent = Intent(Intent.ACTION_SEND).apply { this.type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message) }
            runCatching { context.startActivity(Intent.createChooser(intent, shareTitle)) }.onFailure { onUnavailable() }
        }
        fun openWhatsApp() {
            if (phone == null) return
            val uri = Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")
            val standard = Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp")
            val business = Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp.w4b")
            runCatching { context.startActivity(standard) }
                .recoverCatching { context.startActivity(business) }
                .onFailure { shareSheet() }
        }

        AlertDialog(
            onDismissRequest = { selectedType = null },
            title = { Text(stringResource(R.string.customer_update_preview)) },
            text = { SelectionContainer { Text(message, style = MaterialTheme.typography.bodyMedium) } },
            confirmButton = {
                Button(onClick = { openWhatsApp(); selectedType = null }, enabled = phone != null) {
                    Text(stringResource(R.string.send_whatsapp))
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(shareTitle, message))
                        Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                    }) { Text(stringResource(R.string.copy_message)) }
                    TextButton(onClick = { shareSheet(); selectedType = null }) { Text(stringResource(R.string.share)) }
                }
            },
        )
    }
}

@Composable
private fun customerUpdateTypeLabel(type: CustomerUpdateType): String = stringResource(when (type) {
    CustomerUpdateType.OrderUpdate -> R.string.customer_update_order
    CustomerUpdateType.Ready -> R.string.customer_update_ready
    CustomerUpdateType.Completed -> R.string.customer_update_completed
    CustomerUpdateType.PaymentSummary -> R.string.customer_update_payment
})

@Composable
private fun customerUpdateMessage(
    type: CustomerUpdateType,
    order: Order,
    customer: Customer?,
    summary: com.rietalgharib.ordernest.data.PaymentSummary,
    currencyCode: String,
    merchantName: String,
    publicLink: String,
): String {
    val body = when (type) {
        CustomerUpdateType.OrderUpdate -> stringResource(R.string.customer_update_order_body, order.title, statusLabel(order.status))
        CustomerUpdateType.Ready -> stringResource(R.string.customer_update_ready_body, order.title)
        CustomerUpdateType.Completed -> stringResource(R.string.customer_update_completed_body, order.title)
        CustomerUpdateType.PaymentSummary -> stringResource(R.string.customer_update_payment_body, order.title)
    }
    val includePayment = type == CustomerUpdateType.PaymentSummary
    return generateCustomerUpdateMessage(CustomerUpdateContent(
        greeting = stringResource(R.string.customer_update_greeting, customer?.name ?: order.customerName),
        body = body,
        trackingIntro = stringResource(R.string.customer_update_track),
        trackingLink = publicLink,
        closing = stringResource(R.string.customer_update_closing, merchantName),
        total = if (includePayment) stringResource(R.string.customer_update_total, money(order.amountCents, currencyCode)) else null,
        paid = if (includePayment) stringResource(R.string.customer_update_paid, money(summary.paidCents, currencyCode)) else null,
        remaining = if (includePayment) stringResource(R.string.customer_update_remaining, money(summary.remainingCents, currencyCode)) else null,
    ))
}

@Composable
private fun TrackingLinkAction(
    order: Order,
    merchantName: String,
    onEnableTracking: ((String) -> Unit) -> Unit,
    onUnavailable: () -> Unit,
) {
    val context = LocalContext.current
    var link by remember(order.trackingToken) {
        mutableStateOf(order.trackingToken.takeIf { it.isNotBlank() }?.let(::trackingLink).orEmpty())
    }
    var showActions by remember { mutableStateOf(false) }
    val shareTitle = stringResource(R.string.share_tracking_link)
    val copiedMessage = stringResource(R.string.tracking_link_copied)
    val message = if (link.isBlank()) "" else stringResource(R.string.tracking_link_message, merchantName, order.title, link)

    OutlinedButton(
        onClick = {
            if (link.isNotBlank()) showActions = true
            else onEnableTracking { createdLink -> link = createdLink; showActions = true }
        },
        modifier = Modifier.fillMaxWidth().testTag(TestTags.ShareTrackingLink),
    ) {
        Icon(Icons.Default.Share, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.share_tracking_link))
    }

    if (showActions && link.isNotBlank()) AlertDialog(
        onDismissRequest = { showActions = false },
        title = { Text(stringResource(R.string.share_tracking_link)) },
        text = { Text(link, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, message) }
                runCatching { context.startActivity(Intent.createChooser(intent, shareTitle)) }.onFailure { onUnavailable() }
                showActions = false
            }) { Text(stringResource(R.string.share)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText(shareTitle, link))
                    Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
                    showActions = false
                }) { Text(stringResource(R.string.copy_link)) }
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        setPackage("com.whatsapp")
                        putExtra(Intent.EXTRA_TEXT, message)
                    }
                    runCatching {
                        if (intent.resolveActivity(context.packageManager) == null) error("unavailable")
                        context.startActivity(intent)
                    }.onFailure { onUnavailable() }
                    showActions = false
                }) { Text(stringResource(R.string.whatsapp_customer)) }
            }
        },
    )
}

@Composable private fun PaymentTotals(order: Order, summary: com.rietalgharib.ordernest.data.PaymentSummary, currencyCode: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PaymentTotalItem(R.string.total, money(order.amountCents, currencyCode), Modifier.weight(1f))
        PaymentTotalItem(R.string.paid, if (order.paymentLedgerInitialized) money(summary.paidCents, currencyCode) else "—", Modifier.weight(1f))
        PaymentTotalItem(R.string.remaining, if (order.paymentLedgerInitialized) money(summary.remainingCents, currencyCode) else "—", Modifier.weight(1f))
    }
}

@Composable private fun PaymentTotalItem(@androidx.annotation.StringRes label: Int, value: String, modifier: Modifier) {
    Surface(modifier, RoundedCornerShape(10.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .55f)) { Column(Modifier.padding(10.dp)) { Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant); Text(value, style = MaterialTheme.typography.labelLarge) } }
}

@Composable private fun PaymentRow(payment: Payment, currencyCode: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) { Column(Modifier.fillMaxWidth().padding(12.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text(money(payment.amountCents, currencyCode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary); Text(paymentMethodLabel(payment.paymentMethod), style = MaterialTheme.typography.labelMedium) }
        Text(dateLabel(payment.paidAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (payment.note.isNotBlank()) Text(payment.note, style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), Arrangement.End) { TextButton(onEdit) { Text(stringResource(R.string.edit)) }; TextButton(onDelete) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) } }
    } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun PaymentDialog(initialPayment: Payment?, onDismiss: () -> Unit, onSave: (String, Long, PaymentMethod, String) -> Unit) {
    var amount by remember(initialPayment) { mutableStateOf(initialPayment?.let { minorUnitsInput(it.amountCents) }.orEmpty()) }
    var paidAt by remember(initialPayment) { mutableLongStateOf(initialPayment?.paidAt ?: System.currentTimeMillis()) }
    var method by remember(initialPayment) { mutableStateOf(PaymentMethod.entries.firstOrNull { it.name == initialPayment?.paymentMethod } ?: PaymentMethod.Cash) }
    var note by remember(initialPayment) { mutableStateOf(initialPayment?.note.orEmpty()) }
    var methodExpanded by remember { mutableStateOf(false) }; var showDatePicker by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(if (initialPayment == null) R.string.add_payment else R.string.edit_payment)) }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DialogField(amount, { amount = it }, R.string.payment_amount, KeyboardType.Decimal, Modifier.testTag(TestTags.PaymentAmount))
        PaymentMethodSelector(method, { method = it }, { methodExpanded = it }, methodExpanded)
        OutlinedButton({ showDatePicker = true }, Modifier.fillMaxWidth()) { Icon(Icons.Default.DateRange, null); Spacer(Modifier.width(8.dp)); Text(dateLabel(paidAt)) }
        DialogField(note, { note = it }, R.string.payment_note)
    } }, confirmButton = { Button({ onSave(amount, paidAt, method, note) }, Modifier.testTag(TestTags.SavePayment)) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } })
    if (showDatePicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = paidAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = { TextButton({ paidAt = picker.selectedDateMillis ?: paidAt; showDatePicker = false }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton({ showDatePicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(picker) }
    }
}

@Composable private fun PaymentMethodSelector(selected: PaymentMethod, onSelect: (PaymentMethod) -> Unit, onExpanded: (Boolean) -> Unit, expanded: Boolean) {
    Box { OutlinedButton({ onExpanded(true) }, Modifier.fillMaxWidth().testTag(TestTags.PaymentMethod)) { Text(paymentMethodLabel(selected.name), Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null) }; DropdownMenu(expanded, { onExpanded(false) }) { PaymentMethod.entries.forEach { method -> DropdownMenuItem({ Text(paymentMethodLabel(method.name)) }, { onSelect(method); onExpanded(false) }) } } }
}

@Composable fun paymentMethodLabel(method: String): String = stringResource(when (method) {
    PaymentMethod.BankTransfer.name -> R.string.payment_method_bank_transfer
    PaymentMethod.InstaPay.name -> R.string.payment_method_instapay
    PaymentMethod.DigitalWallet.name -> R.string.payment_method_digital_wallet
    PaymentMethod.Other.name -> R.string.payment_method_other
    else -> R.string.payment_method_cash
})
