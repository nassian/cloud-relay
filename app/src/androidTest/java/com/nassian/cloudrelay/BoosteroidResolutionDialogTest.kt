package com.nassian.cloudrelay

import android.view.KeyEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.domain.Pixels
import com.nassian.cloudrelay.domain.ResolutionChoice
import com.nassian.cloudrelay.ui.session.BoosteroidResolutionDialog
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(
    ExperimentalTestApi::class,
)
@RunWith(
    value = AndroidJUnit4::class,
)
class BoosteroidResolutionDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun allFiveResolutionsCanBeSelectedInLandscape() {
        val selected = mutableStateOf(
            value = ResolutionChoice.DISPLAY,
        )
        compose.setContent {
            DeviceConfigurationOverride(
                override = DeviceConfigurationOverride.ForcedSize(
                    size = DpSize(
                        width = 800.dp,
                        height = 400.dp,
                    ),
                ),
            ) {
                CloudRelayTheme {
                    BoosteroidResolutionDialog(
                        display = Pixels(
                            width = 2340,
                            height = 1080,
                        ),
                        choice = selected.value,
                        onSelect = { selected.value = it },
                        onDismiss = {},
                    )
                }
            }
        }
        val choices = linkedMapOf(
            "Match display\n2340 × 1080" to ResolutionChoice.DISPLAY,
            "HD · 1280 × 720" to ResolutionChoice.HD,
            "Full HD · 1920 × 1080" to ResolutionChoice.FULL_HD,
            "QHD · 2560 × 1440" to ResolutionChoice.QHD,
            "4K · 3840 × 2160" to ResolutionChoice.UHD,
        )
        choices.forEach { (label, choice) ->
            compose.onNodeWithText(
                text = label,
            ).performScrollTo().assertIsDisplayed().performClick().assertIsSelected()
            compose.runOnIdle {
                assertEquals(
                    choice,
                    selected.value,
                )
            }
        }
    }

    @Test fun displayInfoOpensWithoutChangingTheSelectedResolution() {
        var selected = ResolutionChoice.FULL_HD
        compose.setContent {
            CloudRelayTheme {
                BoosteroidResolutionDialog(
                    display = Pixels(
                        width = 1920,
                        height = 1080,
                    ),
                    choice = selected,
                    onSelect = { selected = it },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithContentDescription(
            label = "About matching display resolution",
        ).performClick()
        compose.onNodeWithText(
            text = "Boosteroid may not support your display resolution. " +
                "If it isn't supported, you'll receive a lower resolution.",
        ).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(
                ResolutionChoice.FULL_HD,
                selected,
            )
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(
            KeyEvent.KEYCODE_BACK,
        )
        compose.onNodeWithText(
            text = "Boosteroid may not support your display resolution.",
            substring = true,
        ).assertDoesNotExist()
        compose.onNodeWithText(
            text = "Full HD · 1920 × 1080",
        ).assertIsSelected()
    }

    @Test fun controllerCanOpenInfoWithoutSelectingTheMatchDisplayRow() {
        var selected = ResolutionChoice.FULL_HD
        compose.setContent {
            CloudRelayTheme {
                BoosteroidResolutionDialog(
                    display = Pixels(
                        width = 1920,
                        height = 1080,
                    ),
                    choice = selected,
                    onSelect = { selected = it },
                    onDismiss = {},
                )
            }
        }
        // The dialog owns a separate Android window; enter controller mode in that window.
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(
            KeyEvent.KEYCODE_DPAD_DOWN,
        )
        compose.onNodeWithContentDescription(
            label = "About matching display resolution",
        ).performSemanticsAction(
            key = SemanticsActions.RequestFocus,
        ).assertIsFocused()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(
            KeyEvent.KEYCODE_BUTTON_A,
        )
        compose.onNodeWithText(
            text = "Boosteroid may not support your display resolution.",
            substring = true,
        ).assertIsDisplayed()
        compose.runOnIdle {
            assertEquals(
                ResolutionChoice.FULL_HD,
                selected,
            )
        }
    }
}
