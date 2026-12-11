package com.example.launcherai.data.appdata

data class WorkspaceGridConfig(
    val cols: Int = DEFAULT_COLS,
    val rows: Int = DEFAULT_ROWS
) {
    companion object {
        const val DEFAULT_COLS = 5
        const val DEFAULT_ROWS = 6
        const val MIN_COLS = 3
        const val MAX_COLS = 12
        const val MIN_ROWS = 3
        const val MAX_ROWS = 12
    }
}