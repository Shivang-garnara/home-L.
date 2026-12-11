package com.example.launcherai.ads

import android.content.Context
import com.ads.qtonz.admob.AppOpenManager
import com.example.launcherai.LauncherApplication

object OpenAdChecker {

    fun suppressAppOpenAd() {
        AppOpenManager.getInstance().disableAppResume()
    }

    fun checkAndShowAppOpenAd(context: Context) {

        val pref = AdSDKPref.getInstance(context)
        val isResumeEnable = pref.getString(AdSDKPref.OPEN_APP_RESUME, AdsConfig.AD_DEFAULT_VALUE) == "1"

        if (isResumeEnable && LauncherApplication.instance.shouldShowResumeAd) {
            AppOpenManager.getInstance().enableAppResume()
        } else {
            AppOpenManager.getInstance().disableAppResume()
        }
    }
}
