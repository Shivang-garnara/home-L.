package com.example.launcherai.data.appdata

import com.example.launcherai.data.db.WorkspaceItemEntity
import com.example.launcherai.data.model.AppInfo

data class WorkspaceResolvedItem(
    val entity: WorkspaceItemEntity,
    val appInfo: AppInfo
)