package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.data.PaymentStatus
import com.rietalgharib.ordernest.ui.orders.DueState
import com.rietalgharib.ordernest.ui.orders.DueStateFilter
import com.rietalgharib.ordernest.ui.orders.OrderFilters
import com.rietalgharib.ordernest.ui.orders.OrderSort
import com.rietalgharib.ordernest.ui.orders.PaymentFilter
import com.rietalgharib.ordernest.ui.orders.classifyDueState
import com.rietalgharib.ordernest.ui.orders.presentOrders
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrderPresentationTest {
    private val zone = ZoneId.of("Africa/Cairo")
    private val now = Instant.parse("2026-08-31T12:00:00Z").toEpochMilli()

    @Test fun todayIsDueTodayInTheUsersTimezone() {
        assertEquals(DueState.DueToday, classifyDueState(order(due = "2026-08-31T03:00:00Z"), now, zone))
    }

    @Test fun yesterdayIsOverdue() {
        assertEquals(DueState.Overdue, classifyDueState(order(due = "2026-08-30T12:00:00Z"), now, zone))
    }

    @Test fun tomorrowIsUpcoming() {
        assertEquals(DueState.Upcoming, classifyDueState(order(due = "2026-09-01T03:00:00Z"), now, zone))
    }

    @Test fun completedPastDueOrderHasNoActiveDueState() {
        assertNull(classifyDueState(order(due = "2026-08-20T12:00:00Z", status = OrderStatus.Completed), now, zone))
    }

    @Test fun cancelledPastDueOrderHasNoActiveDueState() {
        assertNull(classifyDueState(order(due = "2026-08-20T12:00:00Z", status = OrderStatus.Cancelled), now, zone))
    }

    @Test fun orderWithoutDueDateHasNoActiveDueState() {
        assertNull(classifyDueState(order(dueMillis = 0L), now, zone))
    }

    @Test fun classifiesDueDatesByLocalCalendarDay() {
        assertEquals(DueState.Overdue, classifyDueState(order(due = "2026-08-29T12:00:00Z"), now, zone))
        assertEquals(DueState.DueToday, classifyDueState(order(due = "2026-08-31T03:00:00Z"), now, zone))
        assertEquals(DueState.Upcoming, classifyDueState(order(due = "2026-09-01T03:00:00Z"), now, zone))
    }

    @Test fun excludesUndatedCompletedAndCancelledOrdersFromDueLifecycle() {
        assertNull(classifyDueState(order(dueMillis = 0L), now, zone))
        assertNull(classifyDueState(order(due = "2026-08-20T12:00:00Z", status = OrderStatus.Completed), now, zone))
        assertNull(classifyDueState(order(due = "2026-08-20T12:00:00Z", status = OrderStatus.Cancelled), now, zone))
    }

    @Test fun combinesSearchAndAllFiltersWithoutMutatingSource() {
        val original = listOf(
            order(id = "a", title = "Wedding cake", due = "2026-08-29T12:00:00Z", payment = PaymentStatus.Unpaid),
            order(id = "b", title = "Wedding flowers", due = "2026-09-02T12:00:00Z", payment = PaymentStatus.Paid),
            order(id = "c", title = "Portrait", due = "2026-08-28T12:00:00Z", payment = PaymentStatus.Unpaid, status = OrderStatus.Completed),
        )
        val result = presentOrders(
            original,
            query = "wedding",
            filters = OrderFilters(OrderStatus.Pending, PaymentFilter.Unpaid, DueStateFilter.Overdue),
            sort = OrderSort.Newest,
            nowMillis = now,
            zoneId = zone,
        )
        assertEquals(listOf("a"), result.map { it.id })
        assertEquals(listOf("a", "b", "c"), original.map { it.id })
    }

    @Test fun paymentFilterUsesLedgerDerivedStatusInsteadOfCachedStatus() {
        val ledgerOrder = order(id = "ledger", amount = 100_000).copy(
            paymentLedgerInitialized = true,
            paidCents = 25_000,
            paymentStatus = PaymentStatus.Paid.name,
        )
        val result = presentOrders(listOf(ledgerOrder), "", OrderFilters(payment = PaymentFilter.PartiallyPaid), OrderSort.Newest, now, zone)
        assertEquals(listOf("ledger"), result.map { it.id })
    }

    @Test fun hasPaymentAndHasBalanceUseKnownLedgerAmountsOnly() {
        val partial = order(id = "partial", amount = 100_000).copy(paymentLedgerInitialized = true, paidCents = 25_000)
        val unpaid = order(id = "unpaid", amount = 100_000).copy(paymentLedgerInitialized = true, paidCents = 0)
        val paid = order(id = "paid", amount = 100_000).copy(paymentLedgerInitialized = true, paidCents = 100_000)
        val legacy = order(id = "legacy", amount = 100_000, payment = PaymentStatus.PartiallyPaid)
        val source = listOf(partial, unpaid, paid, legacy)
        assertEquals(listOf("paid", "partial"), presentOrders(source, "", OrderFilters(payment = PaymentFilter.HasPayment), OrderSort.Newest, now, zone).map { it.id })
        assertEquals(listOf("partial", "unpaid"), presentOrders(source, "", OrderFilters(payment = PaymentFilter.HasBalance), OrderSort.Newest, now, zone).map { it.id })
    }

    @Test fun supportsEverySortAndKeepsUndatedOrdersLastForDueSoonest() {
        val orders = listOf(
            order(id = "new-high", createdAt = 30, amount = 900, due = "2026-09-03T12:00:00Z"),
            order(id = "old-low", createdAt = 10, amount = 100, due = "2026-09-01T12:00:00Z"),
            order(id = "undated", createdAt = 20, amount = 500, dueMillis = 0L),
        )
        fun ids(sort: OrderSort) = presentOrders(orders, "", OrderFilters(), sort, now, zone).map { it.id }
        assertEquals(listOf("new-high", "undated", "old-low"), ids(OrderSort.Newest))
        assertEquals(listOf("old-low", "undated", "new-high"), ids(OrderSort.Oldest))
        assertEquals(listOf("old-low", "new-high", "undated"), ids(OrderSort.DueSoonest))
        assertEquals(listOf("new-high", "undated", "old-low"), ids(OrderSort.HighestAmount))
        assertEquals(listOf("old-low", "undated", "new-high"), ids(OrderSort.LowestAmount))
    }

    private fun order(
        id: String = "id",
        title: String = "Order",
        due: String? = null,
        dueMillis: Long = due?.let { Instant.parse(it).toEpochMilli() } ?: 0L,
        status: OrderStatus = OrderStatus.Pending,
        payment: PaymentStatus = PaymentStatus.Unpaid,
        createdAt: Long = 1L,
        amount: Long = 100L,
    ) = Order(
        id = id,
        title = title,
        customerName = "Customer",
        dueAt = dueMillis,
        status = status.name,
        paymentStatus = payment.name,
        createdAt = createdAt,
        amountCents = amount,
    )
}
