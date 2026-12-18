package com.nassian.cloudrelay

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.data.PlayerPreferences
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.domain.ProviderUiState
import com.nassian.cloudrelay.ui.session.PlayerControlsController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class PlayerControlsControllerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val owner = object : LifecycleOwner {
        override val lifecycle: Lifecycle = LifecycleRegistry(
            provider = this,
        )
    }

    @Test fun onlyIdleGameplayRetractsTheHandle() = withController { controller ->
        Thread.sleep(
            3200,
        )
        main {
            assertTrue(
                controller.state.revealed,
            )
            controller.providerChanged(
                value = ProviderUiState(
                    playing = true,
                ),
            )
        }
        Thread.sleep(
            3200,
        )
        main {
            assertFalse(
                controller.state.revealed,
            )
            controller.menuChanged(
                open = true,
            )
        }
        Thread.sleep(
            3200,
        )
        main {
            assertTrue(
                controller.state.revealed,
            )
        }
    }

    @Test fun pausingCancelsTheTimerAndCornersPersistAcrossControllers() = withController { controller ->
        main {
            controller.providerChanged(
                value = ProviderUiState(
                    playing = true,
                ),
            )
            controller.place(
                corner = ControlsCorner.TOP_RIGHT,
            )
            controller.onPause(
                owner = owner,
            )
        }
        Thread.sleep(
            3200,
        )
        main {
            assertTrue(
                controller.state.revealed,
            )
            val restored = PlayerControlsController(
                preferences = PlayerPreferences(
                    context = instrumentation.targetContext,
                ),
            )
            assertEquals(
                ControlsCorner.TOP_RIGHT,
                restored.state.corner,
            )
            restored.onDestroy(
                owner = owner,
            )
        }
    }

    private fun withController(
        block: (PlayerControlsController) -> Unit,
    ) {
        val preferences = PlayerPreferences(
            context = instrumentation.targetContext,
        )
        val original = preferences.controlsCorner
        lateinit var controller: PlayerControlsController
        main {
            controller = PlayerControlsController(
                preferences = preferences,
            )
            controller.onResume(
                owner = owner,
            )
        }
        try {
            block(
                controller,
            )
        } finally {
            main {
                controller.onDestroy(
                    owner = owner,
                )
                preferences.controlsCorner = original
            }
        }
    }

    private fun main(
        block: () -> Unit,
    ) = instrumentation.runOnMainSync { block() }
}
