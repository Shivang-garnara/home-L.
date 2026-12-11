package com.example.launcherai.data.appdata

import android.appwidget.AppWidgetProviderInfo
import com.example.launcherai.data.db.WorkspaceItemEntity

data class WorkspaceWidgetResolvedItem(
    val entity: WorkspaceItemEntity,
    val appWidgetId: Int,
    val providerInfo: AppWidgetProviderInfo?
)