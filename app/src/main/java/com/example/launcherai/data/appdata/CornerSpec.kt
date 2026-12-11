package com.example.launcherai.data.appdata

data class CornerSpec(
            val labelId: Int,
            val iconId: Int,
            val valueId: Int,
            val minusId: Int,
            val seekId: Int,
            val plusId: Int,
            val modeId: Int,
            val prefValKey: String,
            val prefModeKey: String,
            var value: Int = 0,
            var mode: String = "Crop"
        )