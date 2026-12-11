package com.example.launcherai.ads.bannerManager

import android.app.Activity
import android.view.View
import com.ads.qtonz.ads.QtonzAd
import com.ads.qtonz.billing.AppPurchase
import com.ads.qtonz.funtion.AdCallback
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.ads.AdsConfig
import com.example.launcherai.ads.core.AppLogger
import com.example.launcherai.ads.core.EventTracker
import com.google.android.gms.ads.LoadAdError

object BannerManager {

    fun showBanner(
        activity: Activity,
        onOffTag: String,
        bannerView: View,
        adsID: String,
        highAdsId: String? = null
    ) {

        if (!AdsConfig.ALL_ADS_ENABLE || AppPurchase.getInstance().isPurchased) {
            bannerView.visibility = View.GONE
            return
        }

        val pref = AdSDKPref.getInstance(activity.applicationContext)
        val adType = pref.getString(onOffTag, AdsConfig.ADS_BANNER_DEFAULT_TYPE)

        if (adType == "0") {
            AppLogger.d("Banner OFF")
            bannerView.visibility = View.GONE
            return
        }

        bannerView.visibility = View.VISIBLE

        fun loadAd(
            adId: String,
            isHigh: Boolean,
            allowFallback: Boolean
        ) {
            val callback = object : AdCallback() {

                override fun onAdLoaded() {
                    super.onAdLoaded()
                    EventTracker.adLoad(onOffTag)
                    AppLogger.d("${if (isHigh) "HIGH" else "NORMAL"} Banner Loaded")
                }

                override fun onAdClicked() {
                    super.onAdClicked()
                    EventTracker.adClick(onOffTag)
                }

                override fun onAdImpression() {
                    super.onAdImpression()
                    EventTracker.adDisplay(onOffTag)
                }

                override fun onAdFailedToLoad(error: LoadAdError?) {
                    super.onAdFailedToLoad(error)

                    EventTracker.adFailedToLoad(onOffTag)

                    AppLogger.e("${if (isHigh) "HIGH" else "NORMAL"} Banner Failed : ${error?.message}")

                    if (isHigh && allowFallback) {
                        AppLogger.d("Trying Normal Banner")
                        loadAd(
                            adId = adsID,
                            isHigh = false,
                            allowFallback = false
                        )
                    } else {
                        bannerView.visibility = View.GONE
                    }
                }
            }

            when (adType) {
                "1" -> {
                    QtonzAd.getInstance().loadBanner(
                        activity,
                        adId,
                        callback
                    )
                }

                "2" -> {
                    QtonzAd.getInstance().loadCollapsibleBanner(
                        activity,
                        adId,
                        "bottom",
                        callback
                    )
                }

                else -> {
                    bannerView.visibility = View.GONE
                }
            }
        }

        EventTracker.adRequest(onOffTag)

        if (!highAdsId.isNullOrEmpty()) {
            AppLogger.d("Loading High Banner First")
            loadAd(
                adId = highAdsId,
                isHigh = true,
                allowFallback = true
            )
        } else {
            AppLogger.d("Loading Normal Banner")
            loadAd(
                adId = adsID,
                isHigh = false,
                allowFallback = false
            )
        }
    }
}
