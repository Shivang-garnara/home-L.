package com.example.launcherai.data.appdata

import com.example.launcherai.ui.SurfaceStyleConfig

data class SurfaceStyle(
    val surfaceId: SurfaceStyleConfig.SurfaceId,
    val surfaceColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val textMinContrast: Int,
    val accentMinContrast: Int,
    val hasCustomSurface: Boolean,
    val hasCustomText: Boolean,
    val hasCustomAccent: Boolean
    ) {
        fun effectiveTextColor(): Int =
            SearchBarConfig.resolveContrastColor(textColor, surfaceColor, textMinContrast)

        fun effectiveAccentColor(): Int =
            SearchBarConfig.resolveContrastColor(accentColor, surfaceColor, accentMinContrast)
    }