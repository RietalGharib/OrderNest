package com.rietalgharib.ordernest

import com.rietalgharib.ordernest.ui.LaunchDestination
import com.rietalgharib.ordernest.ui.initialGuidedTourStep
import com.rietalgharib.ordernest.ui.launchDestination
import com.rietalgharib.ordernest.ui.manualGuidedTourStartStep
import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchExperienceTest {
    @Test fun newInstallationShowsFirstRunSplashThenOnboarding() {
        assertEquals(LaunchDestination.FirstRunSplash, launchDestination(false, false, false))
        assertEquals(LaunchDestination.Onboarding, launchDestination(false, true, false))
    }

    @Test fun completingOrSkippingOnboardingRoutesToAuthenticationWhenSignedOut() {
        assertEquals(LaunchDestination.Authentication, launchDestination(true, true, false))
    }

    @Test fun completedOnboardingNeverReturnsAutomatically() {
        assertEquals(LaunchDestination.Authentication, launchDestination(true, false, false))
    }

    @Test fun returningAuthenticatedUserGoesStraightToApplication() {
        assertEquals(LaunchDestination.MainApplication, launchDestination(true, true, true))
    }

    @Test fun tourIsNeverAutomaticAndCanAlwaysBeStartedManually() {
        assertEquals(-1, initialGuidedTourStep())
        assertEquals(0, manualGuidedTourStartStep())
    }
}
