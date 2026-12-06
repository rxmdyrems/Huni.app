package com.metrolist.music.ui.component

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomSheetPageStateTest {
    @Test
    fun detailsHandoffWaitsUntilMenuDismissalAndIsConsumedOnce() {
        val state = BottomSheetPageState()

        state.showAfterMenuDismissal { }
        assertFalse(state.isVisible)

        state.showPendingAfterMenuDismissal()
        assertTrue(state.isVisible)

        state.dismiss()
        state.showPendingAfterMenuDismissal()
        assertFalse(state.isVisible)
    }
}
