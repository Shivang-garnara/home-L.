package com.example.launcherai.data.appdata

import android.graphics.drawable.Drawable

data class ExternalShortcutConfigRow(
    val scTitle: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable?
) : PickerRow(scTitle)
