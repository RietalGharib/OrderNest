package com.rietalgharib.ordernest.ui.orders

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.PaymentStatus
import com.rietalgharib.ordernest.data.effectivePaymentStatus
import com.rietalgharib.ordernest.data.paymentSummary
import java.time.Instant
import java.time.ZoneId

enum class DueState { Overdue, DueToday, Upcoming }

enum class DueStateFilter { All, Overdue, DueToday, Upcoming, NoDueDate }

enum class OrderSort { Newest, Oldest, DueSoonest, HighestAmount, LowestAmount }

enum class PaymentFilter { All, Unpaid, PartiallyPaid, Paid, HasPayment, HasBalance }

data class OrderFilters(
    val status: OrderStatus? = null,
    val payment: PaymentFilter = PaymentFilter.All,
    val dueState: DueStateFilter = DueStateFilter.All,
)

fun classifyDueState(
    order: Order,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): DueState? {
    if (order.dueAt <= 0L || order.status == OrderStatus.Completed.name || order.status == OrderStatus.Cancelled.name) return null
    val dueDate = Instant.ofEpochMilli(order.dueAt).atZone(zoneId).toLocalDate()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    return when {
        dueDate.isBefore(today) -> DueState.Overdue
        dueDate == today -> DueState.DueToday
        else -> DueState.Upcoming
    }
}

fun presentOrders(
    source: List<Order>,
    query: String,
    filters: OrderFilters,
    sort: OrderSort,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<Order> {
    val normalizedQuery = query.trim()
    val filtered = source.asSequence()
        .filter { order ->
            normalizedQuery.isEmpty() || order.title.contains(normalizedQuery, ignoreCase = true) ||
                order.customerName.contains(normalizedQuery, ignoreCase = true)
        }
        .filter { order -> filters.status == null || order.status == filters.status.name }
        .filter { order ->
            when (filters.payment) {
                PaymentFilter.All -> true
                PaymentFilter.Unpaid -> effectivePaymentStatus(order) == PaymentStatus.Unpaid
                PaymentFilter.PartiallyPaid -> effectivePaymentStatus(order) == PaymentStatus.PartiallyPaid
                PaymentFilter.Paid -> effectivePaymentStatus(order) == PaymentStatus.Paid
                PaymentFilter.HasPayment -> order.paymentLedgerInitialized && order.paidCents > 0L
                PaymentFilter.HasBalance -> order.paymentLedgerInitialized && paymentSummary(order.amountCents, order.paidCents).remainingCents > 0L
            }
        }
        .filter { order ->
            when (filters.dueState) {
                DueStateFilter.All -> true
                DueStateFilter.NoDueDate -> order.dueAt <= 0L
                DueStateFilter.Overdue -> classifyDueState(order, nowMillis, zoneId) == DueState.Overdue
                DueStateFilter.DueToday -> classifyDueState(order, nowMillis, zoneId) == DueState.DueToday
                DueStateFilter.Upcoming -> classifyDueState(order, nowMillis, zoneId) == DueState.Upcoming
            }
        }
        .toList()

    return when (sort) {
        OrderSort.Newest -> filtered.sortedWith(compareByDescending<Order> { it.createdAt }.thenBy { it.id })
        OrderSort.Oldest -> filtered.sortedWith(compareBy<Order> { it.createdAt }.thenBy { it.id })
        OrderSort.DueSoonest -> filtered.sortedWith(
            compareBy<Order> { it.dueAt <= 0L }
                .thenBy { if (it.dueAt <= 0L) Long.MAX_VALUE else it.dueAt }
                .thenByDescending { it.createdAt },
        )
        OrderSort.HighestAmount -> filtered.sortedWith(compareByDescending<Order> { it.amountCents }.thenByDescending { it.createdAt })
        OrderSort.LowestAmount -> filtered.sortedWith(compareBy<Order> { it.amountCents }.thenByDescending { it.createdAt })
    }
}
