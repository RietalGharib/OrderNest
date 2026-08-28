package com.rietalgharib.ordernest.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rietalgharib.ordernest.data.BusinessRepository
import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.FirestoreBusinessRepository
import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class BusinessUiState(
    val customers: List<Customer> = emptyList(),
    val orders: List<Order> = emptyList(),
    val isLoading: Boolean = true,
    val message: String? = null,
)

class BusinessViewModel(private val repository: BusinessRepository) : ViewModel() {
    private val _state = MutableStateFlow(BusinessUiState())
    val state: StateFlow<BusinessUiState> = _state.asStateFlow()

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
    }

    fun addCustomer(name: String, email: String, phone: String, successMessage: String) = launchWrite(successMessage) {
        require(name.isNotBlank()) { "Customer name is required." }
        repository.addCustomer(name, email, phone)
    }

    fun addOrder(title: String, customer: Customer?, amount: String, notes: String, successMessage: String) = launchWrite(successMessage) {
        require(title.isNotBlank()) { "Order title is required." }
        requireNotNull(customer) { "Choose a customer first." }
        val cents = (amount.toDoubleOrNull()?.times(100))?.roundToLong()
        require(cents != null && cents >= 0) { "Enter a valid amount." }
        repository.addOrder(title, customer, cents, notes)
    }

    fun advanceStatus(order: Order) = launchWrite {
        val current = OrderStatus.entries.firstOrNull { it.name == order.status } ?: OrderStatus.Pending
        val next = when (current) {
            OrderStatus.Pending -> OrderStatus.InProgress
            OrderStatus.InProgress -> OrderStatus.Completed
            OrderStatus.Completed -> OrderStatus.Pending
        }
        repository.updateOrderStatus(order.id, next)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun launchWrite(successMessage: String? = null, action: suspend () -> Unit) = viewModelScope.launch {
        runCatching { action() }
            .onSuccess { successMessage?.let { message -> _state.update { it.copy(message = message) } } }
            .onFailure(::showError)
    }

    private fun showError(error: Throwable) {
        _state.update { it.copy(isLoading = false, message = error.localizedMessage ?: "Something went wrong.") }
    }

    companion object {
        fun factory(userId: String): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                BusinessViewModel(FirestoreBusinessRepository(userId)) as T
        }
    }
}
