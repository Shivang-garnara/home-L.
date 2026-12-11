package com.example.launcherai.ads

import android.app.Activity
import android.view.View
import android.widget.FrameLayout
import com.ads.qtonz.ads.NativeAds
import com.ads.qtonz.funtion.AdCallback
import com.example.launcherai.R
import com.google.android.gms.ads.LoadAdError

fun loadAndShowNativeAd(
    activity: Activity,
    container: FrameLayout,
    adLayout: Int,
    onOffKey: String,
    eventKey: String,
    vararg adResIds: Int
) {
    val adIds = ArrayList<String>()

    adResIds.forEach { resId ->
        val adId = activity.getString(resId).trim()
        if (adId.isNotEmpty()) {
            adIds.add(adId)
        }
    }

    val adsOnOff = AdSDKPref.getInstance(activity)
        .getString(onOffKey, "1")
        .equals("1", ignoreCase = true)

    if (!adsOnOff) {
        container.removeAllViews()
        container.visibility = View.GONE
        return
    }

    // Show matching shimmer skeleton while ad loads
    try {
        val shimmerRes = getShimmerLayoutForAd(adLayout)
        val shimmerView = activity.layoutInflater.inflate(shimmerRes, container, false)
        container.removeAllViews()
        container.addView(shimmerView)
        container.visibility = View.VISIBLE
    } catch (e: Exception) {
        e.printStackTrace()
    }

    NativeAds.INSTANCE.loadNative(
        activity,
        adLayout,
        container,
        eventKey,
        adIds,
        adsOnOff,
        object : AdCallback() {
            override fun onAdFailedToLoad(error: LoadAdError?) {
                super.onAdFailedToLoad(error)
                activity.runOnUiThread {
                    if (container.childCount > 0 && container.findViewById<View>(R.id.native_ad_view) == null) {
                        container.removeAllViews()
                        container.visibility = View.GONE
                    }
                }
            }
        }
    )
}

/**
 * Returns the matching shimmer skeleton layout resource for a given native ad layout.
 */
fun getShimmerLayoutForAd(adLayout: Int): Int {
    return when (adLayout) {
        R.layout.native_small_splash -> R.layout.shimmer_native_small_splash
        R.layout.layout_native_ad_large -> R.layout.shimmer_layout_native_ad_large
        R.layout.layout_native_ad_medium -> R.layout.shimmer_layout_native_ad_medium
        R.layout.layout_native_ad_full_screen -> R.layout.shimmer_layout_native_ad_full_screen
        else -> R.layout.shimmer_layout_native_ad_large
    }
}
