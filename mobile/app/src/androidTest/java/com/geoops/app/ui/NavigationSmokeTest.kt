package com.geoops.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationSmokeTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun waitForText(text: String, substring: Boolean = false, timeout: Long = 20_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForDescription(description: String, substring: Boolean = false, timeout: Long = 20_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithContentDescription(description, substring = substring)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitUntilGone(text: String, timeout: Long = 10_000) {
        compose.waitUntil(timeout) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun bottomNavigationMapNetworkNearbyAndDetailFlow() {
        waitForText("2,000")
        waitForText("Activity trend")
        compose.onNodeWithContentDescription("Open settings").performClick()
        waitForText("Dataset details")
        waitForText("Synthetic dataset")
        waitForText("Regional and time zone")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Activity trend")

        compose.onNodeWithTag("nav_map").performClick()
        waitForDescription("Map layer: Markers")
        waitForText("Nearby")
        compose.onNodeWithTag("map_layer_selector").performClick()
        waitForText("Density")
        compose.onNodeWithText("Density").performClick()
        waitForDescription("Map layer: Density")
        waitForText("2,000 activities")
        compose.onNodeWithTag("map_layer_selector").performClick()
        compose.onNodeWithText("Regions").performClick()
        waitForDescription("Map layer: Regions")
        waitForText("2,000 activities")
        compose.onNodeWithTag("map_layer_selector").performClick()
        compose.onNodeWithText("Markers").performClick()
        waitForDescription("Map layer: Markers")

        compose.onNodeWithText("Nearby").performClick()
        waitForText("Find nearby assets")
        waitForText("Use my location")
        compose.onNodeWithContentDescription("Close nearby").performClick()
        waitUntilGone("Find nearby assets")

        compose.onNodeWithTag("nav_network").performClick()
        waitForText("Find node")
        compose.onNodeWithTag("node_search").performTextInput("Backup unit 40")
        waitForDescription("Find node")
        waitForText("Asset · A-40")
        compose.onNodeWithTag("node_search_result_A-40").performClick()
        waitForText("Entity ID")
        waitForText("A-40")
        waitForText("Connections (3)")
        waitForText("Open asset")
        waitForDescription(
            "Network graph with 224 nodes and 399 explicit links. Selected Backup unit 40 with 3 direct connections.",
            substring = true,
        )
        compose.onNodeWithText("Open asset").performClick()
        waitForText("Asset information")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForDescription("Find node")

        compose.onNodeWithContentDescription("Open Data").performClick()
        waitForText("EV-240")
        compose.onNodeWithTag("record_search").performTextInput("zero-matches")
        waitForText("No records match this search.")
        compose.onNodeWithText("Clear search").performScrollTo().performClick()
        waitForText("EV-240")

        compose.onNodeWithText("EV-240").performClick()
        waitForText("Details")
        waitForText("Activity information")
        waitForText("Backup unit 40")
        compose.onNodeWithTag("linked_asset_row").performClick()
        waitForText("Asset information")
        waitForText("Coordinates")
        compose.onNodeWithTag("linked_facility_row").performClick()
        waitForText("Facility information")
        waitForText("Coordinates")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Asset information")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Activity information")
        compose.onNodeWithContentDescription("Back").performClick()
        waitForText("Data")
        waitForText("EV-240")
    }

    @Test
    fun filterSheetAppliesCategoryAndResetsFilters() {
        waitForText("2,000")
        compose.onNodeWithTag("nav_home").assertIsDisplayed()
        compose.onNodeWithText("Filters").performClick()
        waitForText("Date range")
        compose.onNodeWithText("All categories").performClick()
        compose.onNode(hasText("Inspection") and hasClickAction()).performClick()
        compose.onNodeWithText("Apply filters").performClick()
        compose.waitUntil(20_000) {
            compose.onAllNodesWithText("Inspection").fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText("2,000").fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Filters").performClick()
        waitForText("Date range")
        compose.onNodeWithText("Reset").performClick()
        waitForText("2,000")
        waitUntilGone("Date range")
    }

    @Test
    fun dataSortingAndPaginationRemainFunctional() {
        waitForText("2,000")
        compose.onNodeWithTag("nav_data").performClick()
        waitForText("1–25 of 2,000")
        compose.onNodeWithContentDescription("Next page").performClick()
        waitForText("26–50 of 2,000")
        compose.onNodeWithContentDescription("Page 2 of 80").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sort: Date (WIB)").performClick()
        compose.onNode(hasText("Value") and hasClickAction()).performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText("1–25 of 2,000").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Ascending order. Change to descending").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sort: Value").assertIsDisplayed()
    }
}
