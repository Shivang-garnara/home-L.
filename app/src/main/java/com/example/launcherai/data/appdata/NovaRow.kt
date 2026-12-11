package com.example.launcherai.data.appdata

import com.example.launcherai.gestures.NovaAction

data class NovaRow(
    val action: NovaAction,
    val iconRes: Int,
    val tintIcon: Boolean
) : PickerRow(action.title)
