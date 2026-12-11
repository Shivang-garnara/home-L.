package com.example.launcherai.base

import android.content.Intent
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
     * Control whether system bars (status & nav bar) are automatically configured in [onCreate].
     */
    open fun isAutoSystemBarsEnabled(): Boolean = true

    /**
     * Control status bar light icons when [isAutoSystemBarsEnabled] is true.
     */
    open fun isLightThemeSystemBars(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        getAppTheme()?.let { setTheme(it) }
        super.onCreate(savedInstanceState)

        _binding = inflateBinding(layoutInflater)
        setContentView(binding.root)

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
