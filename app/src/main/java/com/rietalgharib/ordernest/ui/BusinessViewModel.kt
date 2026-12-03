package com.rietalgharib.ordernest.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rietalgharib.ordernest.data.BusinessRepository
import com.rietalgharib.ordernest.data.BusinessSettings
import com.rietalgharib.ordernest.data.CatalogItem
import com.rietalgharib.ordernest.data.Conversation
import com.rietalgharib.ordernest.data.ConversationMessage
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.FirestoreBusinessRepository
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.OrderTemplate
import com.rietalgharib.ordernest.data.NewPayment
import com.rietalgharib.ordernest.data.Payment
import com.rietalgharib.ordernest.data.PaymentMethod
import com.rietalgharib.ordernest.data.PaymentStatus
import com.rietalgharib.ordernest.data.parseMinorUnits
import com.rietalgharib.ordernest.data.validationErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.rietalgharib.ordernest.importing.ConfirmedOrderImport
import com.rietalgharib.ordernest.importing.OrderImportResult

data class BusinessUiState(
    val customers: List<Customer> = emptyList(),
    val orders: List<Order> = emptyList(),
    val settings: BusinessSettings = BusinessSettings(),
    val orderTemplates: List<OrderTemplate> = emptyList(),
    val catalogItems: List<CatalogItem> = emptyList(),
    val conversations: List<Conversation> = emptyList(),
    val isLoading: Boolean = true,
    val message: String? = null,
)

data class BusinessValidationMessages(
    val customerNameRequired: String,
    val orderTitleRequired: String,
    val chooseCustomer: String,
    val validAmount: String,
    val validCurrency: String,
    val validPaymentAmount: String,
    val validBusinessName: String,
    val validTemplateDuration: String,
)

sealed interface InlineCustomerState {
    data object Idle : InlineCustomerState
    data object Saving : InlineCustomerState
    data class Success(val customer: Customer) : InlineCustomerState
    data class Failure(val message: String) : InlineCustomerState
}

sealed interface OrderImportSaveState {
    data object Idle : OrderImportSaveState
    data object Saving : OrderImportSaveState
    data class Success(val result: OrderImportResult) : OrderImportSaveState
    data class Failure(val message: String) : OrderImportSaveState
}

class BusinessViewModel(private val repository: BusinessRepository, private val genericErrorMessage: String) : ViewModel() {
    private val _state = MutableStateFlow(BusinessUiState())
    val state: StateFlow<BusinessUiState> = _state.asStateFlow()
    private val _inlineCustomerState = MutableStateFlow<InlineCustomerState>(InlineCustomerState.Idle)
    val inlineCustomerState: StateFlow<InlineCustomerState> = _inlineCustomerState.asStateFlow()
    private val _orderImportState = MutableStateFlow<OrderImportSaveState>(OrderImportSaveState.Idle)
    val orderImportState: StateFlow<OrderImportSaveState> = _orderImportState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.customers().catch { showError(it) }.collect { customers ->
                _state.update { it.copy(customers = customers, isLoading = false) }
            }
        }
        viewModelScope.launch {
            repository.orders().catch { showError(it) }.collect { orders ->
                _state.update { it.copy(orders = orders, isLoading = false) }
            }
        }
        viewModelScope.launch {
            repository.settings().catch { showError(it) }.collect { settings ->
                _state.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            repository.orderTemplates().catch { showError(it) }.collect { templates ->
                _state.update { it.copy(orderTemplates = templates) }
            }
        }
        viewModelScope.launch {
            repository.catalogItems().catch { showError(it) }.collect { items ->
                _state.update { it.copy(catalogItems = items) }
            }
        }
        viewModelScope.launch {
            repository.conversations().catch { showError(it) }.collect { conversations ->
                _state.update { it.copy(conversations = conversations) }
            }
        }
    }

    fun addCustomer(name: String, email: String, phone: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        require(name.isNotBlank()) { messages.customerNameRequired }
        repository.addCustomer(name, email, phone)
    }

    fun addCustomerInline(name: String, email: String, phone: String, messages: BusinessValidationMessages) {
        if (_inlineCustomerState.value == InlineCustomerState.Saving) return
        if (name.isBlank()) {
            _inlineCustomerState.value = InlineCustomerState.Failure(messages.customerNameRequired)
            return
        }
        viewModelScope.launch {
            _inlineCustomerState.value = InlineCustomerState.Saving
            _inlineCustomerState.value = runCatching { repository.addCustomer(name, email, phone) }
                .fold(
                    onSuccess = InlineCustomerState::Success,
                    onFailure = { InlineCustomerState.Failure(genericErrorMessage) },
                )
        }
    }

    fun clearInlineCustomerState() {
        if (_inlineCustomerState.value != InlineCustomerState.Saving) _inlineCustomerState.value = InlineCustomerState.Idle
    }

    fun confirmOrderImport(command: ConfirmedOrderImport) {
        if (_orderImportState.value == OrderImportSaveState.Saving || _orderImportState.value is OrderImportSaveState.Success) return
        val errors = command.validationErrors()
        if (errors.isNotEmpty()) {
            _orderImportState.value = OrderImportSaveState.Failure(genericErrorMessage)
            return
        }
        viewModelScope.launch {
            _orderImportState.value = OrderImportSaveState.Saving
            _orderImportState.value = runCatching { repository.importOrder(command) }.fold(
                onSuccess = OrderImportSaveState::Success,
                onFailure = { OrderImportSaveState.Failure(genericErrorMessage) },
            )
        }
    }

    fun resetOrderImportState() {
        if (_orderImportState.value != OrderImportSaveState.Saving) _orderImportState.value = OrderImportSaveState.Idle
    }

    fun updateCustomer(customer: Customer, name: String, email: String, phone: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        require(name.isNotBlank()) { messages.customerNameRequired }
        repository.updateCustomer(customer.id, name, email, phone)
    }

    fun deleteCustomer(customer: Customer, successMessage: String) = launchWrite(successMessage) {
        repository.deleteCustomer(customer.id)
    }

    fun payments(orderId: String) = repository.payments(orderId)

    fun addOrder(title: String, customer: Customer?, amount: String, notes: String, dueAt: Long, initialPaymentAmount: String, initialPaymentMethod: PaymentMethod, initialPaymentNote: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        require(title.isNotBlank()) { messages.orderTitleRequired }
        requireNotNull(customer) { messages.chooseCustomer }
        val cents = parseMinorUnits(amount)
        require(cents != null && cents >= 0) { messages.validAmount }
        val initialPayment = initialPaymentAmount.takeIf { it.isNotBlank() }?.let {
            val paymentCents = parseMinorUnits(it)
            require(paymentCents != null && paymentCents > 0) { messages.validPaymentAmount }
            NewPayment(paymentCents, System.currentTimeMillis(), initialPaymentMethod, initialPaymentNote)
        }
        repository.addOrder(title, customer, cents, notes, dueAt, initialPayment)
    }

    fun updateOrder(order: Order, title: String, customer: Customer?, amount: String, notes: String, dueAt: Long, publicBusinessName: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        require(title.isNotBlank()) { messages.orderTitleRequired }
        requireNotNull(customer) { messages.chooseCustomer }
        val cents = parseMinorUnits(amount)
        require(cents != null && cents >= 0) { messages.validAmount }
        repository.updateOrder(order.id, title, customer, cents, notes, dueAt, publicBusinessName)
    }

    fun updateStatus(order: Order, status: OrderStatus, publicBusinessName: String) = launchWrite {
        repository.updateOrderStatus(order.id, status, publicBusinessName)
    }

    fun deleteOrder(order: Order, successMessage: String) = launchWrite(successMessage) {
        repository.deleteOrder(order.id)
    }

    fun addPayment(orderId: String, amount: String, paidAt: Long, method: PaymentMethod, note: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        val cents = parseMinorUnits(amount)
        require(cents != null && cents > 0) { messages.validPaymentAmount }
        repository.addPayment(orderId, NewPayment(cents, paidAt, method, note))
    }

    fun updatePayment(orderId: String, payment: Payment, amount: String, paidAt: Long, method: PaymentMethod, note: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        val cents = parseMinorUnits(amount)
        require(cents != null && cents > 0) { messages.validPaymentAmount }
        repository.updatePayment(orderId, payment.id, NewPayment(cents, paidAt, method, note))
    }

    fun deletePayment(orderId: String, payment: Payment, successMessage: String) = launchWrite(successMessage) {
        repository.deletePayment(orderId, payment.id)
    }

    fun updateSettings(settings: BusinessSettings, publicBusinessName: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        val businessName = settings.businessName.trim()
        val currencyCode = settings.currencyCode.trim().uppercase()
        require(businessName.length <= 120) { messages.validBusinessName }
        require(currencyCode.length == 3) { messages.validCurrency }
        repository.updateSettings(BusinessSettings(businessName, currencyCode), publicBusinessName)
    }

    fun enableTracking(order: Order, publicBusinessName: String, onReady: (String) -> Unit) = viewModelScope.launch {
        runCatching { repository.enableTracking(order.id, publicBusinessName) }
            .onSuccess(onReady)
            .onFailure(::showError)
    }

    fun saveOrderTemplate(template: OrderTemplate, amount: String, durationDays: String, successMessage: String, messages: BusinessValidationMessages) = launchWrite(successMessage) {
        require(template.title.isNotBlank()) { messages.orderTitleRequired }
        val amountCents = amount.takeIf(String::isNotBlank)?.let {
            parseMinorUnits(it)?.takeIf { cents -> cents >= 0 } ?: throw IllegalArgumentException(messages.validAmount)
        }
        val duration = durationDays.takeIf(String::isNotBlank)?.toIntOrNull()
        require(durationDays.isBlank() || duration != null && duration in 0..3650) { messages.validTemplateDuration }
        val normalized = template.copy(
            title = template.title.trim(), defaultNotes = template.defaultNotes.trim(),
            defaultAmountCents = amountCents, defaultDurationDays = duration,
        )
        if (normalized.id.isBlank()) repository.addOrderTemplate(normalized) else repository.updateOrderTemplate(normalized)
    }

    fun deleteOrderTemplate(template: OrderTemplate, successMessage: String) = launchWrite(successMessage) {
        repository.deleteOrderTemplate(template.id)
    }

    fun saveCatalogItem(item: CatalogItem, successMessage: String) = launchWrite(successMessage) {
        require(item.validationErrors().isEmpty())
        if (item.id.isBlank()) repository.addCatalogItem(item) else repository.updateCatalogItem(item)
    }

    fun setCatalogItemActive(item: CatalogItem, active: Boolean) = launchWrite {
        repository.updateCatalogItem(item.copy(active = active))
    }

    fun deleteCatalogItem(item: CatalogItem, successMessage: String) = launchWrite(successMessage) {
        repository.deleteCatalogItem(item.id)
    }

    fun conversationMessages(conversationId: String): Flow<List<ConversationMessage>> = repository.conversationMessages(conversationId)

    fun moveCatalogItem(item: CatalogItem, direction: Int) = launchWrite {
        val ordered = _state.value.catalogItems.sortedBy { it.sortOrder }
        val from = ordered.indexOfFirst { it.id == item.id }
        val to = (from + direction).coerceIn(0, ordered.lastIndex)
        if (from >= 0 && from != to) {
            val other = ordered[to]
            repository.updateCatalogItem(item.copy(sortOrder = other.sortOrder))
            repository.updateCatalogItem(other.copy(sortOrder = item.sortOrder))
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun launchWrite(successMessage: String? = null, action: suspend () -> Unit) = viewModelScope.launch {
        runCatching { action() }
            .onSuccess { successMessage?.let { message -> _state.update { it.copy(message = message) } } }
            .onFailure(::showError)
    }

    private fun showError(error: Throwable) {
        _state.update { it.copy(isLoading = false, message = error.localizedMessage ?: genericErrorMessage) }
    }

    companion object {
        fun factory(userId: String, genericErrorMessage: String): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                BusinessViewModel(FirestoreBusinessRepository(userId), genericErrorMessage) as T
        }
    }
}
