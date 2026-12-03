package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.data.generateTrackingToken
import com.rietalgharib.ordernest.data.trackingLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingTest {
    @Test fun tokenIsAFullUrlSafe256BitValue() {
        val token = generateTrackingToken()
        assertEquals(43, token.length)
        assertTrue(token.matches(Regex("[A-Za-z0-9_-]{43}")))
    }

    @Test fun generatedTokensAreUniqueAndLinkDoesNotExposeAnOrderId() {
        val tokens = (1..100).map { generateTrackingToken() }.toSet()
        assertEquals(100, tokens.size)
        val token = tokens.first()
        assertEquals("https://ordernest-7e2ee.web.app/track/$token", trackingLink(token))
    }
}
