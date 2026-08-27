package com.rietalgharib.ordernest

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectSmokeTest {
    @Test
    fun integerMinorUnitsPreserveExactTotals() {
        val itemPriceInPiastres = 19_999L
        val quantity = 3
        val deliveryFeeInPiastres = 2_500L

        assertEquals(62_497L, itemPriceInPiastres * quantity + deliveryFeeInPiastres)
    }
}
