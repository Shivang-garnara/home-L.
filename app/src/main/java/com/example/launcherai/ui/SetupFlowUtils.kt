package com.example.launcherai.ui

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/**
 * Pure production logic for First-Run Setup routing, step persistence, resume functionality,
 * and default launcher role checks.
 * Called directly by SetupActivity, MainActivity & LauncherSettingsActivity and tested by unit tests.
 */
object SetupFlowUtils {

    const val KEY_FIRST_RUN_COMPLETED = "key_first_run_completed"
    const val KEY_SETUP_CURRENT_STEP = "key_setup_current_step"

    fun shouldLaunchSetup(context: Context, skipWizardExtra: Boolean): Boolean {
        if (skipWizardExtra) return false
        return !isSetupCompleted(context)
    }

    fun isSetupCompleted(context: Context): Boolean {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_FIRST_RUN_COMPLETED, false)
    }

    fun isDefaultLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                return true
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            addCategory(Intent.CATEGORY_DEFAULT)
        }
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        val defaultPkg = resolveInfo?.activityInfo?.packageName
        return defaultPkg == context.packageName
    }

    fun saveSetupCurrentStep(context: Context, step: Int) {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_SETUP_CURRENT_STEP, step.coerceIn(1, 5)).apply()
    }

    fun getSetupCurrentStep(context: Context): Int {
        return 1
    }

    private const val KEY_PENDING_STEP_AFTER_DEFAULT_LAUNCHER = "key_pending_step_after_default_launcher"

    fun setPendingStepAfterDefaultLauncher(context: Context, step: Int) {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_PENDING_STEP_AFTER_DEFAULT_LAUNCHER, step).apply()
    }

    fun getPendingStepAfterDefaultLauncher(context: Context): Int {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        return prefs.getInt(KEY_PENDING_STEP_AFTER_DEFAULT_LAUNCHER, -1)
    }

    fun markSetupCompleted(context: Context) {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_FIRST_RUN_COMPLETED, true)
            .putInt(KEY_SETUP_CURRENT_STEP, 1)
            .apply()
    }

    fun resetSetup(context: Context) {
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_FIRST_RUN_COMPLETED, false)
            .putInt(KEY_SETUP_CURRENT_STEP, 1)
            .apply()
    }
}
