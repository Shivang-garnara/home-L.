package com.example.launcherai.ads.core

import android.util.Log

object EventTracker {
    private const val TAG = "EventTracker"

    fun adRequest(onOffTag: String) { Log.d(TAG, "adRequest: $onOffTag") }
    fun adLoad(onOffTag: String) { Log.d(TAG, "adLoad: $onOffTag") }
    fun adClick(onOffTag: String) { Log.d(TAG, "adClick: $onOffTag") }
    fun adDisplay(onOffTag: String) { Log.d(TAG, "adDisplay: $onOffTag") }
    fun adFailedToLoad(onOffTag: String) { Log.d(TAG, "adFailedToLoad: $onOffTag") }
    fun adCustomEvent(eventName: String) { Log.d(TAG, "adCustomEvent: $eventName") }
}
