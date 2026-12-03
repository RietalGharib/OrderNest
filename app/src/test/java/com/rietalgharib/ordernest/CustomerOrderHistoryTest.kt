package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderStatus
import com.rietalgharib.ordernest.ui.customers.customerOrderSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomerOrderHistoryTest {
    @Test fun summaryUsesCanonicalLedgerBalancesAndLifecycleCounts() {
        val summary = customerOrderSummary(listOf(
            Order(amountCents=30_000, paidCents=10_000, paymentLedgerInitialized=true, status=OrderStatus.InProgress.name),
            Order(amountCents=20_000, paidCents=20_000, paymentLedgerInitialized=true, status=OrderStatus.Completed.name),
            Order(amountCents=15_000, paidCents=0, paymentLedgerInitialized=true, status=OrderStatus.Cancelled.name),
        ))
        assertEquals(3, summary.totalOrders)
        assertEquals(1, summary.activeOrders)
        assertEquals(1, summary.completedOrders)
        assertEquals(65_000, summary.totalValueCents)
        assertEquals(20_000L, summary.outstandingBalanceCents)
    }

    @Test fun legacyOrdersDoNotFabricateOutstandingBalance() {
        assertNull(customerOrderSummary(listOf(Order(amountCents=10_000, paymentLedgerInitialized=false))).outstandingBalanceCents)
    }
}
