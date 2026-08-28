package com.rietalgharib.ordernest

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocalePreferences {
    private const val PreferencesName = "ordernest_preferences"
    private const val LanguageKey = "language"
    private const val OnboardingKey = "onboarding_complete"

    fun language(context: Context): String = context
        .getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)
        .getString(LanguageKey, "en") ?: "en"

    fun setLanguage(context: Context, language: String) {
        context.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)
            .edit().putString(LanguageKey, language).apply()
    }

    fun isOnboardingComplete(context: Context): Boolean = context
        .getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)
        .getBoolean(OnboardingKey, false)

    fun completeOnboarding(context: Context) {
        context.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)
            .edit().putBoolean(OnboardingKey, true).apply()
    }

    fun localizedContext(context: Context): Context {
        val locale = Locale.forLanguageTag(language(context))
        Locale.setDefault(locale)
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }
}
