package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.Customer
import com.rietalgharib.ordernest.data.NewPayment
import com.rietalgharib.ordernest.data.PaymentMethod
import com.rietalgharib.ordernest.importing.*
import org.junit.Assert.*
import org.junit.Test

class OrderImportTest {
    private val sarah = Customer("sarah", "Sarah Hassan", "SARAH@example.com", "+20 101 234 5678")
    private val sara = Customer("sara", "Sara Hassan", "sara@example.com", "01099999999")

    @Test fun exactPhonePreselectsSingleStrongMatch() {
        val result = matchImportCustomers("", "01012345678", "", listOf(sarah, sara))
        assertEquals("sarah", result.preselectedCustomerId)
        assertFalse(result.requiresChoice)
    }

    @Test fun internationalAndLocalPhonesNormalizeToSameNumber() {
        assertEquals("sarah", matchImportCustomers("", "01012345678", "", listOf(sarah)).preselectedCustomerId)
    }

    @Test fun exactEmailIsCaseInsensitiveAndStrong() {
        val match = matchImportCustomers("", "", "sarah@EXAMPLE.com", listOf(sarah))
        assertEquals("sarah", match.preselectedCustomerId)
        assertTrue(CustomerMatchReason.Email in match.matches.single().reasons)
    }

    @Test fun nameOnlyIsSuggestionAndNeverAutoSelected() {
        val match = matchImportCustomers(" Sarah   Hassan ", "", "", listOf(sarah))
        assertNull(match.preselectedCustomerId)
        assertEquals(CustomerMatchStrength.Suggested, match.matches.single().strength)
    }

    @Test fun multipleStrongMatchesRequireExplicitChoice() {
        val duplicate = sarah.copy(id = "duplicate")
        val result = matchImportCustomers("", "01012345678", "", listOf(sarah, duplicate))
        assertTrue(result.requiresChoice)
        assertNull(result.preselectedCustomerId)
    }

    @Test fun confirmedExistingCustomerDoesNotContainReplacementContactData() {
        val command = ConfirmedOrderImport("operation", existingCustomer = sarah, orderTitle = "Cake", amountCents = 10_000)
        assertTrue(command.newCustomerName.isBlank())
        assertTrue(command.newCustomerEmail.isBlank())
        assertTrue(command.newCustomerPhone.isBlank())
        assertTrue(command.validationErrors().isEmpty())
    }

    @Test fun explicitNewCustomerAndOrderAreValid() {
        val command = ConfirmedOrderImport("operation", newCustomerName = "Mariam", newCustomerEmail = "m@example.com", orderTitle = "Cake", amountCents = 10_000)
        assertNull(command.existingCustomer)
        assertTrue(command.validationErrors().isEmpty())
    }

    @Test fun blankPaymentCreatesNoneAndPaymentCreatesExactlyOneCommand() {
        val without = ConfirmedOrderImport("one", newCustomerName = "M", orderTitle = "Cake", amountCents = 10_000)
        assertNull(without.initialPayment)
        val payment = NewPayment(2_500, 1L, PaymentMethod.Cash, "Deposit")
        val with = without.copy(operationId = "two", initialPayment = payment)
        assertEquals(2_500L, with.initialPayment?.amountCents)
        assertTrue(with.validationErrors().isEmpty())
    }

    @Test fun confirmedModelRejectsMissingAndInvalidValuesTogether() {
        val errors = ConfirmedOrderImport("", orderTitle = "", amountCents = -1, initialPayment = NewPayment(0, 1, PaymentMethod.Cash, "")).validationErrors()
        assertTrue("operation_id_required" in errors)
        assertTrue("customer_required" in errors)
        assertTrue("order_title_required" in errors)
        assertTrue("amount_invalid" in errors)
        assertTrue("payment_invalid" in errors)
    }
}
