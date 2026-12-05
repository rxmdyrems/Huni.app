package com.metrolist.music.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingPrimaryButtonLabelTest {
    @Test
    fun avatarStepUsesNextAndFinalStepUsesCompletionLabel() {
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 2))
        assertEquals("Enjoy Huni", onboardingPrimaryButtonLabel(page = 3))
    }

    @Test
    fun earlierStepsUseNext() {
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 0))
        assertEquals("Next", onboardingPrimaryButtonLabel(page = 1))
    }
}
