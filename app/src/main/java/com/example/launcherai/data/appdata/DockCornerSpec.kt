package com.example.launcherai.data.appdata

import com.example.launcherai.data.enums.DockCornerShape

data class DockCornerSpec(
    val radiusPercent: Int = 20,
    val shape: DockCornerShape = DockCornerShape.ROUND
)