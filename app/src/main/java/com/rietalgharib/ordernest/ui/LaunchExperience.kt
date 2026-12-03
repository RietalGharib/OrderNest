package com.rietalgharib.ordernest.ui

enum class LaunchDestination { FirstRunSplash, Onboarding, Authentication, MainApplication }

fun launchDestination(onboardingComplete: Boolean, firstRunSplashComplete: Boolean, authenticated: Boolean): LaunchDestination = when {
    !onboardingComplete && !firstRunSplashComplete -> LaunchDestination.FirstRunSplash
    !onboardingComplete -> LaunchDestination.Onboarding
    authenticated -> LaunchDestination.MainApplication
    else -> LaunchDestination.Authentication
}

fun initialGuidedTourStep(): Int = -1
fun manualGuidedTourStartStep(): Int = 0
