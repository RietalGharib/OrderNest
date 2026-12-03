package com.rietalgharib.ordernest.data

enum class DepositType { None, Fixed, Percentage }
data class DepositRule(val type: String = DepositType.None.name, val value: Long = 0)
enum class CatalogOptionType { SingleSelect, MultiSelect, FreeText, Number, Date }
data class CatalogOptionChoice(
    val key: String = "", val englishLabel: String = "", val arabicLabel: String = "",
    val priceAdjustmentCents: Long = 0, val sortOrder: Int = 0,
)
data class CatalogOptionGroup(
    val key: String = "", val englishLabel: String = "", val arabicLabel: String = "",
    val type: String = CatalogOptionType.SingleSelect.name, val required: Boolean = false,
    val choices: List<CatalogOptionChoice> = emptyList(), val minimumSelections: Int = 0,
    val maximumSelections: Int? = null, val maximumTextLength: Int? = null,
    val requiresMerchantReview: Boolean = false, val sortOrder: Int = 0,
)
data class CatalogItem(
    val id: String = "", val active: Boolean = true,
    val englishName: String = "", val arabicName: String = "",
    val englishDescription: String = "", val arabicDescription: String = "",
    val basePriceCents: Long = 0, val currencyCode: String = "USD",
    val preparationDays: Int? = null, val minimumQuantity: Int = 1, val maximumQuantity: Int? = null,
    val depositRule: DepositRule = DepositRule(), val alwaysRequiresApproval: Boolean = false,
    val optionGroups: List<CatalogOptionGroup> = emptyList(), val sortOrder: Int = 0,
    val createdAt: Long = 0, val updatedAt: Long = 0,
)

fun CatalogItem.displayName(language: String): String =
    if (language == "ar") arabicName.ifBlank { englishName } else englishName.ifBlank { arabicName }

fun CatalogItem.validationErrors(): Set<String> = buildSet {
    if (englishName.isBlank() && arabicName.isBlank()) add("name_required")
    if (basePriceCents < 0) add("price_invalid")
    if (currencyCode.length != 3) add("currency_invalid")
    if (minimumQuantity < 1 || maximumQuantity != null && maximumQuantity < minimumQuantity) add("quantity_invalid")
    if (preparationDays != null && preparationDays !in 0..3650) add("duration_invalid")
    if (depositRule.value < 0 || depositRule.type == DepositType.Percentage.name && depositRule.value !in 0..10000) add("deposit_invalid")
    if (optionGroups.map { it.key }.filter(String::isNotBlank).distinct().size != optionGroups.count { it.key.isNotBlank() }) add("option_keys_duplicate")
    optionGroups.forEach { if (it.validationErrors().isNotEmpty()) add("option_invalid") }
}

fun CatalogOptionGroup.validationErrors(): Set<String> = buildSet {
    if (key.isBlank() || englishLabel.isBlank() && arabicLabel.isBlank()) add("identity_required")
    val optionType = CatalogOptionType.entries.firstOrNull { it.name == type } ?: run { add("type_invalid"); null }
    if (minimumSelections < 0 || maximumSelections != null && maximumSelections < minimumSelections) add("selection_limits_invalid")
    if (maximumTextLength != null && maximumTextLength !in 1..2000) add("text_limit_invalid")
    if (optionType in listOf(CatalogOptionType.SingleSelect, CatalogOptionType.MultiSelect) && choices.isEmpty()) add("choices_required")
    if (choices.any { it.key.isBlank() || it.englishLabel.isBlank() && it.arabicLabel.isBlank() }) add("choice_invalid")
    if (choices.map { it.key }.distinct().size != choices.size) add("choice_keys_duplicate")
}

fun calculateDepositCents(rule: DepositRule, totalCents: Long): Long? = runCatching {
    require(totalCents >= 0 && rule.value >= 0)
    when (DepositType.entries.firstOrNull { it.name == rule.type } ?: return null) {
        DepositType.None -> 0L
        DepositType.Fixed -> rule.value.takeIf { it <= totalCents }
        DepositType.Percentage -> {
            require(rule.value in 0..10000)
            Math.multiplyExact(totalCents, rule.value).divideAndRound(10000L).takeIf { it <= totalCents }
        }
    }
}.getOrNull()

private fun Long.divideAndRound(divisor: Long): Long = (this + divisor / 2) / divisor

fun calculateCatalogTotal(basePriceCents: Long, quantity: Int, adjustmentsCents: List<Long>): Long? = runCatching {
    require(basePriceCents >= 0 && quantity > 0)
    val unit = adjustmentsCents.fold(basePriceCents, Math::addExact)
    require(unit >= 0)
    Math.multiplyExact(unit, quantity.toLong())
}.getOrNull()

enum class ChannelType { WhatsApp, Instagram, Messenger }
enum class ConversationStatus { Automated, AwaitingCustomer, AwaitingConfirmation, NeedsMerchant, MerchantHandling, Completed, Abandoned, Failed }
enum class HandoffReason { CustomerRequestedPerson, NoCatalogMatch, UnsupportedCustomization, PricingUncertainty, AvailabilityUncertainty, PaymentProblem, UnsupportedContent, RepeatedMisunderstanding, MerchantReviewItem, SystemFailure, Other }
enum class OrderCreationSource { Manual, MessageImport, Bot }
enum class AutomationStatus { None, Automated, NeedsMerchant, MerchantHandling, Completed, Failed }
enum class PaymentIntentStatus { NotStarted, PaymentMethodSelected, PaymentLinkRequested, PaymentLinkSent, AwaitingPayment, ReceiptSubmitted, AwaitingVerification, Confirmed, Failed, Cancelled }

data class Conversation(
    val id: String = "", val channel: String = "", val externalAccountId: String = "",
    val externalCustomerId: String = "", val externalConversationId: String = "",
    val latestExternalMessageId: String = "", val botSessionId: String = "",
    val status: String = ConversationStatus.Automated.name, val handoffReason: String = "",
    val lastInboundAt: Long = 0, val lastOutboundAt: Long = 0,
    val serviceWindowExpiresAt: Long = 0, val externalOpenUrl: String = "",
    val lastMessagePreview: String = "", val messageCount: Int = 0,
    val createdAt: Long = 0, val updatedAt: Long = 0,
)
data class ConversationMessage(
    val id: String = "", val role: String = "System", val text: String = "",
    val messageType: String = "Text", val timestamp: Long = 0,
)

data class PaymentIntent(
    val id: String = "", val orderId: String = "", val status: String = PaymentIntentStatus.NotStarted.name,
    val requestedAmountCents: Long = 0, val currencyCode: String = "USD",
    val providerReference: String = "", val createdAt: Long = 0, val updatedAt: Long = 0,
)

fun validConversationTransition(from: ConversationStatus, to: ConversationStatus): Boolean = when (from) {
    ConversationStatus.Completed, ConversationStatus.Abandoned -> false
    ConversationStatus.Failed -> to == ConversationStatus.NeedsMerchant
    else -> true
}

fun validPaymentIntentTransition(from: PaymentIntentStatus, to: PaymentIntentStatus): Boolean = when (from) {
    PaymentIntentStatus.Confirmed, PaymentIntentStatus.Cancelled -> false
    PaymentIntentStatus.Failed -> to == PaymentIntentStatus.PaymentMethodSelected || to == PaymentIntentStatus.Cancelled
    PaymentIntentStatus.ReceiptSubmitted -> to in setOf(PaymentIntentStatus.AwaitingVerification, PaymentIntentStatus.Confirmed, PaymentIntentStatus.Failed, PaymentIntentStatus.Cancelled)
    else -> true
}
