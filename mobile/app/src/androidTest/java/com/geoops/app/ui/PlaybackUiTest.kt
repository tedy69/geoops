package com.geoops.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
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

    @Test
    fun timelinePanelPlaysPausesResetsAndRestoresScope() {
        waitForText("2,000")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithContentDescription("Timeline playback").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithContentDescription("Timeline playback")[0].performClick()
        waitForText("7-day window")
        compose.onAllNodes(hasText("Play", substring = false) and hasClickAction())[0].performClick()
        waitForText("Window 2 of")
        compose.onAllNodes(hasText("Pause", substring = false) and hasClickAction())[0].performClick()
        waitForText("Window 2 of")
        compose.onAllNodes(hasText("Reset", substring = false) and hasClickAction())[0].performClick()
        waitForText("Window 1 of")
        compose.onAllNodesWithContentDescription("Close timeline playback")[0].performClick()
        waitForText("2,000")
    }
}
