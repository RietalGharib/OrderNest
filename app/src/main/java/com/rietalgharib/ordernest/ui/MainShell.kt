package com.rietalgharib.ordernest.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rietalgharib.ordernest.LocalePreferences
import com.rietalgharib.ordernest.R
import com.rietalgharib.ordernest.ThemeMode
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderTemplate
import com.rietalgharib.ordernest.data.Payment
import com.rietalgharib.ordernest.ui.components.DeleteConfirmationDialog
import com.rietalgharib.ordernest.ui.customers.CustomerDetailDialog
import com.rietalgharib.ordernest.ui.customers.CustomerDialog
import com.rietalgharib.ordernest.ui.customers.CustomersScreen
import com.rietalgharib.ordernest.ui.dashboard.DashboardScreen
import com.rietalgharib.ordernest.ui.orders.OrderDetailDialog
import com.rietalgharib.ordernest.ui.orders.DueStateFilter
import com.rietalgharib.ordernest.ui.orders.OrderDialog
import com.rietalgharib.ordernest.ui.orders.PaymentDialog
import com.rietalgharib.ordernest.ui.orders.OrdersScreen
import com.rietalgharib.ordernest.ui.settings.AccountSheet
import com.rietalgharib.ordernest.ui.catalog.CatalogManagementDialog
import com.rietalgharib.ordernest.ui.conversations.ConversationManagementDialog
import com.rietalgharib.ordernest.ui.conversations.ConversationTranscriptDialog
import com.rietalgharib.ordernest.data.Conversation
import com.rietalgharib.ordernest.ui.importing.ImportMessageScreen
import com.rietalgharib.ordernest.ui.importing.OrderRequestTemplateDialog
import com.rietalgharib.ordernest.importing.ImportTemplateLanguage
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.catch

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
    sharedImportState: SharedImportState,
    onClaimSharedImport: () -> Unit,
    onCompleteSharedImport: () -> Unit,
    onDiscardQueuedShare: () -> Unit,
    onReplaceWithQueuedShare: () -> Unit,
) {
    val genericError = stringResource(R.string.generic_error)
    val model: BusinessViewModel = viewModel(factory = BusinessViewModel.factory(userId, genericError))
    val context = androidx.compose.ui.platform.LocalContext.current
    val state by model.state.collectAsStateWithLifecycle()
    val inlineCustomerState by model.inlineCustomerState.collectAsStateWithLifecycle()
    val orderImportState by model.orderImportState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tourRegistry = rememberTourTargetRegistry()
    val tourSteps = remember { customerTourSteps() }
    val destinations = listOf(
        Destination(R.string.dashboard, Icons.Default.Home),
        Destination(R.string.orders, Icons.AutoMirrored.Filled.List),
        Destination(R.string.customers, Icons.Default.Person),
    )
    val validationMessages = BusinessValidationMessages(
        customerNameRequired = stringResource(R.string.customer_name_required),
        orderTitleRequired = stringResource(R.string.order_title_required),
        chooseCustomer = stringResource(R.string.choose_customer_error),
        validAmount = stringResource(R.string.valid_amount_error),
        validCurrency = stringResource(R.string.valid_currency_error),
        validPaymentAmount = stringResource(R.string.valid_payment_amount_error),
        validBusinessName = stringResource(R.string.valid_business_name_error),
        validTemplateDuration = stringResource(R.string.valid_template_duration_error),
    )
    val contactUnavailable = stringResource(R.string.contact_action_unavailable)
    var selected by remember { mutableIntStateOf(0) }
    var requestedDueFilter by remember { mutableStateOf(DueStateFilter.All) }
    var showCustomerDialog by remember { mutableStateOf(false) }
    var showOrderDialog by remember { mutableStateOf(false) }
    var showAccount by remember { mutableStateOf(false) }
    var showCatalog by remember { mutableStateOf(false) }
    var showConversations by remember { mutableStateOf(false) }
    var selectedConversation by remember { mutableStateOf<Conversation?>(null) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var selectedOrder by remember { mutableStateOf<Order?>(null) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }
    var preferredOrderCustomer by remember { mutableStateOf<Customer?>(null) }
    var deleteCustomerTarget by remember { mutableStateOf<Customer?>(null) }
    var deleteOrderTarget by remember { mutableStateOf<Order?>(null) }
    var paymentOrder by remember { mutableStateOf<Order?>(null) }
    var editingPayment by remember { mutableStateOf<Payment?>(null) }
    var deletePaymentTarget by remember { mutableStateOf<Pair<Order, Payment>?>(null) }
    var deleteTemplateTarget by remember { mutableStateOf<OrderTemplate?>(null) }
    var guidedTourStep by remember { mutableIntStateOf(initialGuidedTourStep()) }
    var showMessageImport by rememberSaveable { mutableStateOf(false) }
    var showRequestTemplate by rememberSaveable { mutableStateOf(false) }
    var requestTemplateLanguage by rememberSaveable { mutableStateOf(if (language == "ar") ImportTemplateLanguage.Arabic else ImportTemplateLanguage.English) }
    var lastImportedFingerprint by rememberSaveable { mutableStateOf<String?>(null) }
    var activeSharedImportId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeSharedText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(sharedImportState.active?.id, sharedImportState.awaitingAuthentication) {
        val incoming = sharedImportState.active
        if (incoming != null && !incoming.claimed && !sharedImportState.awaitingAuthentication && !showMessageImport) {
            activeSharedImportId = incoming.id
            activeSharedText = incoming.text
            model.resetOrderImportState()
            showMessageImport = true
            onClaimSharedImport()
        }
    }
    val customerAddedMessage = stringResource(R.string.customer_added)
    val orderAddedMessage = stringResource(R.string.order_added)
    val customerUpdatedMessage = stringResource(R.string.customer_updated)
    val customerDeletedMessage = stringResource(R.string.customer_deleted)
    val orderUpdatedMessage = stringResource(R.string.order_updated)
    val orderDeletedMessage = stringResource(R.string.order_deleted)
    val settingsUpdatedMessage = stringResource(R.string.settings_updated)
    val paymentAddedMessage = stringResource(R.string.payment_added)
    val paymentUpdatedMessage = stringResource(R.string.payment_updated)
    val paymentDeletedMessage = stringResource(R.string.payment_deleted)
    val templateSavedMessage = stringResource(R.string.template_saved)
    val templateDeletedMessage = stringResource(R.string.template_deleted)
    val catalogSavedMessage = stringResource(R.string.catalog_saved)
    val catalogDeletedMessage = stringResource(R.string.catalog_deleted)

    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); model.clearMessage() } }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = { PremiumTopBar(stringResource(destinations[selected].label), email) { showAccount = true } },
            bottomBar = { PremiumNavigationBar(destinations, selected, tourRegistry) { destination -> if (destination == 1) requestedDueFilter = DueStateFilter.All; selected = destination } },
            floatingActionButton = {
                AnimatedVisibility(selected != 0, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
                    ExtendedFloatingActionButton(
                        onClick = { if (selected == 1) { preferredOrderCustomer = null; editingOrder = null; showOrderDialog = true } else showCustomerDialog = true },
                        icon = { Icon(Icons.Default.Add, null) },
                        text = { Text(stringResource(if (selected == 1) R.string.new_order else R.string.new_customer)) },
                        shape = RoundedCornerShape(12.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = if (selected == 2) Modifier.tourTarget(tourRegistry, TourTargets.AddCustomer) else Modifier,
                    )
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                AnimatedContent(selected, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "mainNavigation") { destination ->
                    when (destination) {
                        0 -> DashboardScreen(
                            merchantDisplayName(state.settings.businessName, email), state.orders, state.customers, state.settings.currencyCode,
                            navigate = { destination -> if (destination == 1) requestedDueFilter = DueStateFilter.All; selected = destination },
                            openOverdueOrders = { requestedDueFilter = DueStateFilter.Overdue; selected = 1 },
                            onCreateFirstOrder = { editingOrder = null; preferredOrderCustomer = null; model.clearInlineCustomerState(); showOrderDialog = true },
                            onAddCustomer = { editingCustomer = null; showCustomerDialog = true },
                            onShowTour = { selected = 0; guidedTourStep = manualGuidedTourStartStep() },
                        )
                        1 -> OrdersScreen(state.orders, state.settings.currencyCode, requestedDueFilter, onImport = { activeSharedImportId = null; activeSharedText = ""; model.resetOrderImportState(); showMessageImport = true }, onTemplate = { showRequestTemplate = true }) { selectedOrder = it }
                        else -> CustomersScreen(state.customers, tourRegistry) { selectedCustomer = it }
                    }
                }
                if (state.isLoading) LinearProgressIndicator(Modifier.align(Alignment.TopCenter).fillMaxSize())
            }
        }
        if (guidedTourStep in 0..2) SpotlightTourOverlay(
            registry = tourRegistry, step = tourSteps[guidedTourStep], stepIndex = guidedTourStep, stepCount = tourSteps.size,
            onNext = { when (guidedTourStep) { 0 -> { selected = 2; guidedTourStep = 1 }; 2 -> { showCustomerDialog = true; guidedTourStep = 3 }; else -> guidedTourStep++ } },
            onBack = { guidedTourStep--; if (guidedTourStep == 0) selected = 0 },
            onSkip = { LocalePreferences.completeGuidedTour(context); guidedTourStep = -1 },
        )
    }

    if (showCustomerDialog) CustomerDialog(
        initialCustomer = editingCustomer, tourRegistry = tourRegistry, tourStep = guidedTourStep, tourSteps = tourSteps,
        onTourNext = { if (guidedTourStep == 6) { showCustomerDialog = false; LocalePreferences.completeGuidedTour(context); guidedTourStep = -1 } else guidedTourStep++ },
        onTourBack = { if (guidedTourStep == 3) { showCustomerDialog = false; guidedTourStep = 2 } else guidedTourStep-- },
        onTourSkip = { showCustomerDialog = false; LocalePreferences.completeGuidedTour(context); guidedTourStep = -1 },
        onDismiss = { showCustomerDialog = false; editingCustomer = null },
        onSave = { name, customerEmail, phone ->
            editingCustomer?.let { model.updateCustomer(it, name, customerEmail, phone, customerUpdatedMessage, validationMessages) }
                ?: model.addCustomer(name, customerEmail, phone, customerAddedMessage, validationMessages)
            showCustomerDialog = false; editingCustomer = null
            if (guidedTourStep == 6) { LocalePreferences.completeGuidedTour(context); guidedTourStep = -1 }
        },
    )
    if (showOrderDialog) OrderDialog(
        state.customers, editingOrder, preferredOrderCustomer, state.orderTemplates,
        initialMoreDetailsPreference = LocalePreferences.orderMoreDetailsExpanded(context),
        onMoreDetailsPreferenceChange = { LocalePreferences.setOrderMoreDetailsExpanded(context, it) },
        inlineCustomerState = inlineCustomerState,
        onAddInlineCustomer = { name, customerEmail, phone -> model.addCustomerInline(name, customerEmail, phone, validationMessages) },
        onClearInlineCustomerState = model::clearInlineCustomerState,
        onSaveTemplate = { template, amount, duration -> model.saveOrderTemplate(template, amount, duration, templateSavedMessage, validationMessages) },
        onDeleteTemplate = { deleteTemplateTarget = it },
        onDismiss = { showOrderDialog = false; editingOrder = null; preferredOrderCustomer = null },
    ) { title, customer, amount, notes, dueAt, initialPayment, initialMethod, initialNote ->
        val merchantName = merchantDisplayName(state.settings.businessName, email)
        editingOrder?.let { model.updateOrder(it, title, customer, amount, notes, dueAt, merchantName, orderUpdatedMessage, validationMessages) }
            ?: model.addOrder(title, customer, amount, notes, dueAt, initialPayment, initialMethod, initialNote, orderAddedMessage, validationMessages)
        showOrderDialog = false; editingOrder = null; preferredOrderCustomer = null
    }
    selectedCustomer?.let { customer -> CustomerDetailDialog(
        customer, state.orders.filter { it.customerId == customer.id }, state.settings.currencyCode,
        onOrder = { order -> selectedCustomer = null; selectedOrder = order },
        onCreateOrder = { selectedCustomer = null; editingOrder = null; preferredOrderCustomer = customer; showOrderDialog = true },
        onEdit = { selectedCustomer = null; editingCustomer = customer; showCustomerDialog = true },
        onDelete = { selectedCustomer = null; deleteCustomerTarget = customer }, onDismiss = { selectedCustomer = null },
        onActionUnavailable = { scope.launch { snackbar.showSnackbar(contactUnavailable) } },
    ) }
    selectedOrder?.let { selected ->
        val order = state.orders.firstOrNull { it.id == selected.id } ?: selected
        val paymentFlow = remember(order.id) { model.payments(order.id).catch { emit(emptyList()) } }
        val payments by paymentFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        OrderDetailDialog(
            order, state.customers.firstOrNull { it.id == order.customerId }, payments, state.settings.currencyCode, merchantDisplayName(state.settings.businessName, email),
            state.conversations.firstOrNull { it.id == order.conversationId },
            onStatus = { model.updateStatus(order, it, merchantDisplayName(state.settings.businessName, email)); selectedOrder = null },
            onAddPayment = { selectedOrder = null; paymentOrder = order; editingPayment = null },
            onEditPayment = { payment -> selectedOrder = null; paymentOrder = order; editingPayment = payment },
            onDeletePayment = { payment -> selectedOrder = null; deletePaymentTarget = order to payment },
            onEdit = { selectedOrder = null; editingOrder = order; showOrderDialog = true },
            onDelete = { selectedOrder = null; deleteOrderTarget = order },
            onEnableTracking = { onReady -> model.enableTracking(order, merchantDisplayName(state.settings.businessName, email), onReady) },
            onActionUnavailable = { scope.launch { snackbar.showSnackbar(contactUnavailable) } },
            onDismiss = { selectedOrder = null },
        )
    }
    paymentOrder?.let { order -> PaymentDialog(editingPayment, { paymentOrder = null; editingPayment = null; selectedOrder = order }) { amount, paidAt, method, note ->
        editingPayment?.let { model.updatePayment(order.id, it, amount, paidAt, method, note, paymentUpdatedMessage, validationMessages) }
            ?: model.addPayment(order.id, amount, paidAt, method, note, paymentAddedMessage, validationMessages)
        paymentOrder = null; editingPayment = null; selectedOrder = order
    } }
    deleteCustomerTarget?.let { customer -> DeleteConfirmationDialog(R.string.delete_customer, R.string.delete_customer_warning, { model.deleteCustomer(customer, customerDeletedMessage); deleteCustomerTarget = null }, { deleteCustomerTarget = null }) }
    deleteOrderTarget?.let { order -> DeleteConfirmationDialog(R.string.delete_order, R.string.delete_order_warning, { model.deleteOrder(order, orderDeletedMessage); deleteOrderTarget = null }, { deleteOrderTarget = null }) }
    deletePaymentTarget?.let { (order, payment) -> DeleteConfirmationDialog(R.string.delete_payment, R.string.delete_payment_warning, { model.deletePayment(order.id, payment, paymentDeletedMessage); deletePaymentTarget = null; selectedOrder = order }, { deletePaymentTarget = null; selectedOrder = order }) }
    deleteTemplateTarget?.let { template -> DeleteConfirmationDialog(R.string.delete_template, R.string.delete_template_warning, { model.deleteOrderTemplate(template, templateDeletedMessage); deleteTemplateTarget = null }, { deleteTemplateTarget = null }) }
    if (showAccount) AccountSheet(
        email, language, onLanguageChange, themeMode, onThemeModeChange, state.settings,
        { model.updateSettings(it, merchantDisplayName(it.businessName, email), settingsUpdatedMessage, validationMessages) },
        onCatalog = { showAccount = false; showCatalog = true },
        onConversations = { showAccount = false; showConversations = true },
        onGuidedTour = {
            showAccount = false
            selected = 0
            showCustomerDialog = false
            guidedTourStep = manualGuidedTourStartStep()
        },
        onSignOut = onSignOut,
        onDismiss = { showAccount = false },
    )
    if (showCatalog) CatalogManagementDialog(
        items = state.catalogItems,
        currencyCode = state.settings.currencyCode,
        onSave = { model.saveCatalogItem(it, catalogSavedMessage) },
        onToggle = model::setCatalogItemActive,
        onMove = model::moveCatalogItem,
        onDelete = { model.deleteCatalogItem(it, catalogDeletedMessage) },
        onDismiss = { showCatalog = false },
    )
    if (showConversations) ConversationManagementDialog(state.conversations, onOpen = { selectedConversation = it }, onDismiss = { showConversations = false })
    selectedConversation?.let { conversation ->
        val transcriptFlow = remember(conversation.id) { model.conversationMessages(conversation.id).catch { emit(emptyList()) } }
        val transcript by transcriptFlow.collectAsStateWithLifecycle(initialValue = emptyList())
        ConversationTranscriptDialog(conversation, transcript) { selectedConversation = null }
    }
    if (showMessageImport) key(activeSharedImportId ?: "manual_import") {
        ImportMessageScreen(
            customers = state.customers,
            currencyCode = state.settings.currencyCode,
            saveState = orderImportState,
            initialText = activeSharedText,
            openedFromShare = activeSharedImportId != null,
            lastImportedFingerprint = lastImportedFingerprint,
            onImportedFingerprint = { lastImportedFingerprint = it },
            onConfirm = model::confirmOrderImport,
            onResetSaveState = model::resetOrderImportState,
            onDismiss = {
                showMessageImport = false
                model.resetOrderImportState()
                if (activeSharedImportId != null) onCompleteSharedImport()
                activeSharedImportId = null
                activeSharedText = ""
            },
        )
    }
    if (showMessageImport && sharedImportState.queued != null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.new_shared_message_title)) },
            text = { Text(stringResource(R.string.new_shared_message_body)) },
            confirmButton = { Button(onClick = {
                val queued = sharedImportState.queued ?: return@Button
                activeSharedImportId = queued.id
                activeSharedText = queued.text
                model.resetOrderImportState()
                onReplaceWithQueuedShare()
                onClaimSharedImport()
            }) { Text(stringResource(R.string.replace_draft)) } },
            dismissButton = { TextButton(onClick = onDiscardQueuedShare) { Text(stringResource(R.string.keep_current_draft)) } },
        )
    }
    if (showRequestTemplate) OrderRequestTemplateDialog(
        businessName = merchantDisplayName(state.settings.businessName, email),
        language = requestTemplateLanguage,
        onLanguage = { requestTemplateLanguage = it },
        onDismiss = { showRequestTemplate = false },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun PremiumTopBar(title: String, email: String, onProfile: () -> Unit) {
    TopAppBar(
        title = { Row(verticalAlignment = Alignment.CenterVertically) { OrderNestBrandIcon(MaterialTheme.colorScheme.background.luminance() < .5f, Modifier.size(30.dp)); Spacer(Modifier.width(10.dp)); Text(title, style = MaterialTheme.typography.headlineMedium) } },
        actions = { Surface(Modifier.padding(end = 16.dp).size(44.dp).clickable(onClick = onProfile), CircleShape, MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) { Box(contentAlignment = Alignment.Center) { Text(email.firstOrNull()?.uppercase() ?: "O", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) } } },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable private fun PremiumNavigationBar(destinations: List<Destination>, selected: Int, registry: TourTargetRegistry, onSelect: (Int) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        NavigationBar(containerColor = Color.Transparent, tonalElevation = 0.dp) {
            destinations.forEachIndexed { index, destination ->
                val scale by animateFloatAsState(if (selected == index) 1f else .92f, tween(180), label = "navIconScale")
                NavigationBarItem(
                    modifier = Modifier.weight(1f).then(if (index == 2) Modifier.tourTarget(registry, TourTargets.CustomersNav) else Modifier), selected = selected == index, onClick = { onSelect(index) },
                    icon = { Icon(destination.icon, null, Modifier.size(22.dp).scale(scale)) }, label = { Text(stringResource(destination.label), style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationBarItemDefaults.colors(selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary, indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = .72f), unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant, unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant),
                )
            }
        }
    }
}
