package com.geoops.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalTextApi::class)
@Composable
internal fun GeoOpsTheme(content: @Composable () -> Unit) {
    val family = remember {
        FontFamily(listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
            Font(
                R.font.plus_jakarta_sans,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        })
    }
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = GeoLight.ActionPrimary,
            onPrimary = GeoLight.ActionOnPrimary,
            secondary = GeoLight.TextSecondary,
            onSecondary = GeoLight.SurfaceCanvas,
            surface = GeoLight.SurfacePanel,
            onSurface = GeoLight.TextPrimary,
            surfaceVariant = GeoLight.SurfaceSubtle,
            onSurfaceVariant = GeoLight.TextSecondary,
            background = GeoLight.SurfaceCanvas,
            onBackground = GeoLight.TextPrimary,
            outline = GeoLight.BorderControl,
            outlineVariant = GeoLight.Divider,
            error = GeoLight.TextPrimary,
            onError = GeoLight.SurfaceCanvas,
        ),
        typography = Typography(
            headlineSmall = TextStyle(fontFamily = family, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
            bodyLarge = TextStyle(fontFamily = family, fontSize = 16.sp, lineHeight = 24.sp),
            bodyMedium = TextStyle(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp),
            labelLarge = TextStyle(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
        ),
        content = content,
    )
}
