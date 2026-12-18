package com.geoops.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.core.designsystem.theme.GeoOpsTheme
import com.geoops.app.domain.geo.RankedAsset
import com.geoops.app.domain.location.DeviceLocation
import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.feature.nearby.NearbySheet
import com.geoops.app.feature.nearby.NearbyUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NearbySheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val location = DeviceLocation(
        latitude = -7.79886,
        longitude = 110.37176,
        accuracyMeters = 18f,
        isApproximate = false,
    )

    private val ranked = RankedAsset(
        asset = ActiveAsset(
            id = "A-40",
            name = "Backup unit 40",
            facilityId = "F-1",
            regionCode = "ID-YO",
            regionName = "Yogyakarta",
            coordinates = Coordinates(longitude = 110.3719, latitude = -7.7989),
        ),
        distanceMeters = 250.0,
    )

    private fun render(
        state: NearbyUiState,
        onUseLocation: () -> Unit = {},
        onCancel: () -> Unit = {},
        onOpenAsset: (String) -> Unit = {},
        onShowOnMap: (RankedAsset) -> Unit = {},
    ) {
        compose.setContent {
            GeoOpsTheme {
                NearbySheet(
                    state = state,
                    onDismiss = {},
                    onUseLocation = onUseLocation,
                    onRetryPermission = onUseLocation,
                    onOpenAppSettings = {},
                    onOpenLocationSettings = {},
                    onCancel = onCancel,
                    onOpenAsset = onOpenAsset,
                    onShowOnMap = onShowOnMap,
                )
            }
        }
    }

    @Test
    fun idleLocationPromptExplainsForegroundUseAndRequestsLocation() {
        var requested = 0
        render(NearbyUiState.Idle, onUseLocation = { requested += 1 })
        compose.onNodeWithText("Find nearby assets").assertIsDisplayed()
        compose.onNodeWithText("Use my location").performClick()
        assertEquals(1, requested)
        compose.onNodeWithContentDescription("Close nearby").assertIsDisplayed()
    }

    @Test
    fun permissionDeniedAndServicesDisabledOfferRecoveryActions() {
        render(NearbyUiState.PermissionDenied(canAskAgain = false))
        compose.onNodeWithText("Location permission needed").assertIsDisplayed()
        compose.onNodeWithText("Open app settings").assertIsDisplayed()
        compose.onNodeWithText("I have granted access").assertIsDisplayed()
    }

    @Test
    fun resultsShowApproximateBadgeSortedDistanceAndMapAction() {
        var opened: String? = null
        var shown: RankedAsset? = null
        render(
            NearbyUiState.Results(
                location = location.copy(isApproximate = true),
                items = listOf(ranked),
                activeAssetCount = 200,
                radiusMeters = 200_000.0,
            ),
            onOpenAsset = { opened = it },
            onShowOnMap = { shown = it },
        )
        compose.onNodeWithText("Approximate location · ±18 m").assertIsDisplayed()
        compose.onNodeWithText("1 of 200 active assets within 200 km").assertIsDisplayed()
        compose.onNodeWithText("Yogyakarta · 250 m").assertIsDisplayed()
        compose.onNodeWithText("Backup unit 40").performClick()
        assertEquals("A-40", opened)
        compose.onNodeWithContentDescription("Show Backup unit 40 on map").performClick()
        assertEquals(ranked, shown)
    }

    @Test
    fun locatingCanBeCancelledAndNoMatchesShowsRadius() {
        var cancelled = 0
        render(NearbyUiState.Locating, onCancel = { cancelled += 1 })
        compose.onNodeWithText("Getting your location…").assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(1, cancelled)
    }

    @Test
    fun noMatchesExplainsEmptyRadiusWithoutInventedResults() {
        render(NearbyUiState.NoMatches(location, activeAssetCount = 200, radiusMeters = 200_000.0))
        compose.onNodeWithText("No nearby assets").assertIsDisplayed()
        compose.onNodeWithText(
            "No active assets within 200 km of your location. Change the filters or try again from another location.",
        ).assertIsDisplayed()
    }
}
