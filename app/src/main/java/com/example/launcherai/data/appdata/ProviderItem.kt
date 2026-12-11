package com.example.launcherai.data.appdata

data class ProviderItem(
        val name: String,
        var enabled: Boolean,
        val hasInfo: Boolean = false
    )