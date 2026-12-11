package com.example.launcherai.ui

import android.app.Activity
import android.graphics.Color
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat


object SystemBarHelper {
    fun setTransparentStatusBarAndHideNavBar(activity: Activity) {
        val window = activity.window

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11 and above
            window.setDecorFitsSystemWindows(false)
            val controller = window.insetsController
            controller?.apply {
                hide(WindowInsets.Type.navigationBars())
                systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
            window.statusBarColor = Color.TRANSPARENT
        } else {
            // Below Android 11
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    )
            window.statusBarColor = Color.TRANSPARENT
        }
    }
    fun applySystemBars(
        activity: Activity,
        isLightTheme: Boolean,
        transparentBars: Boolean = false,
        hideNavigationBar: Boolean = false
    ) {
        val window = activity.window ?: return

        WindowCompat.setDecorFitsSystemWindows(window, false)

        @Suppress("DEPRECATION")
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION")
        window.navigationBarColor = Color.TRANSPARENT

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            window.isStatusBarContrastEnforced = false
            @Suppress("DEPRECATION")
            window.isNavigationBarContrastEnforced = false
        }

        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = isLightTheme
        controller.isAppearanceLightNavigationBars = isLightTheme

        if (hideNavigationBar) {
            controller.hide(WindowInsetsCompat.Type.navigationBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        } else {
            controller.show(WindowInsetsCompat.Type.navigationBars())
        }
    }

    /**
     * Applies Status Bar + Display Cutout top padding dynamically to a header view.
     */
    fun applyStatusBarInsets(insetTargetView: View) {
        val initialTopPadding = insetTargetView.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(insetTargetView) { view, insets ->
            val statusBarInsets = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setPadding(
                view.paddingLeft,
                initialTopPadding + statusBarInsets.top,
                view.paddingRight,
                view.paddingBottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(insetTargetView)
    }

    /**
     * Applies Navigation Bar bottom padding dynamically to a dock/bottom nav view.
     */
    fun applyNavigationBarInsets(insetTargetView: View) {
        val initialBottomPadding = insetTargetView.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(insetTargetView) { view, insets ->
            val navBarInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            view.setPadding(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                initialBottomPadding + navBarInsets.bottom
            )
            insets
        }
        ViewCompat.requestApplyInsets(insetTargetView)
    }

    /**
     * Applies status bar top padding to [topInsetView] and navigation bar bottom padding to [bottomInsetView].
     */
    fun applyEdgeToEdgeInsets(
        insetsRootView: View,
        topInsetView: View? = null,
        bottomInsetView: View? = null
    ) {
        val initialTopViewPadding = topInsetView?.paddingTop ?: 0
        val initialBottomViewPadding = bottomInsetView?.paddingBottom ?: 0

        ViewCompat.setOnApplyWindowInsetsListener(insetsRootView) { _, insets ->
            val statusBarInsets = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val navBarInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

            topInsetView?.let { topView ->
                topView.setPadding(
                    topView.paddingLeft,
                    initialTopViewPadding + statusBarInsets.top,
                    topView.paddingRight,
                    topView.paddingBottom
                )
            }

            bottomInsetView?.let { bottomView ->
                bottomView.setPadding(
                    bottomView.paddingLeft,
                    bottomView.paddingTop,
                    bottomView.paddingRight,
                    initialBottomViewPadding + navBarInsets.bottom
                )
            }

            insets
        }
        ViewCompat.requestApplyInsets(insetsRootView)
    }
}
