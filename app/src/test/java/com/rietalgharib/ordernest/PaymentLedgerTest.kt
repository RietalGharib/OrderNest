package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.Payment
import com.rietalgharib.ordernest.data.PaymentStatus
import com.rietalgharib.ordernest.data.effectivePaymentStatus
import com.rietalgharib.ordernest.data.ledgerSummary
import com.rietalgharib.ordernest.data.parseMinorUnits
import com.rietalgharib.ordernest.data.paymentSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentLedgerTest {
    @Test fun zeroPaymentsIsUnpaid() {
        assertEquals(PaymentStatus.Unpaid, paymentSummary(300_000, 0).status)
        assertEquals(300_000, paymentSummary(300_000, 0).remainingCents)
    }

    @Test fun onePartialPaymentIsPartiallyPaid() {
        val summary = paymentSummary(300_000, 100_000)
        assertEquals(PaymentStatus.PartiallyPaid, summary.status)
        assertEquals(200_000, summary.remainingCents)
    }

    @Test fun multiplePaymentsAreSummedFromTransactions() {
        val order = Order(amountCents = 300_000, paymentLedgerInitialized = true)
        val payments = listOf(Payment(amountCents = 75_000), Payment(amountCents = 125_000))
        val summary = ledgerSummary(order, payments)!!
        assertEquals(200_000, summary.paidCents)
        assertEquals(100_000, summary.remainingCents)
        assertEquals(PaymentStatus.PartiallyPaid, summary.status)
    }

    @Test fun exactFullPaymentIsPaid() {
        val summary = paymentSummary(300_000, 300_000)
        assertEquals(PaymentStatus.Paid, summary.status)
        assertEquals(0, summary.remainingCents)
    }

    @Test fun paymentExceedingTotalIsPaidAndNeverHasNegativeRemaining() {
        val summary = paymentSummary(300_000, 325_000)
        assertEquals(PaymentStatus.Paid, summary.status)
        assertEquals(0, summary.remainingCents)
        assertEquals(25_000, summary.overpaidCents)
    }

    @Test fun existingOrderWithoutPaymentSubcollectionKeepsLegacyStatus() {
        val legacy = Order(amountCents = 300_000, paymentStatus = PaymentStatus.Paid.name, paymentLedgerInitialized = false)
        assertNull(ledgerSummary(legacy, emptyList()))
        assertEquals(PaymentStatus.Paid, effectivePaymentStatus(legacy, emptyList()))
    }

    @Test fun monetaryParsingUsesExactMinorUnits() {
        assertEquals(100_000L, parseMinorUnits("1000.00"))
        assertNull(parseMinorUnits("1.001"))
    }
}
