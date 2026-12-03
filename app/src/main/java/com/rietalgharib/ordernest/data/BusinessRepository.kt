package com.rietalgharib.ordernest.data

import kotlinx.coroutines.flow.Flow
import com.rietalgharib.ordernest.importing.ConfirmedOrderImport
import com.rietalgharib.ordernest.importing.OrderImportResult

interface BusinessRepository {
    fun customers(): Flow<List<Customer>>
    fun orders(): Flow<List<Order>>
    fun payments(orderId: String): Flow<List<Payment>>
    fun settings(): Flow<BusinessSettings>
    fun orderTemplates(): Flow<List<OrderTemplate>>
    fun catalogItems(): Flow<List<CatalogItem>>
    fun conversations(): Flow<List<Conversation>>
    fun conversationMessages(conversationId: String): Flow<List<ConversationMessage>>
    suspend fun addCustomer(name: String, email: String, phone: String): Customer
    suspend fun updateCustomer(customerId: String, name: String, email: String, phone: String)
    suspend fun deleteCustomer(customerId: String)
    suspend fun addOrder(title: String, customer: Customer, amountCents: Long, notes: String, dueAt: Long, initialPayment: NewPayment?)
    suspend fun updateOrder(orderId: String, title: String, customer: Customer, amountCents: Long, notes: String, dueAt: Long, publicBusinessName: String)
    suspend fun updateOrderStatus(orderId: String, status: OrderStatus, publicBusinessName: String)
    suspend fun deleteOrder(orderId: String)
    suspend fun addPayment(orderId: String, payment: NewPayment)
    suspend fun updatePayment(orderId: String, paymentId: String, payment: NewPayment)
    suspend fun deletePayment(orderId: String, paymentId: String)
    suspend fun enableTracking(orderId: String, publicBusinessName: String): String
    suspend fun updateSettings(settings: BusinessSettings, publicBusinessName: String)
    suspend fun addOrderTemplate(template: OrderTemplate)
    suspend fun updateOrderTemplate(template: OrderTemplate)
    suspend fun deleteOrderTemplate(templateId: String)
    suspend fun importOrder(command: ConfirmedOrderImport): OrderImportResult
    suspend fun addCatalogItem(item: CatalogItem)
    suspend fun updateCatalogItem(item: CatalogItem)
    suspend fun deleteCatalogItem(itemId: String)
}

data class NewPayment(
    val amountCents: Long,
    val paidAt: Long,
    val paymentMethod: PaymentMethod,
    val note: String,
)
