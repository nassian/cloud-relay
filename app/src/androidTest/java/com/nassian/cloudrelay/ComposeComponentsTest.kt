package com.nassian.cloudrelay

import android.view.KeyEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.SessionState
import com.nassian.cloudrelay.domain.XboxResolution
import com.nassian.cloudrelay.ui.home.HomeScreen
import com.nassian.cloudrelay.ui.home.PrivacyLinkTag
import com.nassian.cloudrelay.ui.home.SourceLinkTag
import com.nassian.cloudrelay.ui.session.BrowserSurface
import com.nassian.cloudrelay.ui.session.PlayerAction
import com.nassian.cloudrelay.ui.session.PlayerControls
import com.nassian.cloudrelay.ui.session.PlayerDialog
import com.nassian.cloudrelay.ui.session.SessionScreen
import com.nassian.cloudrelay.ui.session.SessionUiState
import com.nassian.cloudrelay.ui.session.XboxResolutionDialog
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(
    value = AndroidJUnit4::class,
)
class ComposeComponentsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun privacyButtonIsTouchSizedAndOpensPolicy() {
        var opened = 0
        compose.setContent {
            CloudRelayTheme {
                HomeScreen(
                    recent = null,
                    onServiceSelected = {},
                    onPrivacySelected = { opened++ },
                )
            }
        }
        val privacy = compose.onNodeWithTag(
            testTag = PrivacyLinkTag,
        ).performScrollTo().assertHasClickAction()
        privacy.assertTouchHeightIsEqualTo(
            expectedHeight = 48.dp,
        )
        privacy.performClick()
        compose.runOnIdle {
            assertEquals(
                1,
                opened,
            )
        }
    }

    @Test fun sourceButtonIsTouchSizedAndOpensRepository() {
        var opened = 0
        compose.setContent {
            CloudRelayTheme {
                HomeScreen(
                    recent = null,
                    onServiceSelected = {},
                    onSourceSelected = { opened++ },
                )
            }
        }
        val source = compose.onNodeWithTag(
            testTag = SourceLinkTag,
        ).performScrollTo().assertHasClickAction()
        source.assertTouchHeightIsEqualTo(
            expectedHeight = 48.dp,
        )
        source.performClick()
        compose.runOnIdle {
            assertEquals(
                1,
                opened,
            )
        }
    }

    @Test fun landscapeCardsFillAvailableHeightAndAlignActions() {
        compose.setContent {
            DeviceConfigurationOverride(
                override = DeviceConfigurationOverride.ForcedSize(
                    size = DpSize(
                        width = 1100.dp,
                        height = 500.dp,
                    ),
                ),
            ) {
                CloudRelayTheme {
                    HomeScreen(
                        recent = CloudService.GEFORCE_NOW,
                        onServiceSelected = {},
                    )
                }
            }
        }
        val cards = CloudService.entries.map { service ->
            compose.onNodeWithTag(
                testTag = service.name,
            ).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        cards.forEach { bounds ->
            assertEquals(
                cards.first().top,
                bounds.top,
                1f,
            )
            assertEquals(
                cards.first().bottom,
                bounds.bottom,
                1f,
            )
        }
        val header = compose.onNodeWithText(
            text = "Cloud Relay",
        ).fetchSemanticsNode().boundsInRoot
        val footer = compose.onNodeWithText(
            text = "Your accounts. Your libraries. One place to play.",
        ).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Cards should fill the space between the header and footer",
            cards.first().height > (footer.top - header.bottom) * .85f,
        )
        val actions = compose.onAllNodesWithText(
            text = "Let's play",
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        actions.forEach { action ->
            assertEquals(
                actions.first().boundsInRoot.bottom,
                action.boundsInRoot.bottom,
                1f,
            )
        }
    }

    @OptIn(
        ExperimentalTestApi::class,
    )
    @Test
    fun serviceCardSupportsKeyboardAndControllerActivation() {
        var selected: CloudService? = null
        lateinit var inputModeManager: InputModeManager
        compose.setContent {
            inputModeManager = LocalInputModeManager.current
            CloudRelayTheme {
                HomeScreen(
                    recent = CloudService.GEFORCE_NOW,
                    onServiceSelected = { selected = it },
                )
            }
        }
        compose.runOnIdle {
            assertTrue(
                inputModeManager.requestInputMode(
                    inputMode = InputMode.Keyboard,
                ),
            )
        }
        compose.onNodeWithTag(
            testTag = CloudService.GEFORCE_NOW.name,
        ).performScrollTo()
            .assertContentDescriptionEquals(
                "Open GeForce NOW. Recently used",
            )
            .performSemanticsAction(
                key = SemanticsActions.RequestFocus,
            )
            .assertIsFocused()
            .performKeyInput {
                pressKey(
                    key = Key.Enter,
                )
            }
        compose.runOnIdle {
            assertEquals(
                CloudService.GEFORCE_NOW,
                selected,
            )
            selected = null
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(
            KeyEvent.KEYCODE_BUTTON_A,
        )
        compose.runOnIdle {
            assertEquals(
                CloudService.GEFORCE_NOW,
                selected,
            )
        }
    }

    @Test fun xboxMenuOmitsOtherProviderSettingsAndEmitsRefreshAction() {
        var action: PlayerAction? = null
        compose.setContent {
            CloudRelayTheme {
                PlayerControls(
                    state = SessionUiState(
                        service = CloudService.XBOX_CLOUD_GAMING,
                        menuExpanded = true,
                    ),
                    onAction = { action = it },
                )
            }
        }
        compose.onNodeWithText(
            text = "GeForce NOW settings",
        ).assertDoesNotExist()
        compose.onNodeWithText(
            text = "Boosteroid session menu",
        ).assertDoesNotExist()
        compose.onNodeWithText(
            text = "Xbox stream resolution · 1080p",
        ).assertIsDisplayed()
        compose.onNodeWithText(
            text = "Match stream refresh rate",
        ).performClick()
        compose.runOnIdle {
            assertEquals(
                PlayerAction.TOGGLE_REFRESH_RATE,
                action,
            )
        }
    }

    @Test fun geforceMenuDoesNotOfferResolutionOverrides() {
        compose.setContent {
            CloudRelayTheme {
                PlayerControls(
                    state = SessionUiState(
                        service = CloudService.GEFORCE_NOW,
                        menuExpanded = true,
                    ),
                    onAction = {},
                )
            }
        }
        compose.onNodeWithText(
            text = "GeForce NOW settings",
        ).assertIsDisplayed()
        compose.onNodeWithText(
            text = "Stream resolution",
        ).assertDoesNotExist()
        compose.onNodeWithText(
            text = "Xbox stream resolution",
            substring = true,
        ).assertDoesNotExist()
    }

    @Test fun xboxResolutionSelectionAndDetailsAreSeparateActions() {
        var selected: XboxResolution? = null
        compose.setContent {
            CloudRelayTheme {
                XboxResolutionDialog(
                    received = "1920 × 1080",
                    choice = XboxResolution.FULL_HD,
                    onSelect = { selected = it },
                    onDismiss = {},
                    onDetails = {},
                )
            }
        }
        compose.onNodeWithText(
            text = "Xbox resolution · 1920 × 1080",
        ).assertIsDisplayed()
        compose.onNodeWithText(
            text = XboxResolution.FULL_HD.title,
        ).assertIsSelected()
        compose.onNodeWithText(
            text = XboxResolution.FULL_HD_HQ.title,
        ).performClick()
        compose.runOnIdle {
            assertEquals(
                XboxResolution.FULL_HD_HQ,
                selected,
            )
        }
        compose.onNodeWithText(
            text = "Stream details",
        ).assertHasClickAction()
    }

    @Test fun cancelLeavingDoesNotEmitNavigation() {
        var action: PlayerAction? = null
        compose.setContent {
            CloudRelayTheme {
                SessionScreen(
                    state = SessionUiState(
                        service = CloudService.BOOSTEROID,
                        dialog = PlayerDialog.LEAVE_PLAYER,
                    ),
                    session = SessionState(),
                    onAction = { action = it },
                    onResolution = {},
                    onXboxResolution = {},
                    browserContent = {
                        BrowserSurface(
                            view = null,
                            modifier = it.fillMaxSize(),
                        )
                    },
                )
            }
        }
        compose.onNodeWithText(
            text = "Keep playing",
        ).performClick()
        compose.runOnIdle {
            assertEquals(
                PlayerAction.DISMISS_DIALOG,
                action,
            )
        }
    }
}
