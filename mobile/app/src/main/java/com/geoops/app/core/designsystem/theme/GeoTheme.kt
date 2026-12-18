package com.geoops.app.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.geoops.app.R

@OptIn(ExperimentalTextApi::class)
@Composable
fun GeoOpsTheme(content: @Composable () -> Unit) {
    val family = remember {
        FontFamily(
            listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
                Font(
                    R.font.plus_jakarta_sans,
                    weight = weight,
                    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
                )
            },
        )
    }
    val colorScheme = if (GeoPaletteState.isDark) darkColorScheme(
        primary = GeoLight.ActionPrimary,
        onPrimary = GeoLight.ActionOnPrimary,
        primaryContainer = GeoLight.SurfaceSubtle,
        onPrimaryContainer = GeoLight.TextPrimary,
        secondary = GeoLight.TextSecondary,
        onSecondary = GeoLight.SurfaceCanvas,
        secondaryContainer = GeoLight.SurfaceSubtle,
        onSecondaryContainer = GeoLight.TextPrimary,
        tertiary = GeoLight.VizSupport,
        onTertiary = GeoLight.SurfaceCanvas,
        tertiaryContainer = GeoLight.SurfaceSubtle,
        onTertiaryContainer = GeoLight.TextPrimary,
        background = GeoLight.SurfaceCanvas,
        onBackground = GeoLight.TextPrimary,
        surface = GeoLight.SurfacePanel,
        onSurface = GeoLight.TextPrimary,
        surfaceVariant = GeoLight.SurfaceSubtle,
        onSurfaceVariant = GeoLight.TextSecondary,
        surfaceTint = GeoLight.SurfaceCanvas,
        inverseSurface = GeoLight.TextPrimary,
        inverseOnSurface = GeoLight.SurfaceCanvas,
        error = GeoLight.TextPrimary,
        onError = GeoLight.SurfaceCanvas,
        errorContainer = GeoLight.SurfaceSubtle,
        onErrorContainer = GeoLight.TextPrimary,
        outline = GeoLight.BorderControl,
        outlineVariant = GeoLight.Divider,
        scrim = Color.Black.copy(alpha = 0.32f),
        surfaceBright = GeoLight.SurfacePanel,
        surfaceDim = GeoLight.SurfaceCanvas,
        surfaceContainer = GeoLight.SurfacePanel,
        surfaceContainerHigh = GeoLight.SurfacePanel,
        surfaceContainerHighest = GeoLight.SurfacePanel,
        surfaceContainerLow = GeoLight.SurfacePanel,
        surfaceContainerLowest = GeoLight.SurfacePanel,
    ) else lightColorScheme(
        primary = GeoLight.ActionPrimary,
        onPrimary = GeoLight.ActionOnPrimary,
        primaryContainer = GeoLight.SurfaceSubtle,
        onPrimaryContainer = GeoLight.TextPrimary,
        secondary = GeoLight.TextSecondary,
        onSecondary = GeoLight.SurfaceCanvas,
        secondaryContainer = GeoLight.SurfaceSubtle,
        onSecondaryContainer = GeoLight.TextPrimary,
        tertiary = GeoLight.VizSupport,
        onTertiary = GeoLight.SurfaceCanvas,
        tertiaryContainer = GeoLight.SurfaceSubtle,
        onTertiaryContainer = GeoLight.TextPrimary,
        background = GeoLight.SurfaceCanvas,
        onBackground = GeoLight.TextPrimary,
        surface = GeoLight.SurfacePanel,
        onSurface = GeoLight.TextPrimary,
        surfaceVariant = GeoLight.SurfaceSubtle,
        onSurfaceVariant = GeoLight.TextSecondary,
        surfaceTint = GeoLight.SurfaceCanvas,
        inverseSurface = GeoLight.TextPrimary,
        inverseOnSurface = GeoLight.SurfaceCanvas,
        error = GeoLight.TextPrimary,
        onError = GeoLight.SurfaceCanvas,
        errorContainer = GeoLight.SurfaceSubtle,
        onErrorContainer = GeoLight.TextPrimary,
        outline = GeoLight.BorderControl,
        outlineVariant = GeoLight.Divider,
        scrim = Color.Black.copy(alpha = 0.32f),
        surfaceBright = GeoLight.SurfacePanel,
        surfaceDim = GeoLight.SurfaceCanvas,
        surfaceContainer = GeoLight.SurfacePanel,
        surfaceContainerHigh = GeoLight.SurfacePanel,
        surfaceContainerHighest = GeoLight.SurfacePanel,
        surfaceContainerLow = GeoLight.SurfacePanel,
        surfaceContainerLowest = GeoLight.SurfacePanel,
    )
    val typography = Typography(
        headlineSmall = TextStyle(
            fontFamily = family,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.1).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        bodyLarge = TextStyle(fontFamily = family, fontSize = 16.sp, lineHeight = 24.sp),
        bodyMedium = TextStyle(fontFamily = family, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = family, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(
            fontFamily = family,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
        ),
        displaySmall = TextStyle(
            fontFamily = family,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            fontFeatureSettings = "tnum",
        ),
    )
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(GeoRadius.R0),
        small = RoundedCornerShape(GeoRadius.R4),
        medium = RoundedCornerShape(GeoRadius.R4),
        large = RoundedCornerShape(GeoRadius.R8),
        extraLarge = RoundedCornerShape(GeoRadius.R8),
    )
    val selectionColors = TextSelectionColors(
        handleColor = GeoLight.VizInk,
        backgroundColor = GeoLight.SurfaceSelected,
    )
    MaterialTheme(colorScheme = colorScheme, typography = typography, shapes = shapes) {
        CompositionLocalProvider(
            LocalContentColor provides GeoLight.TextPrimary,
            LocalTextSelectionColors provides selectionColors,
            content = content,
        )
    }
}
