package com.example.launcherai.data.appdata

import android.graphics.drawable.Drawable

data class AppWidgetGroup(
    val packageName: String,
    val appName: String,
    val appIcon: Drawable?,
    val widgets: List<WidgetModel>,
    var isExpanded: Boolean = false
)