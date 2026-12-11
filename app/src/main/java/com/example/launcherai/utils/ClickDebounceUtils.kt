package com.example.launcherai.utils

import android.os.SystemClock
import android.view.View

/**
 * Global and per-view click debounce helpers to prevent accidental rapid multiple clicks.
 */
object ClickGuard {
    private var lastGlobalClickTime = 0L

    fun canClick(debounceMs: Long = 500L): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastGlobalClickTime < debounceMs) {
            return false
        }
        lastGlobalClickTime = now
        return true
    }
}

fun View.setSafeOnClickListener(debounceMs: Long = 500L, onSafeClick: (View) -> Unit) {
    var lastClickTime = 0L
    setOnClickListener { view ->
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickTime >= debounceMs && ClickGuard.canClick(debounceMs)) {
            lastClickTime = now
            onSafeClick(view)
        }
    }
}
