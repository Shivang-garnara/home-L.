package com.example.launcherai.data.appdata

import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.data.model.SmartFolderCategory

data class SmartFolderSyncPlan(
    val foldersToCreate: List<Pair<SmartFolderCategory, List<AppInfo>>> = emptyList(),
    val folderIdsToEnable: List<Long> = emptyList(),
    val folderIdsToDisable: List<Long> = emptyList(),
    val appsToAddByFolderId: Map<Long, List<AppInfo>> = emptyMap(),
    val markInitialSyncDone: Boolean = false
)