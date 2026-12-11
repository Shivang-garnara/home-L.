package com.example.launcherai.data.appdata

import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView

data class Swatch(
    val container: FrameLayout,
    val circle: View,
    val check: ImageView,
    val color: Int
        )