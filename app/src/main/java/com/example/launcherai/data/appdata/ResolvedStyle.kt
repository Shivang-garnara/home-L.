package com.example.launcherai.data.appdata

data class ResolvedStyle(
        val surface: Int,
        val cardFill: Int,
        val cardStroke: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accent: Int,
        val isLight: Boolean,
        val isDefaultDark: Boolean,
        val hasCustomText: Boolean,
        val hasCustomAccent: Boolean
    )