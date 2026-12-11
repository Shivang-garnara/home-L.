package com.example.launcherai.data.appdata

import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.Drawable

data class WidgetModel(
    val providerInfo: AppWidgetProviderInfo,
    val label: String,
    val appName: String,
    val packageName: String,
    val spanX: Int,
    val spanY: Int,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val previewDrawable: Drawable?,
    val description: String? = null,
    val isConfigurable: Boolean = false,
    val shortcutResolveInfo: android.content.pm.ResolveInfo? = null
)