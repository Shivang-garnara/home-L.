package com.example.launcherai.data.appdata

import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable

 data class ActivityItem(
        val resolveInfo: ResolveInfo,
        val label: String,
        val activityName: String,
        val packageName: String,
        val icon: Drawable?
    )