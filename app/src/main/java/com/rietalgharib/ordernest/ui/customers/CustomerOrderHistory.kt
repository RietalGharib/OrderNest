package com.rietalgharib.ordernest.ui.customers

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.paymentSummary

data class CustomerOrderSummary(
    val totalOrders: Int,
    val activeOrders: Int,
    val completedOrders: Int,
    val totalValueCents: Long,
    val outstandingBalanceCents: Long?,
)

fun customerOrderSummary(orders: List<Order>): CustomerOrderSummary {
    val balanceOrders = orders.filter { it.status != OrderStatus.Cancelled.name }
    return CustomerOrderSummary(
        totalOrders = orders.size,
        activeOrders = orders.count { it.status != OrderStatus.Completed.name && it.status != OrderStatus.Cancelled.name },
        completedOrders = orders.count { it.status == OrderStatus.Completed.name },
        totalValueCents = orders.sumOf { it.amountCents },
        outstandingBalanceCents = balanceOrders.takeIf { it.isNotEmpty() && it.all(Order::paymentLedgerInitialized) }
            ?.sumOf { paymentSummary(it.amountCents, it.paidCents).remainingCents },
    )
}
