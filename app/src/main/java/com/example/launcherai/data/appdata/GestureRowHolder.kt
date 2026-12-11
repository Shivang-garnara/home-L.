package com.example.launcherai.data.appdata

import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView

data class GestureRowHolder(
        val root: View,
        val title: TextView,
        val summary: TextView,
        val icon: ImageView,
        val gear: ImageButton
    )