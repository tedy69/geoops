package com.geoops.app.data.local.geo

import androidx.compose.ui.graphics.toArgb
import com.geoops.app.core.designsystem.theme.GeoLight
import java.util.Locale

internal object MapPalette {
    val canvas: String = GeoLight.MapCanvas.toHex()
    val land: String = GeoLight.MapLand.toHex()
    val boundary: String = GeoLight.MapBoundary.toHex()
    val densityLow: String = GeoLight.MapDensityLow.toHex()
    val densityMid: String = GeoLight.MapDensityMid.toHex()
    val densityHigh: String = GeoLight.MapDensityHigh.toHex()
    val ink: String = GeoLight.VizInk.toHex()
    val support: String = GeoLight.VizSupport.toHex()

    fun rgba(hex: String, alpha: Float): String {
        val value = hex.trim().removePrefix("#")
        if (value.length != 6) return hex
        val red = value.substring(0, 2).toInt(16)
        val green = value.substring(2, 4).toInt(16)
        val blue = value.substring(4, 6).toInt(16)
        return String.format(Locale.US, "rgba(%d, %d, %d, %.3f)", red, green, blue, alpha)
    }
}

internal fun androidx.compose.ui.graphics.Color.toHex(): String =
    String.format(Locale.US, "#%06X", 0xFFFFFF and toArgb())
