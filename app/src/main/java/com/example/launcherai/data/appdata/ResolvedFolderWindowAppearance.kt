package com.example.launcherai.data.appdata

data class ResolvedFolderWindowAppearance(
        val isImmersive: Boolean,
        val showShadow: Boolean,
        val showCardBackground: Boolean,
        val alignBottom: Boolean,
        val isGridAutoLocked: Boolean,
        val isCornerRadiusEnabled: Boolean,
        val effectiveElevationDp: Float,
        val effectiveCornerRadiusDp: Float,
        val effectiveBackgroundAlpha: Int
    )