package com.rietalgharib.ordernest.importing

import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.NewPayment
import java.util.Locale

enum class CustomerMatchStrength { Strong, Suggested }
enum class CustomerMatchReason { Phone, Email, NameAndContact, NameOnly }

data class CustomerMatch(
    val customer: Customer,
    val strength: CustomerMatchStrength,
    val reasons: Set<CustomerMatchReason>,
)

data class CustomerMatchResult(
    val matches: List<CustomerMatch>,
    val preselectedCustomerId: String? = null,
) {
    val requiresChoice: Boolean get() = matches.count { it.strength == CustomerMatchStrength.Strong } > 1
}

fun matchImportCustomers(name: String, phone: String, email: String, customers: List<Customer>): CustomerMatchResult {
    val importedName = normalizeName(name)
    val importedPhone = normalizePhone(phone)
    val importedEmail = email.trim().lowercase(Locale.ROOT)
    val matches = customers.mapNotNull { customer ->
        val phoneMatch = importedPhone.isNotBlank() && phonesEquivalent(importedPhone, normalizePhone(customer.phone))
        val emailMatch = importedEmail.isNotBlank() && importedEmail == customer.email.trim().lowercase(Locale.ROOT)
        val nameMatch = importedName.isNotBlank() && importedName == normalizeName(customer.name)
        val reasons = buildSet {
            if (phoneMatch) add(CustomerMatchReason.Phone)
            if (emailMatch) add(CustomerMatchReason.Email)
            if (nameMatch && (phoneMatch || emailMatch)) add(CustomerMatchReason.NameAndContact)
            else if (nameMatch) add(CustomerMatchReason.NameOnly)
        }
        if (reasons.isEmpty()) null else CustomerMatch(customer, if (phoneMatch || emailMatch) CustomerMatchStrength.Strong else CustomerMatchStrength.Suggested, reasons)
    }.sortedByDescending { it.strength == CustomerMatchStrength.Strong }
    val strong = matches.filter { it.strength == CustomerMatchStrength.Strong }
    return CustomerMatchResult(matches, strong.singleOrNull()?.customer?.id)
}

private fun normalizeName(value: String): String = value.trim().lowercase(Locale.ROOT).replace(Regex("\\s+"), " ")
private fun normalizePhone(value: String): String = value.mapNotNull {
    when (it) { in '0'..'9' -> it; in '٠'..'٩' -> '0' + (it - '٠'); in '۰'..'۹' -> '0' + (it - '۰'); else -> null }
}.joinToString("")

private fun phonesEquivalent(left: String, right: String): Boolean {
    if (left.isBlank() || right.isBlank()) return false
    if (left == right) return true
    fun localTail(value: String): String = value.takeLast(10)
    return left.length >= 10 && right.length >= 10 && localTail(left) == localTail(right)
}

data class ConfirmedOrderImport(
    val operationId: String,
    val existingCustomer: Customer? = null,
    val newCustomerName: String = "",
    val newCustomerEmail: String = "",
    val newCustomerPhone: String = "",
    val orderTitle: String,
    val amountCents: Long,
    val notes: String = "",
    val dueAt: Long = 0,
    val initialPayment: NewPayment? = null,
) {
    fun validationErrors(): Set<String> = buildSet {
        if (operationId.isBlank()) add("operation_id_required")
        if (existingCustomer == null && newCustomerName.isBlank()) add("customer_required")
        if (existingCustomer != null && existingCustomer.id.isBlank()) add("existing_customer_invalid")
        if (orderTitle.isBlank()) add("order_title_required")
        if (amountCents < 0) add("amount_invalid")
        if (initialPayment != null && initialPayment.amountCents <= 0) add("payment_invalid")
        if (newCustomerName.length > 120 || newCustomerEmail.length > 254 || newCustomerPhone.length > 40) add("customer_field_too_long")
        if (orderTitle.length > 160 || notes.length > 2_000) add("order_field_too_long")
    }
}

data class OrderImportResult(
    val customerId: String,
    val orderId: String,
    val paymentId: String? = null,
    val createdCustomer: Boolean,
)
