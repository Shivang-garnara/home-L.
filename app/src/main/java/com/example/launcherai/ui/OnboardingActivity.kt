package com.example.launcherai.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import android.view.LayoutInflater
import com.example.launcherai.ads.AdSDKPref
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.databinding.ActivityOnboardingBinding

class OnboardingActivity : BaseActivity<ActivityOnboardingBinding>() {

    override fun shouldRequireInternet(): Boolean = false

    override fun inflateBinding(inflater: LayoutInflater): ActivityOnboardingBinding {
        return ActivityOnboardingBinding.inflate(inflater)
    }

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.layoutRoot,
            topInsetView = binding.layoutTopSpacer,
            bottomInsetView = binding.layoutRoot
        )

        setupOnboardingViewPager()
    }

    private fun setupOnboardingViewPager() {
        val adPreferences = AdSDKPref.getInstance(this)

        val isFullOnboardingPageOneEnabled = adPreferences.getString(AdSDKPref.NATIVE_ONBOARDING_FULL_1, "1").equals("1", ignoreCase = true)
        val isFullOnboardingPageTwoEnabled = adPreferences.getString(AdSDKPref.NATIVE_ONBOARDING_FULL_2, "1").equals("1", ignoreCase = true)

        val onboardingFragments: List<Fragment> = buildList {
            add(Onboarding1Fragment.newInstance())
            add(Onboarding2Fragment.newInstance())
            if (isFullOnboardingPageOneEnabled) {
                add(OnboardingFull1Fragment.newInstance())
            }
            add(Onboarding3Fragment.newInstance())
            if (isFullOnboardingPageTwoEnabled) {
                add(OnboardingFull2Fragment.newInstance())
            }
            add(Onboarding4Fragment.newInstance())
        }

        binding.viewPagerOnboarding.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = onboardingFragments.size
            override fun createFragment(position: Int): Fragment = onboardingFragments[position]
        }
        binding.viewPagerOnboarding.isUserInputEnabled = false

        binding.viewPagerOnboarding.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                val current = onboardingFragments.getOrNull(position)
                binding.viewPagerOnboarding.isUserInputEnabled =
                    current is OnboardingFull1Fragment || current is OnboardingFull2Fragment
            }
        })
    }

    fun navigateToNextOnboardingStep() {
        val totalOnboardingPages = binding.viewPagerOnboarding.adapter?.itemCount ?: 0
        val currentPageIndex = binding.viewPagerOnboarding.currentItem
        if (currentPageIndex < totalOnboardingPages - 1) {
            binding.viewPagerOnboarding.setCurrentItem(currentPageIndex + 1, true)
        } else {
            val setupIntent = Intent(this, SetupActivity::class.java)
            startActivity(setupIntent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }
    }
}
