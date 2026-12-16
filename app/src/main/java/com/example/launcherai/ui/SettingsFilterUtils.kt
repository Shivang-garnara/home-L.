package com.example.launcherai.ui

object SettingsFilterUtils {

    fun matchesQuery(query: String, keywords: String): Boolean {
        val q = query.trim().lowercase()
        return q.isEmpty() || keywords.lowercase().contains(q)
    }

    fun shouldShowDefaultBanner(isDefaultLauncher: Boolean): Boolean {
        return !isDefaultLauncher
    }
}
