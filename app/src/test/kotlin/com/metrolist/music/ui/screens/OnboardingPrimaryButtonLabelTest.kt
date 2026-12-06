package com.metrolist.music.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingPrimaryButtonLabelTest {
    @Test
    fun intermediateStepsUseNextAndFinalStepUsesCompletionLabel() {
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 3))
        assertEquals("Enjoy Huni", onboardingPrimaryButtonLabel(page = 4))
    }

    @Test
    fun earlierStepsUseNext() {
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 0))
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 1))
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 2))
    }
}
