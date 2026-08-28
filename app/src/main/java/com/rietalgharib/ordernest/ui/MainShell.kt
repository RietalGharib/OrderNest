package com.rietalgharib.ordernest.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.ThemeMode
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.ui.theme.*
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

private data class Destination(@StringRes val label: Int, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    userId: String,
    email: String,
    onSignOut: () -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val model: BusinessViewModel = viewModel(factory = BusinessViewModel.factory(userId))
    val state by model.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val destinations = listOf(
        Destination(R.string.dashboard, Icons.Default.Home),
        Destination(R.string.orders, Icons.AutoMirrored.Filled.List),
        Destination(R.string.customers, Icons.Default.Person),
    )
    var selected by remember { mutableIntStateOf(0) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var showOrderDialog by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    val customerAddedMessage = stringResource(R.string.customer_added)
    val orderAddedMessage = stringResource(R.string.order_added)

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); model.clearMessage() }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            PremiumTopBar(
                title = stringResource(destinations[selected].label),
                email = email,
                onProfile = { showAccount = true },
            )
        },
        bottomBar = {
            PremiumNavigationBar(destinations, selected) { selected = it }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = selected != 0,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                ExtendedFloatingActionButton(
                    onClick = { if (selected == 1) showOrderDialog = true else showCustomerDialog = true },
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text(stringResource(if (selected == 1) R.string.new_order else R.string.new_customer)) },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "mainNavigation",
            ) { destination ->
                when (destination) {
                    0 -> DashboardScreen(email, state.orders, state.customers) { selected = it }
                    1 -> OrdersScreen(state.orders, model::advanceStatus)
                    else -> CustomersScreen(state.customers) { selectedCustomer = it }
                }
            }
            if (state.isLoading) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }

    if (showCustomerDialog) CustomerDialog(
        onDismiss = { showCustomerDialog = false },
        onSave = { name, customerEmail, phone ->
            model.addCustomer(name, customerEmail, phone, customerAddedMessage)
            showCustomerDialog = false
        },
    )
    if (showOrderDialog) OrderDialog(
        customers = state.customers,
        onDismiss = { showOrderDialog = false },
        onSave = { title, customer, amount, notes ->
            model.addOrder(title, customer, amount, notes, orderAddedMessage)
            showOrderDialog = false
        },
    )
    selectedCustomer?.let { CustomerDetailDialog(it) { selectedCustomer = null } }
    if (showAccount) AccountSheet(
        email = email,
        language = language,
        onLanguageChange = onLanguageChange,
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
        onSignOut = onSignOut,
        onDismiss = { showAccount = false },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PremiumTopBar(title: String, email: String, onProfile: () -> Unit) {
    TopAppBar(
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.brand_name), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        actions = {
            Surface(
                modifier = Modifier.padding(end = 16.dp).size(44.dp).clickable(onClick = onProfile),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(email.firstOrNull()?.uppercase() ?: "O", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun PremiumNavigationBar(destinations: List<Destination>, selected: Int, onSelect: (Int) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
            destinations.forEachIndexed { index, destination ->
                val iconScale by animateFloatAsState(if (selected == index) 1f else 0.92f, tween(180), label = "navIconScale")
                NavigationBarItem(
                    modifier = Modifier.weight(1f),
                    selected = selected == index,
                    onClick = { onSelect(index) },
                    icon = { Icon(destination.icon, null, Modifier.size(22.dp).scale(iconScale)) },
                    label = { Text(stringResource(destination.label), style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DashboardScreen(email: String, orders: List<Order>, customers: List<Customer>, navigate: (Int) -> Unit) {
    val openOrders = orders.count { it.status != OrderStatus.Completed.name }
    val pendingOrders = orders.count { it.status == OrderStatus.Pending.name }
    val inProgressOrders = orders.count { it.status == OrderStatus.InProgress.name }
    val completedOrders = orders.count { it.status == OrderStatus.Completed.name }
    val revenue = orders.filter { it.status == OrderStatus.Completed.name }.sumOf { it.amountCents }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            WelcomeCard(email.substringBefore('@'))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(R.string.open_orders, openOrders.toString(), stringResource(R.string.order_breakdown, pendingOrders, inProgressOrders), Icons.AutoMirrored.Filled.List, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f)) { navigate(1) }
                MetricCard(R.string.customers, customers.size.toString(), null, Icons.Default.Person, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f)) { navigate(2) }
            }
        }
        item {
            RevenueCard(revenue, completedOrders)
        }
        item {
            SectionHeader(R.string.recent_activity, orders.isNotEmpty()) { navigate(1) }
        }
        if (orders.isEmpty()) item { EmptyState(Icons.AutoMirrored.Filled.List, R.string.recent_activity, R.string.add_first_activity) }
        else items(orders.take(4), key = { it.id }) {
            ActivityRow(
                it,
                Modifier.animateItem(
                    fadeInSpec = tween(420),
                    placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    fadeOutSpec = tween(180),
                ),
            )
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun WelcomeCard(userName: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
    ) {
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

@Composable
private fun MetricCard(
    @StringRes label: Int,
    value: String,
    supporting: String?,
    icon: ImageVector,
    accent: Color,
    softColor: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.975f else 1f, tween(120), label = "metricPress")
    Surface(
        modifier = modifier.height(164.dp).scale(scale).clickable(interaction, LocalIndication.current, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
    ) {
        Column(Modifier.padding(16.dp), Arrangement.SpaceBetween) {
            IconContainer(icon, accent, softColor, 36.dp)
            Column {
                Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!supporting.isNullOrBlank()) {
                    Text(supporting, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                ViewAllAction(onClick)
            }
        }
    }
}

@Composable
private fun IconContainer(
    icon: ImageVector,
    accent: Color,
    background: Color,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(size * 0.52f), tint = accent)
    }
}

@Composable
private fun ViewAllAction(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        Text(stringResource(R.string.view_all), style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(15.dp))
    }
}

@Composable
private fun SectionHeader(@StringRes title: Int, showAction: Boolean, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        if (showAction) ViewAllAction(onAction)
    }
}

@Composable
private fun StatusChip() {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(R.string.active), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun RevenueCard(revenue: Long, completedOrders: Int) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(22.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column {
                Text(stringResource(R.string.completed_revenue), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(money(revenue), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(5.dp))
                Text(stringResource(R.string.order_count, completedOrders), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.revenue_caption), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
            IconContainer(Icons.Default.Star, MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, 54.dp)
        }
    }
}

@Composable
private fun ActivityRow(order: Order, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            IconContainer(Icons.AutoMirrored.Filled.List, statusColors(order.status).first, statusColors(order.status).second, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(order.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(order.customerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(dateLabel(order.createdAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(money(order.amountCents), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun OrdersScreen(orders: List<Order>, onAdvance: (Order) -> Unit) {
    var query by remember { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current
    val filtered = orders.filter { it.title.contains(query, true) || it.customerName.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SearchField(query, { query = it }, R.string.search_orders)
        Spacer(Modifier.height(16.dp))
        if (filtered.isEmpty()) EmptyState(Icons.AutoMirrored.Filled.List, R.string.no_orders, R.string.no_orders_body)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 104.dp)) {
            item { Text(stringResource(R.string.order_count, filtered.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(filtered, key = { it.id }) { order ->
                OrderCard(
                    order,
                    { selectedOrder ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAdvance(selectedOrder)
                    },
                    Modifier.animateItem(
                        fadeInSpec = tween(420),
                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        fadeOutSpec = tween(180),
                    ),
                )
            }
        }
    }
}

@Composable
private fun CustomersScreen(customers: List<Customer>, onCustomer: (Customer) -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = customers.filter { it.name.contains(query, true) || it.email.contains(query, true) || it.phone.contains(query, true) }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        SearchField(query, { query = it }, R.string.search_customers)
        Spacer(Modifier.height(16.dp))
        if (filtered.isEmpty()) EmptyState(Icons.Default.Person, R.string.no_customers, R.string.no_customers_body)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 104.dp)) {
            item { Text(stringResource(R.string.customer_count, filtered.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(filtered, key = { it.id }) { customer ->
                CustomerCard(
                    customer,
                    Modifier.animateItem(
                        fadeInSpec = tween(420),
                        placementSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        fadeOutSpec = tween(180),
                    ),
                ) { onCustomer(customer) }
            }
        }
    }
}

@Composable
private fun SearchField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(stringResource(label)) },
        leadingIcon = { Icon(Icons.Default.Search, null) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CustomerCard(customer: Customer, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, tween(110), label = "customerPress")
    Surface(
        modifier = modifier.fillMaxWidth().scale(scale).clickable(interaction, LocalIndication.current, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(avatarColor(customer.name)), contentAlignment = Alignment.Center) {
                Text(initials(customer.name), style = MaterialTheme.typography.titleMedium, color = Purple700)
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(customer.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (customer.email.isNotBlank()) Text(customer.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (customer.phone.isNotBlank()) Text(customer.phone, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(7.dp))
                StatusChip()
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f))
        }
    }
}

@Composable
private fun OrderCard(order: Order, onAdvance: (Order) -> Unit, modifier: Modifier = Modifier) {
    val colors = statusColors(order.status)
    val animatedAccent by animateColorAsState(colors.first, tween(360), label = "statusAccent")
    val animatedContainer by animateColorAsState(colors.second, tween(360), label = "statusContainer")
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, tween(110), label = "orderPress")
    Surface(
        modifier = modifier.fillMaxWidth().scale(scale).clickable(interaction, LocalIndication.current) { onAdvance(order) },
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(order.title, style = MaterialTheme.typography.titleMedium)
                    Text(order.customerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (order.notes.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(order.notes, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(money(order.amountCents), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = animatedContainer) {
                    AnimatedContent(
                        targetState = order.status,
                        transitionSpec = {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.88f)) togetherWith
                                (fadeOut(tween(140)) + scaleOut(targetScale = 0.92f))
                        },
                        label = "orderStatus",
                    ) { status ->
                        Text(
                            statusLabel(status),
                            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = animatedAccent,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(dateLabel(order.createdAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.tap_advance), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun EmptyState(icon: ImageVector, @StringRes title: Int, @StringRes body: Int) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(18.dp))
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(7.dp))
        Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun CustomerDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_customer)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DialogField(name, { name = it }, R.string.name)
                DialogField(email, { email = it }, R.string.email, KeyboardType.Email)
                DialogField(phone, { phone = it }, R.string.phone, KeyboardType.Phone)
            }
        },
        confirmButton = { Button(onClick = { onSave(name, email, phone) }) { Text(stringResource(R.string.save_customer)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable
private fun OrderDialog(customers: List<Customer>, onDismiss: () -> Unit, onSave: (String, Customer?, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf<Customer?>(customers.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_order)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DialogField(title, { title = it }, R.string.order_title)
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                        Text(customer?.name ?: stringResource(R.string.choose_customer), Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(expanded, { expanded = false }) {
                        customers.forEach { option -> DropdownMenuItem({ Text(option.name) }, { customer = option; expanded = false }) }
                    }
                }
                DialogField(amount, { amount = it }, R.string.amount, KeyboardType.Decimal)
                DialogField(notes, { notes = it }, R.string.notes)
            }
        },
        confirmButton = { Button(onClick = { onSave(title, customer, amount, notes) }) { Text(stringResource(R.string.save_order)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable
private fun DialogField(value: String, onValueChange: (String) -> Unit, @StringRes label: Int, type: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value,
        onValueChange,
        label = { Text(stringResource(label)) },
        keyboardOptions = KeyboardOptions(keyboardType = type),
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun CustomerDetailDialog(customer: Customer, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(avatarColor(customer.name)), contentAlignment = Alignment.Center) {
                Text(initials(customer.name), style = MaterialTheme.typography.titleLarge, color = Purple700)
            }
        },
        title = { Text(customer.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.contact_details), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (customer.email.isNotBlank()) ContactRow(Icons.Default.Email, customer.email)
                if (customer.phone.isNotBlank()) ContactRow(Icons.Default.Phone, customer.phone)
                if (customer.email.isBlank() && customer.phone.isBlank()) Text(stringResource(R.string.no_contact_details))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable
private fun ContactRow(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSheet(
    email: String,
    language: String,
    onLanguageChange: (String) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
            Text(stringResource(R.string.account), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.signed_in_as), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(email, style = MaterialTheme.typography.bodyLarge)
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = language == "en", onClick = { onLanguageChange("en") }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text(stringResource(R.string.english)) }
                SegmentedButton(selected = language == "ar", onClick = { onLanguageChange("ar") }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text(stringResource(R.string.arabic)) }
            }
            HorizontalDivider(Modifier.padding(vertical = 20.dp))
            Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(selected = themeMode == ThemeMode.System, onClick = { onThemeModeChange(ThemeMode.System) }, shape = SegmentedButtonDefaults.itemShape(0, 3)) { Text(stringResource(R.string.theme_system)) }
                SegmentedButton(selected = themeMode == ThemeMode.Light, onClick = { onThemeModeChange(ThemeMode.Light) }, shape = SegmentedButtonDefaults.itemShape(1, 3)) { Text(stringResource(R.string.theme_light)) }
                SegmentedButton(selected = themeMode == ThemeMode.Dark, onClick = { onThemeModeChange(ThemeMode.Dark) }, shape = SegmentedButtonDefaults.itemShape(2, 3)) { Text(stringResource(R.string.theme_dark)) }
            }
            Spacer(Modifier.height(20.dp))
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Default.ExitToApp, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.sign_out))
            }
        }
    }
}

@Composable
private fun statusColors(status: String): Pair<Color, Color> = when (status) {
    OrderStatus.Completed.name -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
    OrderStatus.InProgress.name -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
    else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
}

@Composable
private fun statusLabel(status: String) = stringResource(
    when (status) {
        OrderStatus.Completed.name -> R.string.status_completed
        OrderStatus.InProgress.name -> R.string.status_in_progress
        else -> R.string.status_pending
    },
)

@Composable private fun avatarColor(name: String) = MaterialTheme.colorScheme.surfaceVariant
private fun initials(name: String) = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "?" }
private fun money(cents: Long) = NumberFormat.getCurrencyInstance(Locale.US).format(cents / 100.0)
private fun dateLabel(timestamp: Long): String = if (timestamp <= 0) "" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(timestamp))
