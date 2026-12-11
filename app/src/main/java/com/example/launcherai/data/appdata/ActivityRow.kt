package com.example.launcherai.data.appdata

import android.graphics.drawable.Drawable

data class ActivityRow(
    val activityTitle: String,
    val packageName: String,
    val className: String,
    val icon: Drawable?
) : PickerRow(activityTitle)
