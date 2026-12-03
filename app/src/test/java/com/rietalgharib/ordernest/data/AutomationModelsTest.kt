package com.rietalgharib.ordernest.data

import org.junit.Assert.*
import org.junit.Test

class AutomationModelsTest {
    @Test fun `catalog validates bilingual fallback and quantity constraints`() {
        assertTrue(CatalogItem(arabicName = "كعكة", currencyCode = "EGP", maximumQuantity = 4).validationErrors().isEmpty())
        assertTrue("quantity_invalid" in CatalogItem(englishName = "Cake", minimumQuantity = 5, maximumQuantity = 2).validationErrors())
        assertEquals("كعكة", CatalogItem(arabicName = "كعكة").displayName("en"))
    }

    @Test fun `deposit calculations preserve integer minor units`() {
        assertEquals(0L, calculateDepositCents(DepositRule(), 300000))
        assertEquals(100000L, calculateDepositCents(DepositRule(DepositType.Fixed.name, 100000), 300000))
        assertEquals(75000L, calculateDepositCents(DepositRule(DepositType.Percentage.name, 2500), 300000))
        assertNull(calculateDepositCents(DepositRule(DepositType.Percentage.name, 10001), 300000))
    }

    @Test fun `catalog totals include adjustments and reject overflow`() {
        assertEquals(2400L, calculateCatalogTotal(1000, 2, listOf(200)))
        assertNull(calculateCatalogTotal(Long.MAX_VALUE, 2, emptyList()))
    }

    @Test fun `option groups require stable keys and choices`() {
        assertTrue(CatalogOptionGroup().validationErrors().isNotEmpty())
        assertTrue(CatalogOptionGroup(key = "size", englishLabel = "Size", choices = listOf(CatalogOptionChoice(key = "large", englishLabel = "Large"))).validationErrors().isEmpty())
    }

    @Test fun `legacy orders default to manual source`() = assertEquals(OrderCreationSource.Manual.name, Order().creationSource)

    @Test fun `terminal conversations do not restart automatically`() {
        assertFalse(validConversationTransition(ConversationStatus.Completed, ConversationStatus.Automated))
        assertTrue(validConversationTransition(ConversationStatus.Failed, ConversationStatus.NeedsMerchant))
    }

    @Test fun `payment intent is not a ledger payment`() {
        val intent = PaymentIntent(requestedAmountCents = 50000)
        assertEquals(PaymentIntentStatus.NotStarted.name, intent.status)
        assertEquals(PaymentStatus.Unpaid, paymentSummary(100000, 0).status)
        assertFalse(validPaymentIntentTransition(PaymentIntentStatus.Confirmed, PaymentIntentStatus.AwaitingPayment))
        assertTrue(validPaymentIntentTransition(PaymentIntentStatus.ReceiptSubmitted, PaymentIntentStatus.AwaitingVerification))
    }

    @Test fun `catalog mapping retains automation fields`() {
        val item = CatalogItem(englishName = "Cake", basePriceCents = 12000, currencyCode = "egp", preparationDays = 2, alwaysRequiresApproval = true)
        val data = catalogData(item, 10, 20)
        assertEquals("EGP", data["currencyCode"])
        assertEquals(12000L, data["basePriceCents"])
        assertEquals(true, data["alwaysRequiresApproval"])
    }
}
