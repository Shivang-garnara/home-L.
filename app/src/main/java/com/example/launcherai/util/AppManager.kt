package com.example.launcherai.util

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.example.launcherai.R
import com.example.launcherai.data.model.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object AppManager {

    suspend fun getInstalledApps(context: Context): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val apps = mutableListOf<AppInfo>()
        for (info in resolveInfos) {
            val label = info.loadLabel(pm).toString()
            val packageName = info.activityInfo.packageName
            val activityName = info.activityInfo.name
            val icon = try {
                val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                val preferLegacy71 = prefs.getBoolean("key_android_71_icons", false)
                var resolvedIcon: android.graphics.drawable.Drawable? = null
                if (preferLegacy71) {
                    try {
                        val roundIconField = info.activityInfo.applicationInfo.javaClass.getField("roundIcon")
                        val roundIconResId = roundIconField.getInt(info.activityInfo.applicationInfo)
                        if (roundIconResId != 0) {
                            resolvedIcon = pm.getResourcesForApplication(info.activityInfo.applicationInfo)
                                .getDrawable(roundIconResId, null)
                        }
                    } catch (e: Exception) {
                        // roundIcon not available or failed
                    }
                }
                resolvedIcon ?: info.loadIcon(pm)
            } catch (e: Exception) {
                pm.defaultActivityIcon
            }

            val category = resolveCategory(
                appInfo = info.activityInfo.applicationInfo,
                packageName = packageName,
                activityName = activityName,
                label = label
            )

            // Exclude self from launcher list if desired, or keep
            apps.add(AppInfo(
                label = label,
                packageName = packageName,
                activityName = activityName,
                icon = icon,
                isSystem = (info.activityInfo.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0,
                category = category
            ))
        }

        apps.sortBy { it.label.lowercase() }
        apps
    }

    fun resolveCategory(
        appInfo: android.content.pm.ApplicationInfo,
        packageName: String,
        activityName: String = "",
        label: String = ""
    ): String {
        val rawCategory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appInfo.category
        } else {
            -1
        }
        return com.example.launcherai.data.model.SmartCategoryHelper.resolveAppCategoryName(
            appCategoryInt = rawCategory,
            packageName = packageName,
            activityName = activityName,
            label = label
        )
    }

    fun launchApp(context: Context, app: AppInfo, sourceView: View? = null) {
        try {
            val intent = if (!app.intentUri.isNullOrBlank()) {
                try {
                    Intent.parseUri(app.intentUri, Intent.URI_INTENT_SCHEME).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                } catch (_: Exception) {
                    try {
                        Intent.parseUri(app.intentUri, 0).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            } else null

            val finalIntent = intent ?: if (app.packageName.isNotBlank()) {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (launchIntent != null && app.activityName.isNotBlank()) {
                    launchIntent.setClassName(app.packageName, app.activityName)
                }
                launchIntent ?: Intent().apply {
                    if (app.packageName.isNotBlank() && app.activityName.isNotBlank()) {
                        setClassName(app.packageName, app.activityName)
                    } else if (app.packageName.isNotBlank()) {
                        setPackage(app.packageName)
                    }
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else null

            if (finalIntent != null) {
                val optsBundle = buildLaunchOptions(context, sourceView)
                if (optsBundle != null) {
                    context.startActivity(finalIntent, optsBundle)
                } else {
                    context.startActivity(finalIntent)
                }
            } else {
                Toast.makeText(context, context.getString(R.string.toast_cannot_launch_app, app.label), Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_cannot_launch_app, app.label), Toast.LENGTH_SHORT).show()
        }
    }

    fun buildLaunchOptions(context: Context, sourceView: View?): Bundle? {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("key_disable_animations", false)) {
            return ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
        }
        val anim = prefs.getString("key_app_animation", "System default") ?: "System default"
        return when (anim.lowercase(Locale.ROOT)) {
            "zoom" -> {
                if (sourceView != null && sourceView.width > 0 && sourceView.height > 0) {
                    ActivityOptions.makeScaleUpAnimation(sourceView, 0, 0, sourceView.width, sourceView.height).toBundle()
                } else {
                    ActivityOptions.makeCustomAnimation(context, R.anim.blink_enter, R.anim.blink_exit).toBundle()
                }
            }
            "slide up" -> ActivityOptions.makeCustomAnimation(context, R.anim.slide_up_in, R.anim.slide_up_out).toBundle()
            "blink" -> ActivityOptions.makeCustomAnimation(context, R.anim.blink_enter, R.anim.blink_exit).toBundle()
            "system", "system default", "adaptive icon", "circle", "reveal" -> {
                if (sourceView != null && sourceView.width > 0 && sourceView.height > 0) {
                    ActivityOptions.makeClipRevealAnimation(sourceView, 0, 0, sourceView.width, sourceView.height).toBundle()
                } else null
            }
            else -> null
        }
    }

    fun launchSystemAction(context: Context, action: String) {
        try {
            val intent = when (action) {
                "phone" -> Intent(Intent.ACTION_DIAL)
                "messages" -> Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_MESSAGING) }
                "browser" -> Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_APP_BROWSER) }
                "camera" -> Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                "settings" -> Intent(android.provider.Settings.ACTION_SETTINGS)
                else -> null
            }
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_action_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppDetails(context: Context, packageName: String) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_app_info_unavailable), Toast.LENGTH_SHORT).show()
        }
    }

    fun uninstallApp(context: Context, packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.toast_uninstall_unavailable), Toast.LENGTH_SHORT).show()
        }
    }
}
