package com.rietalgharib.ordernest.data

import java.math.BigDecimal
import java.math.RoundingMode

data class Customer(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val createdAt: Long = 0,
)

enum class OrderStatus { Pending, Confirmed, InProgress, Ready, Completed, Cancelled }
enum class PaymentStatus { Unpaid, PartiallyPaid, Paid }
enum class PaymentMethod { Cash, BankTransfer, InstaPay, DigitalWallet, Other }

data class Payment(
    val id: String = "",
    val amountCents: Long = 0,
    val paidAt: Long = 0,
    val paymentMethod: String = PaymentMethod.Cash.name,
    val note: String = "",
)

data class PaymentSummary(
    val paidCents: Long,
    val remainingCents: Long,
    val overpaidCents: Long,
    val status: PaymentStatus,
)

fun paymentSummary(totalCents: Long, paidCents: Long): PaymentSummary {
    val safeTotal = totalCents.coerceAtLeast(0L)
    val safePaid = paidCents.coerceAtLeast(0L)
    return PaymentSummary(
        paidCents = safePaid,
        remainingCents = (safeTotal - safePaid).coerceAtLeast(0L),
        overpaidCents = (safePaid - safeTotal).coerceAtLeast(0L),
        status = when {
            safePaid == 0L -> PaymentStatus.Unpaid
            safePaid < safeTotal -> PaymentStatus.PartiallyPaid
            else -> PaymentStatus.Paid
        },
    )
}

fun parseMinorUnits(value: String): Long? = runCatching {
    BigDecimal(value.trim()).setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact()
}.getOrNull()

fun ledgerSummary(order: Order, payments: List<Payment>): PaymentSummary? =
    if (order.paymentLedgerInitialized) paymentSummary(order.amountCents, payments.sumOf { it.amountCents }) else null

fun effectivePaymentStatus(order: Order, payments: List<Payment>): PaymentStatus =
    ledgerSummary(order, payments)?.status
        ?: PaymentStatus.entries.firstOrNull { it.name == order.paymentStatus }
        ?: PaymentStatus.Unpaid

fun effectivePaymentStatus(order: Order): PaymentStatus =
    if (order.paymentLedgerInitialized) paymentSummary(order.amountCents, order.paidCents).status
    else PaymentStatus.entries.firstOrNull { it.name == order.paymentStatus } ?: PaymentStatus.Unpaid

data class BusinessSettings(
    val businessName: String = "",
    val currencyCode: String = "USD",
)

data class OrderTemplate(
    val id: String = "",
    val title: String = "",
    val defaultNotes: String = "",
    val defaultAmountCents: Long? = null,
    val defaultDurationDays: Int? = null,
    val createdAt: Long = 0,
)

data class Order(
    val id: String = "",
    val title: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val amountCents: Long = 0,
    val notes: String = "",
    val trackingUrl: String = "",
    val trackingToken: String = "",
    val status: String = OrderStatus.Pending.name,
    val paymentStatus: String = PaymentStatus.Unpaid.name,
    val paidCents: Long = 0,
    val paymentLedgerInitialized: Boolean = false,
    val dueAt: Long = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val creationSource: String = OrderCreationSource.Manual.name,
    val sourceChannel: String = "",
    val conversationId: String = "",
    val botSessionId: String = "",
    val externalConfirmationMessageId: String = "",
    val automationStatus: String = AutomationStatus.None.name,
    val handoffReason: String = "",
)
