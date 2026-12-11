package com.example.launcherai.data.repository

import com.example.launcherai.data.appdata.WorkspaceGridConfig as AppDataWorkspaceGridConfig

typealias WorkspaceGridConfig = AppDataWorkspaceGridConfig

sealed class GridChangeResult {
    object Success : GridChangeResult()
    data class Failure(val reason: String) : GridChangeResult()
}
