package com.rietalgharib.ordernest.ui.communication

enum class CustomerUpdateType { OrderUpdate, Ready, Completed, PaymentSummary }

data class CustomerUpdateContent(
    val greeting: String,
    val body: String,
    val trackingIntro: String,
    val trackingLink: String,
    val closing: String,
    val total: String? = null,
    val paid: String? = null,
    val remaining: String? = null,
)

fun generateCustomerUpdateMessage(content: CustomerUpdateContent): String = buildList {
    add(content.greeting.trim())
    add("")
    add(content.body.trim())
    if (content.total != null && content.paid != null && content.remaining != null) {
        add("")
        add(content.total.trim())
        add(content.paid.trim())
        add(content.remaining.trim())
    }
    if (content.trackingLink.isNotBlank()) {
        add("")
        add(content.trackingIntro.trim())
        add(content.trackingLink.trim())
    }
    add("")
    add(content.closing.trim())
}.joinToString("\n")
