package com.rietalgharib.ordernest.ui

import java.util.Locale

fun merchantDisplayName(businessName: String, email: String, locale: Locale = Locale.getDefault()): String {
    val configuredName = businessName.trim()
    if (configuredName.isNotEmpty()) return configuredName
    return email.substringBefore('@').trim().replaceFirstChar { character ->
        if (character.isLowerCase()) character.titlecase(locale) else character.toString()
    }
}
