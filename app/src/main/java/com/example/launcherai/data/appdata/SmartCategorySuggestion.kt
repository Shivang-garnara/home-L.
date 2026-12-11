package com.example.launcherai.data.appdata

import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.data.model.SmartFolderCategory

data class SmartCategorySuggestion(
    val category: SmartFolderCategory,
    val matchingApps: List<AppInfo>,
    val existingDisabledFolderId: Long? = null
)