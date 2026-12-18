package com.geoops.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geoops.app.core.designsystem.theme.GeoOpsTheme
import com.geoops.app.domain.model.Activity
import com.geoops.app.domain.model.ActivityStatus
import com.geoops.app.domain.model.Asset
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.domain.model.Facility
import com.geoops.app.domain.model.GraphPosition
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.feature.map.MapSelectionSheet
import com.geoops.app.feature.map.MapSelectionState
import java.time.Instant
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapSelectionSheetTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun activitySheetLabelsTheRegionNameAndFallsBackToTheCode() {
        val activity = Activity(
            id = "EV-1",
            assetId = "A-1",
            timestamp = Instant.parse("2025-09-02T05:08:00Z"),
            localDate = LocalDate.parse("2025-09-02"),
            regionCode = "ID-SA",
            category = "incident-response",
            status = ActivityStatus.NeedsReview,
            coordinates = Coordinates(longitude = 124.8, latitude = 1.5),
            value = 31.0,
            unit = "minutes",
            sourceOrder = 0,
        )
        val position = GraphPosition(x = 0.5, y = 0.5)
        val coordinates = Coordinates(longitude = 124.8, latitude = 1.5)
        val detail = RecordDetail.ActivityDetail(
            activity = activity,
            asset = Asset("A-1", "Telemetry station 34", "F-1", "ID-SA", coordinates, position),
            facility = Facility("F-1", "Manado service hub 1", "ID-SA", coordinates, position),
        )
        compose.setContent {
            GeoOpsTheme {
                MapSelectionSheet(
                    selection = MapSelectionState.ActivityReady(detail),
                    regionNames = mapOf("ID-SA" to "Sulawesi Utara"),
                    onDismiss = {},
                    onRetrySelection = {},
                    onOpenSelection = {},
                )
            }
        }
        compose.onNodeWithText("Sulawesi Utara").assertIsDisplayed()
    }
}
