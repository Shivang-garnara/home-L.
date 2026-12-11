package com.example.launcherai.data.appdata

data class LauncherThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val iconShape: String,
    val surfaceColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val transparencyPercent: Int,
    val cornerRadiusDp: Int,
    val dockCornerPercent: Int,
    val nightMode: String // "SYSTEM", "LIGHT", "DARK"
)