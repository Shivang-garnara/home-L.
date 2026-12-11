package com.example.launcherai.ads.splashInterManager

import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.ads.qtonz.ads.SmartInterAdLoader
import com.ads.qtonz.funtion.AdCallback
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.ads.AdsConfig
import com.example.launcherai.ads.core.AppLogger
import com.example.launcherai.ads.core.EventTracker
import com.google.android.gms.ads.LoadAdError
import com.vividnex.ai.photo.editor.ads.splashInterManager.SplashInterIds

object SplashInterManager {

    private const val LOAD_TIMEOUT_MS = 15L

    fun loadAndShowSplashInterAd(
        activity: AppCompatActivity,
        onFinish: () -> Unit,
        onAdLoad: () -> Unit,
        onAdClosed: () -> Unit,
        onAdFailedToLoad: () -> Unit
    ) {
        val pref = AdSDKPref.getInstance(activity.applicationContext)
        val session = SessionManager.getCurrentSession(activity)

        AppLogger.d("SplashInterManager → Session: $session")

        val group = SessionGroup.from(session)
        AppLogger.d("SplashInterManager → Group: $group")

        val isAdEnabled = pref.getString(group.onOffKey, AdsConfig.AD_DEFAULT_VALUE) == "1"

        if (!isAdEnabled) {
            AppLogger.d("SplashInterManager → All toggles OFF → skip")
            onFinish()
            return
        }

        val ids = group.getIds(activity)

        val adIdList = buildAdIdList(
            highId = ids.highId,
            normalId = ids.normalId,
            extraId = ids.extraId,
            isAdEnabled = isAdEnabled
        )

        Log.d("SplashInterDetails", "--------------------------------------------------")
        Log.d("SplashInterDetails", "Current Session: $session")
        Log.d("SplashInterDetails", "Session Group: ${group.name}")
        Log.d("SplashInterDetails", "Ad Enabled: $isAdEnabled")
        Log.d("SplashInterDetails", "High Ad ID: ${ids.highId}")
        Log.d("SplashInterDetails", "Normal Ad ID (2_8_m): ${ids.normalId}")
        Log.d("SplashInterDetails", "Extra Ad ID: ${ids.extraId ?: "None"}")
        Log.d("SplashInterDetails", "Final adIdList passed to SDK: $adIdList")
        Log.d("SplashInterDetails", "--------------------------------------------------")

        Log.e("AdViewModel", "splash_inter_request")
        EventTracker.adCustomEvent("splash_inter_request")

        SmartInterAdLoader.loadAndShowSplash(
            activity,
            adIdList,
            LOAD_TIMEOUT_MS,
            onFinish = onFinish,
            adCallback = object : AdCallback() {

                override fun onAdLoaded() {
                    super.onAdLoaded()

                    val openCount = AdSDKPref.getInstance(activity)
                        .getInt(AdSDKPref.SESSION_COUNT, 0)

                    if (openCount >= 2) {
                        LauncherApplication.instance.shouldSuppressAds = true
                    }

                    AppLogger.d("SplashInterManager → Ad Loaded ✓")
                    EventTracker.adCustomEvent("splash_inter_load")
                    onAdLoad()
                }

                override fun onAdFailedToLoad(i: LoadAdError?) {
                    super.onAdFailedToLoad(i)
                    AppLogger.e("SplashInterManager → Failed: ${i?.message}")
                    EventTracker.adCustomEvent("splash_inter_failed_to_load")
                    onAdFailedToLoad()
                }

                override fun onAdClosed() {
                    super.onAdClosed()
                    AppLogger.d("SplashInterManager → Ad Closed ✓")
                    EventTracker.adCustomEvent("splash_inter_close")
                    onAdClosed()
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    EventTracker.adCustomEvent("splash_inter_display")
                }
            }
        )
    }

    fun showInterAd(
        activity: AppCompatActivity,
        onFinish: () -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            AppLogger.e("SplashInterManager → Activity invalid → skip show")
            onFinish()
            return
        }

        SmartInterAdLoader.showAdsSplashInater(activity, onFinish)
    }

    private fun buildAdIdList(
        highId: String,
        normalId: String,
        extraId: String?,
        isAdEnabled: Boolean,
    ): ArrayList<String> = arrayListOf<String>().apply {
        if (isAdEnabled) {
            add(highId)
            add(normalId)

            extraId?.let {
                if (it.isNotBlank()) {
                    add(it)
                }
            }
        }
    }

    private enum class SessionGroup(
        val onOffKey: String,
        val highResId: Int,
        val normalResId: Int,
        val extraResId: Int? = null
    ) {
        FIRST_OPEN(
            onOffKey = AdSDKPref.INTER_SPLASH,
            highResId = R.string.inter_splash_first_open_h,
            normalResId = R.string.inter_splash_first_open_all
        ),
        SESSION_2_8(
            onOffKey = AdSDKPref.INTER_SPLASH,
            highResId = R.string.inter_splash_session_2_8_h,
            normalResId = R.string.inter_splash_session_2_8_all
        ),
        SESSION_8_PLUS(
            onOffKey = AdSDKPref.INTER_SPLASH,
            highResId = R.string.inter_splash_session_8_plus_m,
            normalResId = R.string.inter_splash_session_8_plus_all
        );

        fun getIds(activity: AppCompatActivity) = SplashInterIds(
            highId = activity.getString(highResId),
            normalId = activity.getString(normalResId),
            extraId = extraResId?.let { activity.getString(it) }
        )

        companion object {
            fun from(session: Int): SessionGroup = when (session) {
                1 -> FIRST_OPEN
                in 2..8 -> SESSION_2_8
                else -> SESSION_8_PLUS
            }
        }
    }
}
