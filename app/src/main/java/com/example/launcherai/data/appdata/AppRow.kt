package com.example.launcherai.data.appdata

import com.example.launcherai.data.model.AppInfo

data class AppRow(
    val appInfo: AppInfo,
    val subtitle: String?
) : PickerRow(appInfo.label)
