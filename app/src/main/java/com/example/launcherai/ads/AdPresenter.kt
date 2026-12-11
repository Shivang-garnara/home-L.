package com.example.launcherai.ads

import android.app.Activity
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import com.example.launcherai.ads.bannerManager.BannerManager
import com.example.launcherai.R

object AdPresenter {

    fun showNativeSpalsh(
        activity: Activity,
        container: FrameLayout
    ) {
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.native_small_splash,
            AdSDKPref.NATIVE_SPLASH,
            AdSDKPref.NATIVE_SPLASH,
            R.string.native_splash_h,
            R.string.native_splash_all
        )
    }

    fun showNativeLanguageOne(
        activity: Activity,
        container: FrameLayout
    ) {
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.layout_native_ad_large,
            AdSDKPref.NATIVE_LANGUAGE_1,
            AdSDKPref.NATIVE_LANGUAGE_1,
            R.string.native_language1_first_open_h,
            R.string.native_language1_first_open_all
        )
    }

    fun showNativeLanguageTwo(
        activity: Activity,
        container: FrameLayout
    ) {
        Log.e("TAG123", "showNativeLanguageTwo: call")
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.layout_native_ad_large,
            AdSDKPref.NATIVE_LANGUAGE_2,
            AdSDKPref.NATIVE_LANGUAGE_2,
            R.string.native_language_dup2_first_open_h,
            R.string.native_language_dup2_first_open_all
        )
    }

    fun showNativeOnBoarding4(
        activity: Activity,
        container: FrameLayout
    ) {
        Log.e("TAG123", "showNativeOnBoarding1: call")
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.layout_native_ad_large,
            AdSDKPref.NATIVE_ONBOARDING_4,
            AdSDKPref.NATIVE_ONBOARDING_4,
            R.string.native_onboarding4_first_open_m,
            R.string.native_onboarding4_first_open_all
        )
    }

    fun showNativeOnBoarding1(
        activity: Activity,
        container: FrameLayout
    ) {
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.layout_native_ad_large,
            AdSDKPref.NATIVE_ONBOARDING_1,
            AdSDKPref.NATIVE_ONBOARDING_1,
            R.string.native_onboarding1_first_open_m,
            R.string.native_onboarding1_first_open_all
        )
    }

    fun showNativeFull1(
        activity: Activity,
        container: FrameLayout
    ) {
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.layout_native_ad_full_screen,
            AdSDKPref.NATIVE_ONBOARDING_FULL_1,
            AdSDKPref.NATIVE_ONBOARDING_FULL_1,
            R.string.native_onboarding1full_first_open_m,
            R.string.native_onboarding1full_first_open_all
        )
    }

    fun showNativeFull2(
        activity: Activity,
        container: FrameLayout
    ) {
        loadAndShowNativeAd(
            activity,
            container,
            R.layout.layout_native_ad_full_screen,
            AdSDKPref.NATIVE_ONBOARDING_FULL_2,
            AdSDKPref.NATIVE_ONBOARDING_FULL_2,
            R.string.native_onboarding2full_first_open_m,
            R.string.native_onboarding2full_first_open_all
        )
    }

    fun showNativeAll(
        activity: Activity,
        container: FrameLayout,
        eventKey: String = AdSDKPref.IN_APP_NATIVE,
        layoutResId: Int = R.layout.layout_native_ad_medium
    ) {
        Log.e("TAG123", "showNativeAll: calllll")
        loadAndShowNativeAd(
            activity,
            container,
            layoutResId,
            AdSDKPref.IN_APP_NATIVE,
            eventKey,
            R.string.in_app_native_m,
            R.string.in_app_native
        )
    }

    fun showNativeSmall(
        activity: Activity,
        container: FrameLayout,
        eventKey: String = AdSDKPref.IN_APP_NATIVE
    ) {
        showNativeAll(
            activity = activity,
            container = container,
            eventKey = eventKey,
            layoutResId = R.layout.native_small_splash
        )
    }

    fun loadBannerAll(activity: Activity, bannerView: View) {
        BannerManager.showBanner(
            activity = activity,
            onOffTag = AdSDKPref.IN_APP_BANNER,
            bannerView = bannerView,
            adsID = activity.getString(R.string.in_app_banner),
            highAdsId = activity.getString(R.string.in_app_banner_m)
        )
    }
}
