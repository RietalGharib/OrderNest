package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.ui.communication.CustomerUpdateContent
import com.rietalgharib.ordernest.ui.communication.generateCustomerUpdateMessage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomerUpdateMessageTest {
    @Test fun statusUpdateExcludesFinancialInformation() {
        val message = generateCustomerUpdateMessage(CustomerUpdateContent(
            greeting = "Hello Sarah,", body = "Your Wedding Cake order is now ready.",
            trackingIntro = "Track your order:", trackingLink = "https://example.test/track/token",
            closing = "Thank you!\nOrderNest",
        ))
        assertTrue(message.contains("now ready"))
        assertTrue(message.contains("/track/token"))
        assertFalse(message.contains("Total:"))
        assertFalse(message.contains("Paid:"))
        assertFalse(message.contains("Remaining:"))
    }

    @Test fun paymentSummaryContainsTotalsButNotPaymentHistory() {
        val message = generateCustomerUpdateMessage(CustomerUpdateContent(
            greeting = "Hello Sarah,", body = "Here is the payment summary for Wedding Cake.",
            trackingIntro = "Track your order:", trackingLink = "https://example.test/track/token",
            closing = "Thank you!\nOrderNest", total = "Total: 3,000 EGP",
            paid = "Paid: 1,000 EGP", remaining = "Remaining: 2,000 EGP",
        ))
        assertTrue(message.contains("Total: 3,000 EGP"))
        assertTrue(message.contains("Paid: 1,000 EGP"))
        assertTrue(message.contains("Remaining: 2,000 EGP"))
        assertFalse(message.contains("Cash"))
        assertFalse(message.contains("InstaPay"))
    }
}
