package com.nassian.cloudrelay

import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.domain.SessionState
import com.nassian.cloudrelay.domain.StreamSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionStateTest {
    private val landscape = Pixels(
        width = 2340,
        height = 1080,
    )
    private val state = SessionState().displayChanged(
        size = landscape,
    ).sessionStarted()

    @Test fun requiresDecoderEvidence() {
        assertFalse(
            state.native,
        )
        assertFalse(
            state.copy(
                sample = StreamSample(
                    received = Pixels(
                        width = 1920,
                        height = 1080,
                    ),
                    fps = 60.0,
                ),
            ).native,
        )
        assertTrue(
            state.copy(
                sample = StreamSample(
                    received = landscape,
                    fps = 60.0,
                ),
            ).native,
        )
    }

    @Test fun displayChangeLeavesOriginalSessionTargetVisible() {
        val rotated = state.displayChanged(
            size = Pixels(
                width = 1080,
                height = 2340,
            ),
        )
        assertTrue(
            rotated.needsNewSession,
        )
        assertEquals(
            landscape,
            rotated.target,
        )
        assertFalse(
            rotated.sessionStarted().needsNewSession,
        )
    }

    @Test fun fixedModeKeepsItsOwnTargetWithoutClaimingNative() {
        val fixed = state.copy(
            choice = ResolutionChoice.FULL_HD,
        )
        assertTrue(
            fixed.needsNewSession,
        )
        val next = fixed.sessionStarted().copy(
            sample = StreamSample(
                received = Pixels(
                    width = 1920,
                    height = 1080,
                ),
                fps = 60.0,
            ),
        )
        assertEquals(
            Pixels(
                width = 1920,
                height = 1080,
            ),
            next.target,
        )
        assertFalse(
            next.native,
        )
        assertFalse(
            next.needsNewSession,
        )
    }

    @Test fun resizingControlsDoesNotChangeTheTarget() {
        assertEquals(
            state,
            state.displayChanged(
                size = landscape,
            ),
        )
    }
}
