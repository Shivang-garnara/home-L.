package com.example.launcherai.ads.core

import android.util.Log

object AppLogger {
    private const val TAG = "LauncherAI_Ads"

    fun d(message: String) {
        Log.d(TAG, message)
    }

    fun e(message: String) {
        Log.e(TAG, message)
    }
}
