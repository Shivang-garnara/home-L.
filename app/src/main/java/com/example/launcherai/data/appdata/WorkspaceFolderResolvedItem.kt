package com.example.launcherai.data.appdata

import com.example.launcherai.data.db.WorkspaceItemEntity

data class WorkspaceFolderResolvedItem(
    val entity: WorkspaceItemEntity,
    val title: String,
    val children: List<WorkspaceResolvedItem>
)