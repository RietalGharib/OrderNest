package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.ui.merchantDisplayName
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class MerchantIdentityTest {
    @Test fun configuredBusinessNameIsPreferredAndTrimmed() {
        assertEquals("Rietal Studio", merchantDisplayName("  Rietal Studio  ", "owner@example.com", Locale.ENGLISH))
    }

    @Test fun blankBusinessNameFallsBackToCapitalizedEmailPrefix() {
        assertEquals("Rietal", merchantDisplayName("   ", "rietal@example.com", Locale.ENGLISH))
    }
}
