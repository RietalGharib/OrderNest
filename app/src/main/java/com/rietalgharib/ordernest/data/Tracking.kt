package com.rietalgharib.ordernest.data

import java.security.SecureRandom
import java.util.Base64

private const val TRACKING_BASE_URL = "https://ordernest-7e2ee.web.app/track/"

fun generateTrackingToken(random: SecureRandom = SecureRandom()): String {
    val bytes = ByteArray(32)
    random.nextBytes(bytes)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
}

fun trackingLink(token: String): String = TRACKING_BASE_URL + token

data class PublicTrackingProjection(
    val businessName: String,
    val orderTitle: String,
    val status: String,
    val dueAt: Long,
    val updatedAt: Long,
)
