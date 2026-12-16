package com.example.launcherai.base

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowInsetsControllerCompat
import androidx.viewbinding.ViewBinding
import com.example.launcherai.ui.SystemBarHelper

/**
 * Base Activity class providing standardized ViewBinding lifecycle, 
 * system bar configuration, theme initialization, and helper methods.
 */
abstract class BaseActivity<VB : ViewBinding> : AppCompatActivity() {

    private var _binding: VB? = null
    val binding: VB
        get() = _binding ?: throw IllegalStateException("Binding accessed outside of valid activity lifecycle")

    /**
     * Inflates the ViewBinding for this activity.
     */
    abstract fun inflateBinding(inflater: LayoutInflater): VB

    /**
     * Optional theme resource ID to apply before super.onCreate(). Return null to use default theme.
     */
    open fun getAppTheme(): Int? = null

    /**
     * Control whether screen orientation is locked to portrait.
     * Default is true for all activities (locked to portrait), except MainActivity which overrides this to false.
     */
    open fun shouldLockPortrait(): Boolean = true

    /**
     * Control whether system bars (status & nav bar) are automatically configured in [onCreate].
     */
    open fun isAutoSystemBarsEnabled(): Boolean = true

    /**
     * Control status bar light icons when [isAutoSystemBarsEnabled] is true.
     */
    open fun isLightThemeSystemBars(): Boolean = false

    /**
     * Control whether this activity requires an active internet connection.
     * Default is true for all activities; Splash, Onboarding, and Setup override to false.
     */
    open fun shouldRequireInternet(): Boolean = true

    private var noInternetDialog: android.app.Dialog? = null

    override fun onResume() {
        super.onResume()
        if (shouldRequireInternet() && !isInternetAvailable()) {
            showNoInternetDialog()
        }
    }

    protected fun isInternetAvailable(): Boolean {
        val cm = getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    protected fun showNoInternetDialog(onRetry: (() -> Unit)? = null) {
        if (isFinishing || isDestroyed) return
        if (noInternetDialog?.isShowing == true) return

        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogNoInternetBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)
        dialog.setCancelable(false)
        val density = resources.displayMetrics.density
        val dialogWidth = resources.displayMetrics.widthPixels - (32 * density).toInt()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                dialogWidth,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.5f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply {
                    blurBehindRadius = (8 * density).toInt()
                }
            }
        }
        dialogBinding.btnTryAgain.setOnClickListener {
            if (isInternetAvailable()) {
                dialog.dismiss()
                noInternetDialog = null
                onRetry?.invoke()
            } else {
                Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
        noInternetDialog = dialog
        dialog.show()
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        val config = android.content.res.Configuration(newBase.resources.configuration)
        config.setLayoutDirection(java.util.Locale.US)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun applyOverrideConfiguration(overrideConfiguration: android.content.res.Configuration?) {
        overrideConfiguration?.setLayoutDirection(java.util.Locale.US)
        super.applyOverrideConfiguration(overrideConfiguration)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        getAppTheme()?.let { setTheme(it) }
        if (shouldLockPortrait()) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        super.onCreate(savedInstanceState)

        window.decorView.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
        window.decorView.textDirection = android.view.View.TEXT_DIRECTION_LTR

        _binding = inflateBinding(layoutInflater)
        binding.root.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
        binding.root.textDirection = android.view.View.TEXT_DIRECTION_LTR
        setContentView(binding.root)

        forceLtrViewHierarchy(binding.root)
        window.decorView.post {
            forceLtrViewHierarchy(window.decorView)
        }

        if (isAutoSystemBarsEnabled()) {
            setupSystemBars()
        }

        initView(savedInstanceState)
        initData()
        initListener()
    }

    open fun setupSystemBars() {
        SystemBarHelper.setTransparentStatusBarAndHideNavBar(this)
        WindowInsetsControllerCompat(window, binding.root).isAppearanceLightStatusBars = isLightThemeSystemBars()
    }

    fun forceLtrViewHierarchy(view: android.view.View?) {
        if (view == null) return
        view.layoutDirection = android.view.View.LAYOUT_DIRECTION_LTR
        view.textDirection = android.view.View.TEXT_DIRECTION_LTR

        if (view is android.widget.TextView) {
            val gravity = view.gravity
            val isStart = (gravity and 0x00800003) == android.view.Gravity.START
            if (isStart) {
                view.gravity = (gravity and 0x00800003.inv()) or android.view.Gravity.LEFT
            }
        }

        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                forceLtrViewHierarchy(view.getChildAt(i))
            }
        }
    }

    /**
     * Called after binding inflation and setContentView in [onCreate].
     */
    open fun initView(savedInstanceState: Bundle?) {}

    /**
     * Called after [initView] in [onCreate].
     */
    open fun initData() {}

    /**
     * Called after [initData] in [onCreate].
     */
    open fun initListener() {}

    fun showToast(message: String, duration: Int = Toast.LENGTH_SHORT) {
        Toast.makeText(this, message, duration).show()
    }

    inline fun <reified T : AppCompatActivity> launchActivity(
        finishCurrent: Boolean = false,
        noinline intentBuilder: (Intent.() -> Unit)? = null
    ) {
        val intent = Intent(this, T::class.java)
        intentBuilder?.invoke(intent)
        startActivity(intent)
        if (finishCurrent) {
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
