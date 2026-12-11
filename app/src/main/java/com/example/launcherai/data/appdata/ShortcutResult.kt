package com.example.launcherai.data.appdata

import android.content.Intent

data class ShortcutResult(
    val title: String,
    val subtitle: String,
    val intent: Intent
)