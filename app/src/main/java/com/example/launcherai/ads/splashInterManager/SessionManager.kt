package com.example.launcherai.ads.splashInterManager

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.ads.core.AppLogger

object SessionManager {

    private const val SESSION_GAP_MS = 30 * 60 * 1000L
    const val SESSION_BACKGROUND_TIME = "session_background_time"

    fun registerLifecycleCallbacks(app: Application) {
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {

            private var startedCount = 0

            override fun onActivityStarted(activity: Activity) {
                startedCount++
                if (startedCount == 1) {
                    onAppForeground(app)
                }
            }

            override fun onActivityStopped(activity: Activity) {
                startedCount--
                if (startedCount == 0) {
                    onAppBackground(app)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    fun onAppForeground(app: Application) {
        val pref = AdSDKPref.getInstance(app)

        val currentSession = pref.getInt(AdSDKPref.SESSION_COUNT, 0)
        val backgroundAt = pref.getLong(SESSION_BACKGROUND_TIME, 0L)
        val now = System.currentTimeMillis()

        val isFirstLaunch = currentSession == 0
        val isSecondOpen = currentSession == 1
        val gapExceeded = backgroundAt > 0L && (now - backgroundAt) >= SESSION_GAP_MS

        when {
            isFirstLaunch -> {
                val newSession = currentSession + 1
                pref.putInt(AdSDKPref.SESSION_COUNT, newSession)
                AppLogger.d("SessionManager → First launch → Session: $newSession")
            }
            isSecondOpen -> {
                val newSession = currentSession + 1
                pref.putInt(AdSDKPref.SESSION_COUNT, newSession)
                AppLogger.d("SessionManager → Second open → Session: $newSession")
            }
            gapExceeded -> {
                val newSession = currentSession + 1
                pref.putInt(AdSDKPref.SESSION_COUNT, newSession)
                AppLogger.d("SessionManager → Gap exceeded → Session updated: $newSession")
            }
            else -> {
                AppLogger.d("SessionManager → Same session: $currentSession (gap not exceeded)")
            }
        }
    }

    fun onAppBackground(app: Application) {
        val pref = AdSDKPref.getInstance(app)
        pref.putLong(SESSION_BACKGROUND_TIME, System.currentTimeMillis())
        AppLogger.d("SessionManager → Background time saved")
    }

    fun getCurrentSession(context: Context): Int {
        return AdSDKPref.getInstance(context.applicationContext)
            .getInt(AdSDKPref.SESSION_COUNT, 0)
    }
}
