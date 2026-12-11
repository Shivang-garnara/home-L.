package com.example.launcherai.data.appdata

data class RadialSlot(
        val left: Float,
        val top: Float,
        val size: Float
    ) {
        val right: Float get() = left + size
        val bottom: Float get() = top + size
        val centerX: Float get() = left + size / 2f
        val centerY: Float get() = top + size / 2f
    }