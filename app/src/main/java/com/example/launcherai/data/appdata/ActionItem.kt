package com.example.launcherai.data.appdata

import com.example.launcherai.gestures.NovaAction

data class ActionItem(
    val action: NovaAction,
    val title: String,
    val subtitle: String,
    val iconRes: Int
    )