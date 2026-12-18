package com.geoops.app.ui

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.MainActivity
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
        waitForText("1 Jul 2025")
        waitForText("1 Oct 2025")
        waitForText("1 / ")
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
