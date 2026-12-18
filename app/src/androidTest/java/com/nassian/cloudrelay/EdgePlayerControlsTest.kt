package com.nassian.cloudrelay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.ControlsCorner
import com.nassian.cloudrelay.domain.EdgeControlsState
import com.nassian.cloudrelay.ui.session.CornerPlayerControls
import com.nassian.cloudrelay.ui.session.PlayerAction
import com.nassian.cloudrelay.ui.session.SessionUiState
import com.nassian.cloudrelay.ui.session.revealOnTouch
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(
    value = AndroidJUnit4::class,
)
class EdgePlayerControlsTest {
    @get:Rule val compose = createComposeRule()
    private val controls = mutableStateOf(
        value = EdgeControlsState(),
    )
    private val ui = mutableStateOf(
        value = SessionUiState(
            service = CloudService.BOOSTEROID,
        ),
    )
    private var action: PlayerAction? = null

    @Test fun hiddenHandleLetsTouchesReachTheGameAndAnyTouchRevealsIt() {
        controls.value = controls.value.copy(
            revealed = false,
        )
        var taps = 0
        content(
            onGameTap = { taps++ },
        )
        compose.onNodeWithContentDescription(
            label = "Player controls",
        ).performTouchInput {
            click(
                position = center,
            )
        }
        compose.runOnIdle {
            assertTrue(
                controls.value.revealed,
            )
            assertEquals(
                1,
                taps,
            )
            assertNull(
                action,
            )
        }
        compose.onNodeWithContentDescription(
            label = "Player controls",
        ).performClick()
        compose.onNodeWithText(
            text = "Stream resolution",
        ).assertIsDisplayed()
    }

    @Test fun handleTouchAreaMatchesTheVisibleTabInTheChosenCorner() {
        content()
        val area = compose.onNodeWithTag(
            testTag = "play-area",
        ).fetchSemanticsNode().boundsInRoot
        val handle = compose.onNodeWithContentDescription(
            label = "Player controls",
        )
        val left = handle.fetchSemanticsNode()
        val density = left.layoutInfo.density
        with(
            receiver = density,
        ) {
            assertEquals(
                32.dp.toPx(),
                left.boundsInRoot.width,
                1f,
            )
            assertEquals(
                56.dp.toPx(),
                left.boundsInRoot.height,
                1f,
            )
        }
        assertEquals(
            area.left,
            left.boundsInRoot.left,
            1f,
        )
        assertTrue(
            left.boundsInRoot.top < area.center.y,
        )
        compose.runOnIdle {
            controls.value = controls.value.copy(
                corner = ControlsCorner.TOP_RIGHT,
            )
        }
        val right = handle.fetchSemanticsNode().boundsInRoot
        assertTrue(
            abs(
                x = area.right - right.right,
            ) <= 1f,
        )
        assertEquals(
            left.boundsInRoot.top,
            right.top,
            1f,
        )
    }

    @Test fun menuOffersTheOtherCorner() {
        ui.value = ui.value.copy(
            menuExpanded = true,
        )
        content()
        compose.onNodeWithText(
            text = "Menu button · Top left",
        ).performClick()
        compose.runOnIdle {
            assertEquals(
                PlayerAction.TOGGLE_CONTROLS_CORNER,
                action,
            )
        }
    }

    @Test fun providerSettingsHideBothTheHandleAndTheOpenMenu() {
        ui.value = ui.value.copy(
            menuExpanded = true,
        )
        content()
        compose.onNodeWithText(
            text = "Stream resolution",
        ).assertIsDisplayed()
        compose.runOnIdle {
            controls.value = controls.value.copy(
                providerMenuVisible = true,
            )
        }
        compose.onNodeWithContentDescription(
            label = "Player controls",
        ).assertDoesNotExist()
        compose.onNodeWithText(
            text = "Stream resolution",
        ).assertDoesNotExist()
        compose.runOnIdle {
            ui.value = ui.value.copy(
                menuExpanded = false,
            )
            controls.value = controls.value.copy(
                providerMenuVisible = false,
            )
        }
        compose.onNodeWithContentDescription(
            label = "Player controls",
        ).assertIsDisplayed()
    }

    @Test fun theOverlayLeavesGameTouchesOutsideTheHandleAlone() {
        var taps = 0
        content(
            onGameTap = { taps++ },
        )
        compose.onNodeWithTag(
            testTag = "play-area",
        ).performTouchInput {
            click(
                position = Offset(
                    x = width * .75f,
                    y = height * .5f,
                ),
            )
        }
        compose.runOnIdle {
            assertEquals(
                1,
                taps,
            )
            assertNull(
                action,
            )
        }
    }

    private fun content(
        onGameTap: () -> Unit = {},
    ) {
        compose.setContent {
            CloudRelayTheme {
                Box(
                    modifier = Modifier.fillMaxSize().testTag(
                        tag = "play-area",
                    ).revealOnTouch {
                        controls.value = controls.value.copy(
                            revealed = true,
                        )
                    },
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().clickable(
                            onClick = onGameTap,
                        ),
                    )
                    CornerPlayerControls(
                        state = ui.value,
                        controls = controls.value,
                        onAction = {
                            action = it
                            ui.value = ui.value.copy(
                                menuExpanded = it == PlayerAction.OPEN_CONTROLS,
                            )
                        },
                        onReveal = {
                            controls.value = controls.value.copy(
                                revealed = true,
                            )
                        },
                    )
                }
            }
        }
    }
}
