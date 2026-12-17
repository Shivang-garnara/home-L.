package com.example.launcherai

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Bundle
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import com.ads.qtonz.admob.Admob
import com.ads.qtonz.admob.AppOpenManager
import com.ads.qtonz.ads.QtonzAd
import com.ads.qtonz.config.AdjustConfig
import com.ads.qtonz.config.QtonzAdConfig
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.ads.core.AppLogger
import com.example.launcherai.ads.splashInterManager.SessionManager
import com.example.launcherai.data.db.LauncherDatabase
import com.example.launcherai.data.repository.WorkspaceRepository
import com.example.launcherai.receiver.PackageMonitorReceiver
import com.example.launcherai.ui.OnboardingActivity
import com.example.launcherai.ui.SelectLanguageActivity
import com.example.launcherai.ui.SplashActivity
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.Locale

class LauncherApplication : Application() {
    var isDebugBuild = false

    private var firebaseRemoteConfig: FirebaseRemoteConfig? = null
    private var firebaseAnalytics: FirebaseAnalytics? = null
    var shouldShowResumeAd: Boolean = true
    var shouldSuppressAds: Boolean = false
    private val TAG = "LauncherApplication"
    lateinit var database: LauncherDatabase
        private set

    lateinit var repository: WorkspaceRepository
        private set

    private var packageReceiver: PackageMonitorReceiver? = null
    private var launcherAppsCallback: LauncherApps.Callback? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        firebaseAnalytics = FirebaseAnalytics.getInstance(this)
        firebaseRemoteConfig = FirebaseRemoteConfig.getInstance()

        if (isDebugBuild) {
            val configSettings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(0)
                .build()
            firebaseRemoteConfig?.setConfigSettingsAsync(configSettings)
        }
        firebaseRemoteConfig?.fetchAndActivate()?.addOnCompleteListener { fetchTask ->
            if (fetchTask.isSuccessful) {
                updateRemoteConfigValues()
                Log.d(TAG, "Firebase Remote Config fetch and activate successful")
            } else {
                Log.d(TAG, "Firebase Remote Config fetch and activate failed")
            }
        }

        initializeAds()

        SessionManager.registerLifecycleCallbacks(this)


        database = LauncherDatabase.getInstance(this)
        repository = WorkspaceRepository(this, database.workspaceDao())

        registerPackageMonitorReceiver()
        registerLauncherAppsCallback()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {
                a.window?.decorView?.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
                a.window?.decorView?.textDirection = android.view.View.TEXT_DIRECTION_LTR
            }
            override fun onActivityStarted(a: android.app.Activity) {}
            override fun onActivityResumed(a: android.app.Activity) {
                a.window?.decorView?.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
                a.window?.decorView?.textDirection = android.view.View.TEXT_DIRECTION_LTR
                (a as? com.example.launcherai.base.BaseActivity<*>)?.forceLtrViewHierarchy(a.window?.decorView)
                com.example.launcherai.ui.LauncherSettingsThemeApplier.applyIfSettingsActivity(a)
            }
            override fun onActivityPaused(a: android.app.Activity) {}
            override fun onActivityStopped(a: android.app.Activity) {}
            override fun onActivitySaveInstanceState(a: android.app.Activity, b: android.os.Bundle) {}
            override fun onActivityDestroyed(a: android.app.Activity) {}
        })
    }

    private fun registerPackageMonitorReceiver() {
        packageReceiver = PackageMonitorReceiver { repository }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        registerReceiver(packageReceiver, filter)
    }

    private fun registerLauncherAppsCallback() {
        val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) {
                CoroutineScope(Dispatchers.IO).launch {
                    repository.onPackageAdded(packageName)
                }
            }

            override fun onPackageRemoved(packageName: String, user: UserHandle) {
                CoroutineScope(Dispatchers.IO).launch {
                    repository.onPackageRemoved(packageName, false)
                }
            }

            override fun onPackageChanged(packageName: String, user: UserHandle) {
                CoroutineScope(Dispatchers.IO).launch {
                    repository.onPackageChanged(packageName)
                }
            }

            override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
                CoroutineScope(Dispatchers.IO).launch {
                    if (!replacing) {
                        packageNames.forEach { repository.onPackageAdded(it) }
                    }
                }
            }

            override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {}
        }
        launcherAppsCallback = callback
        launcherApps.registerCallback(callback)
    }

    override fun onTerminate() {
        super.onTerminate()
        packageReceiver?.let {
            unregisterReceiver(it)
        }
        launcherAppsCallback?.let {
            val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            launcherApps?.unregisterCallback(it)
        }
    }

    private fun initializeAds() {
        val adEnvironment =
            if (isDebugBuild) QtonzAdConfig.ENVIRONMENT_DEVELOP else QtonzAdConfig.ENVIRONMENT_PRODUCTION
        val qtonzAdConfig = QtonzAdConfig(this, adEnvironment)
        val adjustConfig = AdjustConfig(true, getString(R.string.adjust_token))

        qtonzAdConfig.adjustConfig = adjustConfig
        qtonzAdConfig.facebookClientToken = getString(R.string.facebook_client_token)
        qtonzAdConfig.adjustTokenTiktok = getString(R.string.tiktok_token)
        qtonzAdConfig.appFlayerToken = getString(R.string.app_flayer_token)
        qtonzAdConfig.isAppFlayerDebug = isDebugBuild
        qtonzAdConfig.idAdResume = getString(R.string.open_app_resume_h)
        AppOpenManager.getInstance().appResumeAdIdNormalFloor =
            getString(R.string.open_app_resume_all)

        if (isDebugBuild) {
            val androidDeviceId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID)
            val testDeviceId = calculateMd5Hash(androidDeviceId).uppercase(Locale.getDefault())
            qtonzAdConfig.listDeviceTest.add(testDeviceId)
        }

        QtonzAd.getInstance().init(this, qtonzAdConfig)
        Admob.getInstance().setDisableAdResumeWhenClickAds(false)

        Admob.getInstance().setOpenActivityAfterShowInterAds(false)

        AppOpenManager.getInstance().setEnableScreenContentCallback(true)
        AppOpenManager.getInstance().disableAppResumeWithActivity(SplashActivity::class.java)
        AppOpenManager.getInstance().disableAppResumeWithActivity(SelectLanguageActivity::class.java)
        AppOpenManager.getInstance().disableAppResumeWithActivity(OnboardingActivity::class.java)
        AppOpenManager.getInstance().disableAppResumeWithActivity(MainActivity::class.java)
        AppOpenManager.getInstance().isLoadAndShowAdAppopen = true
        AppOpenManager.getInstance().appOpenTimeOut = 8000L

    }

    private fun updateRemoteConfigValues() {
        firebaseRemoteConfig?.let { remoteConfigInstance ->
            val remoteConfigAdKeys = AdSDKPref.remoteConfig
            remoteConfigAdKeys.forEach { remoteConfigKey ->
                val remoteConfigValue = remoteConfigInstance.getString(remoteConfigKey)
//                AdSDKPref.getInstance(this).putString(remoteConfigKey, remoteConfigValue)
                AdSDKPref.getInstance(this).putString(remoteConfigKey, "0")
                AppLogger.d("RemoteConfig Banner Key → $remoteConfigKey = $remoteConfigValue")
            }
        }

    }
    fun calculateMd5Hash(inputText: String): String {
        try {
            val md5Digest = MessageDigest.getInstance("MD5")
            md5Digest.update(inputText.toByteArray())
            val digestBytes = md5Digest.digest()

            val hexDigest = StringBuffer()
            for (i in digestBytes.indices) {
                var hexByte = Integer.toHexString(0xFF and digestBytes[i].toInt())
                while (hexByte.length < 2) hexByte = "0$hexByte"
                hexDigest.append(hexByte)
            }
            return hexDigest.toString()
        } catch (_: NoSuchAlgorithmException) {
        }
        return ""
    }

    fun logAnalyticsEvent(event: String, bundle: Bundle?) {
        Log.d("NewEventRegister", "event = $event")
        try {
            if (firebaseAnalytics != null) {
                firebaseAnalytics!!.logEvent(event, bundle)
            } else {
                firebaseAnalytics = FirebaseAnalytics.getInstance(this)
                firebaseAnalytics!!.logEvent(event, bundle)
            }
        } catch (exception: Exception) {
            Log.d("NewEventRegister", "EventRegister Exception: ", exception)
            exception.printStackTrace()
        }
    }

    companion object {
        lateinit var instance: LauncherApplication
            private set
    }

}
