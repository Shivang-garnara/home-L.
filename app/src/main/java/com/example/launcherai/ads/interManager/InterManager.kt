package com.example.launcherai.ads.interManager

import android.app.Activity
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.ads.qtonz.ads.PreloadInterAds
import com.ads.qtonz.ads.PreloadInterAds.loadInterAds
import com.ads.qtonz.ads.SmartInterAdLoader
import com.ads.qtonz.funtion.AdCallback
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.ads.AdsConfig
import com.example.launcherai.ads.splashInterManager.SplashInterManager
import com.example.launcherai.LauncherApplication.Companion.instance
import com.example.launcherai.R
import com.example.launcherai.ads.OpenAdChecker
import com.google.android.gms.ads.AdError

object InterManager {

    private const val TAG = "InterManager"

    fun setClickCount(activity: Activity) {
        val count = AdSDKPref.getInstance(activity.applicationContext)
            .getString(AdSDKPref.INTER_CLICK_COUNT, AdsConfig.DEFAULT_INTER_CLICK_COUNT)
        val parsed = count.trim().toIntOrNull()
            ?: AdsConfig.DEFAULT_INTER_CLICK_COUNT.toIntOrNull()
            ?: 4
        clickCount = parsed
        currentClick = parsed
        Log.d(TAG, "setClickCount: clickCount=$clickCount, currentClick=$currentClick")
    }

    private var clickCount = 4
    private var currentClick = 0

    fun updateCount() {
        currentClick++
        Log.d(TAG, "updateCount: currentClick incremented to $currentClick")
    }

    fun showInterAd(
        activity: AppCompatActivity,
        onNextAction: () -> Unit
    ) {
        Log.d(TAG, "showInterAd: called, currentClick=$currentClick, clickCount=$clickCount, iNotshowAd=${instance.shouldSuppressAds}")

        if (instance.shouldSuppressAds) {
            Log.d(TAG, "showInterAd: iNotshowAd=true -> skipping ad, resetting flag, invoking onNextAction()")
            instance.shouldSuppressAds = false
            onNextAction()
            return
        }

        if (SmartInterAdLoader.interstitialAd != null) {
            Log.d(TAG, "showInterAd: preloaded SmartInterAdLoader.interstitialAd found -> showing via SplashInterManager")
            instance.shouldShowResumeAd = false
            OpenAdChecker.checkAndShowAppOpenAd(activity)
            SplashInterManager.showInterAd(
                activity = activity,
                onFinish = {
                    Log.d(TAG, "showInterAd: SplashInterManager.showInterAd onFinish -> isResumeAdShow=true, invoking onNextAction()")
                    instance.shouldShowResumeAd = true
                    OpenAdChecker.checkAndShowAppOpenAd(activity)
                    onNextAction()
                }
            )
            return
        }

        if (currentClick >= clickCount) {
            Log.d(TAG, "showInterAd: click threshold reached ($currentClick >= $clickCount) -> attempting to show interstitial")

            instance.shouldShowResumeAd = false
            OpenAdChecker.checkAndShowAppOpenAd(activity)
            Log.d(TAG, "showInterAd: OpenAdChecker.checkAndShowAppOpenAd called")

            PreloadInterAds.showInterAd(activity, {
                Log.d(TAG, "showInterAd: PreloadInterAds.showInterAd success callback -> resetting currentClick=1, isResumeAdShow=true, invoking onNextAction()")
                currentClick = 1
                instance.shouldShowResumeAd = true
                OpenAdChecker.checkAndShowAppOpenAd(activity)
                onNextAction()
            }, object : AdCallback() {
                override fun onAdFailedToShow(adError: AdError?) {
                    super.onAdFailedToShow(adError)
                    instance.shouldShowResumeAd = true
                    OpenAdChecker.checkAndShowAppOpenAd(activity)
                    onNextAction()
                }

                override fun onAdClosed() {
                    super.onAdClosed()
                    instance.shouldShowResumeAd = true
                    OpenAdChecker.checkAndShowAppOpenAd(activity)
                }
            })

        } else {
            Log.d(TAG, "showInterAd: click threshold not reached ($currentClick < $clickCount) -> invoking onNextAction() directly and incrementing currentClick")
            onNextAction()
            currentClick++
        }

    }

    fun preloadInterAd(activity: AppCompatActivity) {
        Log.e("TAG", "preloadInterAd: calllll")

        setClickCount(activity)

        val adIds = arrayListOf(
            activity.getString(R.string.in_app_inter_m),
            activity.getString(R.string.in_app_inter)
        )
        Log.d(TAG, "preloadInterAd: adIds=$adIds")

        val pref = AdSDKPref.getInstance(activity)
        val isAdOn = pref.getString(AdSDKPref.IN_APP_INTER, AdsConfig.AD_DEFAULT_VALUE) == "1"
        Log.d(TAG, "preloadInterAd: isAdOn=$isAdOn")

        if (!isAdOn) {
            Log.d(TAG, "preloadInterAd: ads disabled via pref -> aborting preload")
            return
        }

        Log.d(TAG, "preloadInterAd: calling loadInterAds()")
        loadInterAds(activity, adIds, AdCallback())
    }
}
