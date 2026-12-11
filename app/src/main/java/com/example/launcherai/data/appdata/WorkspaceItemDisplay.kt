package com.example.launcherai.data.appdata

import com.example.launcherai.data.db.WorkspaceItemEntity

sealed class WorkspaceItemDisplay {
    data class App(val item: WorkspaceResolvedItem) : WorkspaceItemDisplay()
    data class Folder(val folder: WorkspaceFolderResolvedItem) : WorkspaceItemDisplay()
    data class Widget(val widget: WorkspaceWidgetResolvedItem) : WorkspaceItemDisplay()

    val entity: WorkspaceItemEntity
        get() = when (this) {
            is App -> item.entity
            is Folder -> folder.entity
            is Widget -> widget.entity
        }
}