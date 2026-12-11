package com.example.launcherai.data.appdata

data class ShortcutGroupRow(
    val group: ShortcutGroup,
    val childCount: Int
) : PickerRow(group.title)
