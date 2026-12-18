package com.geoops.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.MainActivity
import com.geoops.app.core.designsystem.theme.GeoOpsTheme
import com.geoops.app.feature.playback.PlaybackDates
import com.geoops.app.feature.playback.PlaybackPanel
import com.geoops.app.feature.playback.PlaybackUiActions
import com.geoops.app.feature.playback.PlaybackUiState
import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String, timeout: Long = 20_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openPlayback() {
        waitForText("2,000")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithContentDescription("Timeline playback").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithContentDescription("Timeline playback")[0].performClick()
        waitForText("7-day window (WIB)")
        val dates = PlaybackDates(compose.activity.resources.configuration.locales[0])
        val start = LocalDate.of(2025, 7, 1)
        val end = LocalDate.of(2025, 10, 1)
        waitForText(dates.endpoint(start))
        waitForText(dates.endpoint(end))
        waitForText("1 / ")
        compose.onAllNodesWithText(dates.range(start, end)).assertCountEquals(1)
        compose.onAllNodesWithText(dates.range(start, start.plusDays(6))).assertCountEquals(1)
    }

    @Test
    fun timelinePanelPlaysPausesResetsAndRestoresScope() {
        openPlayback()
        compose.onAllNodes(hasText("Play", substring = false) and hasClickAction())[0].performClick()
        waitForText("2 / ")
        compose.onAllNodes(hasText("Pause", substring = false) and hasClickAction())[0].performClick()
        waitForText("2 / ")
        compose.onNodeWithContentDescription("Reset timeline").performClick()
        waitForText("1 / ")
        compose.onAllNodesWithContentDescription("Close timeline playback")[0].performClick()
        waitForText("2,000")
    }

    @Test
    fun timelineControlsExposeLabelsSelectionAndTouchTargets() {
        openPlayback()
        val touchTarget = 48.dp
        compose.onAllNodes(hasText("Play", substring = false) and hasClickAction())[0]
            .assertHeightIsAtLeast(touchTarget)
            .assertWidthIsAtLeast(touchTarget)
        compose.onNodeWithContentDescription("Reset timeline")
            .assertHeightIsAtLeast(touchTarget)
            .assertWidthIsAtLeast(touchTarget)
        compose.onNodeWithContentDescription("Close timeline playback")
            .assertHeightIsAtLeast(touchTarget)
            .assertWidthIsAtLeast(touchTarget)
        compose.onNodeWithContentDescription("Timeline window position")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(touchTarget)

        val normal = compose.onNodeWithContentDescription("1× speed")
        val fast = compose.onNodeWithContentDescription("2× speed")
        val slow = compose.onNodeWithContentDescription("0.5× speed")
        listOf(normal, fast, slow).forEach { speed ->
            speed.assertIsDisplayed()
                .assertHeightIsAtLeast(touchTarget)
                .assertWidthIsAtLeast(touchTarget)
        }
        normal.assertIsSelected()
        fast.assertIsNotSelected()
        fast.performClick()
        compose.waitForIdle()
        fast.assertIsSelected()
        normal.assertIsNotSelected()
        slow.performClick()
        compose.waitForIdle()
        slow.assertIsSelected()
        normal.assertIsNotSelected()
    }
}

@RunWith(AndroidJUnit4::class)
class PlaybackLayoutUiTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun timelineAdaptsWithoutWrappingIndividualControls() {
        var width by mutableStateOf(360.dp)
        var playing by mutableStateOf(false)
        compose.setContent {
            GeoOpsTheme {
                Box(Modifier.width(width)) {
                    PlaybackPanel(
                        state = PlaybackUiState(open = true, playing = playing, maxStep = 5),
                        actions = PlaybackUiActions({}, { playing = !playing }, {}, {}, {}, {}),
                    )
                }
            }
        }
        val reset = compose.onNodeWithContentDescription("Reset timeline")
        val slow = compose.onNodeWithContentDescription("0.5× speed")
        val normal = compose.onNodeWithContentDescription("1× speed")
        val fast = compose.onNodeWithContentDescription("2× speed")
        val wideSpeedBounds = slow.getUnclippedBoundsInRoot()
        val resetBounds = reset.getUnclippedBoundsInRoot()
        val centerDifference = (resetBounds.top + resetBounds.bottom) - (wideSpeedBounds.top + wideSpeedBounds.bottom)
        assertTrue(abs(centerDifference.value) <= 1f)

        compose.onAllNodes(hasText("Play") and hasClickAction())[0].performClick()
        assertEquals(wideSpeedBounds, slow.getUnclippedBoundsInRoot())

        compose.runOnIdle { width = 240.dp }
        val pauseBounds = compose.onAllNodes(hasText("Pause") and hasClickAction())[0].getUnclippedBoundsInRoot()
        val narrowSpeedBounds = slow.getUnclippedBoundsInRoot()
        assertTrue(narrowSpeedBounds.top > reset.getUnclippedBoundsInRoot().bottom)
        assertTrue(abs((pauseBounds.left - narrowSpeedBounds.left).value) <= 4f)
        assertTrue(reset.getUnclippedBoundsInRoot().left - pauseBounds.right <= 12.dp)
        val segmentWidth = narrowSpeedBounds.right - narrowSpeedBounds.left
        listOf(normal, fast).forEach { segment ->
            val bounds = segment.getUnclippedBoundsInRoot()
            assertTrue(abs((bounds.right - bounds.left - segmentWidth).value) <= 1f)
        }
    }
}
