package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.Order
import com.rietalgharib.ordernest.data.OrderTemplate
import com.rietalgharib.ordernest.ui.orders.OrderFormError
import com.rietalgharib.ordernest.ui.orders.initialMoreDetailsExpanded
import com.rietalgharib.ordernest.ui.orders.showInitialPaymentDetails
import com.rietalgharib.ordernest.ui.orders.templateRequiresMoreDetails
import com.rietalgharib.ordernest.ui.orders.validateOrderForm
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderFormPresentationTest {
    @Test fun firstTimeUserStartsCollapsed() {
        assertFalse(initialMoreDetailsExpanded(false, null))
    }

    @Test fun savedPreferenceIsRestoredForBasicOrders() {
        assertTrue(initialMoreDetailsExpanded(true, Order()))
        assertFalse(initialMoreDetailsExpanded(false, Order()))
    }

    @Test fun editingExistingOptionalDataForcesExpansion() {
        assertTrue(initialMoreDetailsExpanded(false, Order(notes = "Keep this")))
        assertTrue(initialMoreDetailsExpanded(false, Order(dueAt = 1L)))
    }

    @Test fun detailedTemplateExpandsButBasicTemplateDoesNot() {
        assertTrue(templateRequiresMoreDetails(OrderTemplate(defaultNotes = "Details")))
        assertTrue(templateRequiresMoreDetails(OrderTemplate(defaultDurationDays = 0)))
        assertFalse(templateRequiresMoreDetails(OrderTemplate(title = "Basic", defaultAmountCents = 100L)))
    }

    @Test fun paymentControlsOnlyAppearForNonblankAmount() {
        assertFalse(showInitialPaymentDetails(""))
        assertFalse(showInitialPaymentDetails("   "))
        assertTrue(showInitialPaymentDetails("10.00"))
    }

    @Test fun blankInitialPaymentCreatesNoPaymentValidationError() {
        val errors = validateOrderForm("Cake", "customer", "10.00", "")
        assertFalse(OrderFormError.InvalidInitialPayment in errors)
    }

    @Test fun exactMinorUnitValidationRejectsExcessPrecision() {
        val errors = validateOrderForm("Cake", "customer", "10.001", "0.001")
        assertTrue(OrderFormError.InvalidAmount in errors)
        assertTrue(OrderFormError.InvalidInitialPayment in errors)
    }

    @Test fun requiredFieldsAreValidatedTogether() {
        val errors = validateOrderForm("", null, "", "")
        assertTrue(OrderFormError.TitleRequired in errors)
        assertTrue(OrderFormError.CustomerRequired in errors)
        assertTrue(OrderFormError.InvalidAmount in errors)
    }
}
