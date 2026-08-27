package com.rietalgharib.ordernest.data

data class Customer(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val createdAt: Long = 0,
)

enum class OrderStatus { Pending, InProgress, Completed }

data class Order(
    val id: String = "",
    val title: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amountCents: Long = 0,
    val notes: String = "",
    val status: String = OrderStatus.Pending.name,
    val createdAt: Long = 0,
)
