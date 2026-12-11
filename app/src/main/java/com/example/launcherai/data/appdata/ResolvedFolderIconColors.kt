package com.example.launcherai.data.appdata

data class ResolvedFolderIconColors(
        val color: Int,
        /** Transparency percentage 0 (opaque) .. 100 (fully transparent) for FolderIconRenderer. */
        val transparencyPercent: Int
    )