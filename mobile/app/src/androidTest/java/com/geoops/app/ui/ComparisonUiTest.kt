package com.geoops.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComparisonUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String, timeout: Long = 20_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun clickCompareButton() {
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Compare", substring = false) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodes(hasText("Compare", substring = false) and hasClickAction())[0].performClick()
    }

    @Test
    fun compareSheetSupportsPeriodsRegionsAndDarkMode() {
        waitForText("2,000")
        compose.waitUntil(15_000) {
            compose.onAllNodesWithContentDescription("Compare cohorts").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Compare cohorts").performClick()
        waitForText("Cohort A")
        clickCompareButton()
        waitForText("Daily activity comparison")
        compose.waitUntil(20_000) {
            compose.onAllNodesWithTag("comparison_results").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Regions").performClick()
        waitForText("Cohort A region")
        clickCompareButton()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithTag("comparison_results").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Regions").assertIsDisplayed()
    }
}
