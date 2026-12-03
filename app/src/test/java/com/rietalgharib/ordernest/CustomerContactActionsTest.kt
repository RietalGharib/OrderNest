package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.ui.components.normalizedContactEmail
import com.rietalgharib.ordernest.ui.components.normalizedContactPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomerContactActionsTest {
    @Test fun normalizesSupportedPhoneFormatting() {
        assertEquals("201234567890", normalizedContactPhone("+20 123-456-7890"))
    }

    @Test fun rejectsMalformedOrImplausiblePhoneNumbers() {
        assertNull(normalizedContactPhone("call me"))
        assertNull(normalizedContactPhone("12345"))
        assertNull(normalizedContactPhone("1234567890123456"))
    }

    @Test fun acceptsValidEmailAndRejectsMalformedEmail() {
        assertEquals("customer@example.com", normalizedContactEmail(" customer@example.com "))
        assertNull(normalizedContactEmail("customer-at-example.com"))
        assertNull(normalizedContactEmail("customer@example"))
    }
}
