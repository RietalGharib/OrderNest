package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.storedCustomer
import org.junit.Assert.assertEquals
import org.junit.Test

class StoredCustomerTest {
    @Test fun authoritativeDocumentIdIsReturnedWithoutIdentityGuessing() {
        val customer = storedCustomer("firestore-document-42", " Sarah ", " s@example.com ", " 0100 ", 123L)
        assertEquals("firestore-document-42", customer.id)
        assertEquals("Sarah", customer.name)
        assertEquals("s@example.com", customer.email)
        assertEquals("0100", customer.phone)
        assertEquals(123L, customer.createdAt)
    }

    @Test fun sameNamesRemainDistinctByAuthoritativeId() {
        val first = storedCustomer("id-one", "Sarah", "", "", 1L)
        val second = storedCustomer("id-two", "Sarah", "", "", 2L)
        assertEquals("id-one", first.id)
        assertEquals("id-two", second.id)
    }
}
