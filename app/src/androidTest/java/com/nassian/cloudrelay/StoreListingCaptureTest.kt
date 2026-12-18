package com.nassian.cloudrelay

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nassian.cloudrelay.domain.CloudService
import com.nassian.cloudrelay.domain.SessionState
import com.nassian.cloudrelay.ui.home.HomeScreen
import com.nassian.cloudrelay.ui.session.PlayerDialog
import com.nassian.cloudrelay.ui.session.SessionScreen
import com.nassian.cloudrelay.ui.session.SessionUiState
import com.nassian.cloudrelay.ui.theme.CloudRelayTheme
import com.nassian.cloudrelay.ui.theme.RelayBackground
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Opt-in asset capture. Renders production components without provider accounts or invented gameplay. */
@RunWith(
    value = AndroidJUnit4::class,
)
class StoreListingCaptureTest {
    @get:Rule val compose = createComposeRule()

    @OptIn(
        ExperimentalTestApi::class,
    )
    @Test
    fun captureStoreListing() {
        assumeTrue(
            InstrumentationRegistry.getArguments().getString(
                "captureStoreListing",
            ) == "true",
        )
        val screen = mutableIntStateOf(
            value = 0,
        )
        compose.setContent {
            ListingScene(
                screen = screen.intValue,
            )
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = InstrumentationRegistry.getArguments().getString(
            "additionalTestOutputDir",
        )?.let { File(it) } ?: File(
            context.getExternalFilesDir(null),
            "store-listing",
        )
        directory.mkdirs()
        listOf("home-phone", "home-wide", "xbox-resolution", "home-phone-services").forEachIndexed { index, name ->
            compose.runOnIdle { screen.intValue = index }
            compose.waitForIdle()
            if (index == 3) {
                compose.onNodeWithTag(
                    testTag = CloudService.XBOX_CLOUD_GAMING.name,
                ).performScrollTo()
            }
            val bitmap = if (index == 2) {
                compose.onNode(
                    matcher = isDialog(),
                ).captureToImage().asAndroidBitmap()
            } else {
                compose.onRoot().captureToImage().asAndroidBitmap()
            }
            File(directory, "$name.png").outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }
    }
}

@OptIn(
    ExperimentalTestApi::class,
)
@Composable
private fun ListingScene(
    screen: Int,
) {
    DeviceConfigurationOverride(
        override = DeviceConfigurationOverride.ForcedSize(
            size = if (screen == 1) {
                DpSize(
                    width = 1100.dp,
                    height = 800.dp,
                )
            } else {
                DpSize(
                    width = 393.dp,
                    height = 720.dp,
                )
            },
        ),
    ) {
        CloudRelayTheme {
            if (screen != 2) {
                HomeScreen(
                    recent = if (screen == 1) CloudService.XBOX_CLOUD_GAMING else null,
                    onServiceSelected = {},
                )
            } else {
                SessionScreen(
                    state = SessionUiState(
                        service = CloudService.XBOX_CLOUD_GAMING,
                        dialog = PlayerDialog.XBOX_RESOLUTION,
                        received = "No stream",
                    ),
                    session = SessionState(),
                    onAction = {},
                    onResolution = {},
                    onXboxResolution = {},
                    browserContent = {
                        Box(
                            modifier = it.background(
                                color = RelayBackground,
                            ),
                        )
                    },
                )
            }
        }
    }
}
