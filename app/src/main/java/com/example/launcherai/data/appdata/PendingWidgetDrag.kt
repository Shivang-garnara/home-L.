package com.example.launcherai.data.appdata

data class PendingWidgetDrag(
        val providerInfo: android.appwidget.AppWidgetProviderInfo,
        val spanX: Int,
        val spanY: Int,
        val label: String,
        val previewBitmap: android.graphics.Bitmap
    )