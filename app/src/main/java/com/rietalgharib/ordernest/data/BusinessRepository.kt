package com.rietalgharib.ordernest.data

import kotlinx.coroutines.flow.Flow

interface BusinessRepository {
    fun customers(): Flow<List<Customer>>
    fun orders(): Flow<List<Order>>
    suspend fun addCustomer(name: String, email: String, phone: String)
    suspend fun addOrder(title: String, customer: Customer, amountCents: Long, notes: String)
    suspend fun updateOrderStatus(orderId: String, status: OrderStatus)
}
