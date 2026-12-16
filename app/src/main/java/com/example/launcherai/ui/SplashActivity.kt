package com.example.launcherai.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.ads.qtonz.admob.AdsConsentManager
import com.ads.qtonz.admob.AppOpenManager
import com.example.launcherai.LauncherApplication
import com.example.launcherai.MainActivity
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.ads.AdsConfig
import com.example.launcherai.ads.interManager.InterManager
import android.view.LayoutInflater
import com.example.launcherai.ads.splashInterManager.SplashInterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.databinding.ActivitySplashBinding
import com.facebook.appevents.AppEventsLogger
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : BaseActivity<ActivitySplashBinding>() {

    private var splashProgressAnimator: ValueAnimator? = null
    private var hasStartedConsentFlow: Boolean = false
    private var hasStartedSplash: Boolean = false
    var adsConsentManager: AdsConsentManager? = null

    override fun shouldRequireInternet(): Boolean = false

    override fun inflateBinding(inflater: LayoutInflater): ActivitySplashBinding {
        return ActivitySplashBinding.inflate(inflater)
    }

    override fun initView(savedInstanceState: Bundle?) {
        logFacebookFriendRequestEvent()
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.splashContainer,
            topInsetView = binding.splashContainer,
            bottomInsetView = binding.splashContainer
        )
        requestConsentAndStartSplash()
    }

    private fun requestConsentAndStartSplash() {
        if (hasStartedConsentFlow) return
        hasStartedConsentFlow = true

        adsConsentManager = AdsConsentManager(this)

        adsConsentManager?.requestUMP { _ ->
            runOnUiThread {
                startSplashSequence()
            }
        }
    }

    private fun startSplashSequence() {
        if (hasStartedSplash) return
        hasStartedSplash = true
        initializeSplashProgress()
        loadSplashContent()
    }

    private fun initializeSplashProgress() {
        binding.progressBar.max = 100
        binding.progressBar.progress = 0
        binding.progressBar.visibility = View.VISIBLE
        binding.progressBar.setOnTouchListener { v, _ ->
            v.performClick()
            true
        }
    }

    private fun loadSplashContent() {
        animateSplashProgressTo(target = 100, durationMillis = 5000L)

        lifecycleScope.launch {
            AdPresenter.showNativeSpalsh(this@SplashActivity, binding.layoutAdNative)
            delay(5000L)
            if (isInternetAvailable()) {
                loadAndShowSplashInterstitial()
            } else {
                showNoInternetDialog {
                    loadAndShowSplashInterstitial()
                }
            }
        }
    }

    private fun loadAndShowSplashInterstitial() {
        val adPreferences = AdSDKPref.getInstance(this)
        val isResumeAdEnabled =
            adPreferences.getString(AdSDKPref.OPEN_APP_RESUME, AdsConfig.AD_DEFAULT_VALUE) == "1"

        if (isResumeAdEnabled && LauncherApplication.instance.shouldShowResumeAd) {
            AppOpenManager.getInstance().enableAppResume()
        } else {
            AppOpenManager.getInstance().disableAppResume()
        }
        SplashInterManager.loadAndShowSplashInterAd(
            activity = this,
            onFinish = {
                navigateFromSplash()
            },
            onAdLoad = {},
            onAdClosed = {},
            onAdFailedToLoad = {}
        )
    }

    private fun animateSplashProgressTo(
        target: Int,
        durationMillis: Long,
        onEnd: (() -> Unit)? = null
    ) {
        splashProgressAnimator?.cancel()
        splashProgressAnimator = ValueAnimator.ofInt(binding.progressBar.progress, target).apply {
            duration = durationMillis
            interpolator = LinearInterpolator()
            addUpdateListener { progressValueAnimator ->
                binding.progressBar.progress = progressValueAnimator.animatedValue as Int
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onEnd?.invoke()
                }
            })
            start()
        }
    }

    private fun stopSplashProgressAnimation() {
        splashProgressAnimator?.cancel()
        splashProgressAnimator = null
    }

    fun logFacebookFriendRequestEvent() {
        try {
            val facebookEventsLogger = AppEventsLogger.newLogger(this)
            facebookEventsLogger.logEvent("sentFriendRequest")
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
    }


    private fun navigateFromSplash() {
        stopSplashProgressAnimation()

        InterManager.preloadInterAd(this)

        if (!isFinishing && !isDestroyed) {
            if (!SetupFlowUtils.isSetupCompleted(this)) {
                val intent = Intent(this, SelectLanguageActivity::class.java).apply {
                    putExtra("is_first_run", true)
                }
                startActivity(intent)
            } else {
                val intent = Intent(this, MainActivity::class.java).apply {
                    putExtra("skip_wizard", true)
                    action = Intent.ACTION_MAIN
                    addCategory(Intent.CATEGORY_HOME)
                }
                startActivity(intent)
            }
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }

    }


    override fun onDestroy() {
        super.onDestroy()
        stopSplashProgressAnimation()
    }
}
