package com.rietalgharib.ordernest.ui.orders

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderTemplate
import com.rietalgharib.ordernest.data.parseMinorUnits

enum class OrderFormError { TitleRequired, CustomerRequired, InvalidAmount, InvalidInitialPayment }

fun initialMoreDetailsExpanded(savedPreference: Boolean, order: Order?): Boolean =
    savedPreference || order?.let { it.notes.isNotBlank() || it.dueAt > 0 } == true

fun templateRequiresMoreDetails(template: OrderTemplate): Boolean =
    template.defaultNotes.isNotBlank() || template.defaultDurationDays != null

fun showInitialPaymentDetails(paymentAmount: String): Boolean = paymentAmount.isNotBlank()

fun validateOrderForm(title: String, customerId: String?, amount: String, initialPayment: String): Set<OrderFormError> = buildSet {
    if (title.isBlank()) add(OrderFormError.TitleRequired)
    if (customerId.isNullOrBlank()) add(OrderFormError.CustomerRequired)
    if (parseMinorUnits(amount)?.let { it >= 0 } != true) add(OrderFormError.InvalidAmount)
    if (initialPayment.isNotBlank() && parseMinorUnits(initialPayment)?.let { it > 0 } != true) add(OrderFormError.InvalidInitialPayment)
}
