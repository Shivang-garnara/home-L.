package com.example.launcherai.data.appdata

import android.graphics.drawable.Drawable

data class ShortcutGroup(
    val id: String,
    val title: String,
    val icon: Drawable?,
    val children: List<PickerRow>,
    val expanded: Boolean = false
)
