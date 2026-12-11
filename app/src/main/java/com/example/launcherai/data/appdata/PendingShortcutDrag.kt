package com.example.launcherai.data.appdata

data class PendingShortcutDrag(
        val label: String,
        val previewBitmap: android.graphics.Bitmap,
        val resolveInfo: android.content.pm.ResolveInfo? = null,
        val builtInAction: com.example.launcherai.widgets.WidgetPickerDialog.BuiltInAction? = null
    )