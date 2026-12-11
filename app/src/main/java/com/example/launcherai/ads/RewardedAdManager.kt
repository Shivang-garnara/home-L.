package com.example.launcherai.ads

import android.app.Activity
import android.widget.Toast
import com.ads.qtonz.ads.QtonzAd
import com.ads.qtonz.funtion.RewardCallback
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.google.android.gms.ads.rewarded.RewardItem

class RewardedAdManager {

    fun loadAndShowRewardAd(
        activity: Activity,
        onOffTag: String = AdSDKPref.REWARD_AD_ALL,
        adIdHigh: String = activity.getString(R.string.reward_ad_high),
        adId: String = activity.getString(R.string.reward_ad_all),
        onRewardEarned: (Boolean) -> Unit = {},
        onRewardAdClose: () -> Unit
    ) {
        val adsOnOff = AdSDKPref.getInstance(activity)
            .getString(onOffTag, "1")

        if (adsOnOff != "0") {
            LauncherApplication.instance.shouldShowResumeAd = false

            QtonzAd.getInstance().initLoadAndShowRewardAdsPriorityAlternate(
                activity,
                adIdHigh,
                adId,
                object : RewardCallback {

                    override fun onUserEarnedReward(p0: RewardItem?) {
                        onRewardEarned(true)
                    }

                    override fun onRewardedAdClosed() {
                        LauncherApplication.instance.shouldShowResumeAd = true
                        onRewardAdClose()
                    }

                    override fun onRewardedAdFailedToShow(p0: Int) {
                        Toast.makeText(
                            activity,
                            "Ad failed to show",
                            Toast.LENGTH_SHORT
                        ).show()

                        LauncherApplication.instance.shouldShowResumeAd = true
                        onRewardAdClose()
                    }

                    override fun onAdClicked() {
                    }

                    override fun onAdFailedToLoad() {
                        Toast.makeText(
                            activity,
                            "Ad failed to load",
                            Toast.LENGTH_SHORT
                        ).show()

                        LauncherApplication.instance.shouldShowResumeAd = true
                        onRewardAdClose()
                    }
                }
            )
        } else {
            onRewardAdClose()
        }
    }
}
