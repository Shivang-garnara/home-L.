package com.example.launcherai.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.databinding.FragmentOnboarding4Binding

class Onboarding4Fragment : Fragment() {

    private var _binding: FragmentOnboarding4Binding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboarding4Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity?.let { act ->
            AdPresenter.showNativeOnBoarding4(act, binding.layoutAdNative)
        }

        val htmlText = getString(R.string.onboarding_privacy_disclaimer)
        binding.tvPrivacyPolicy.text = Html.fromHtml(htmlText, Html.FROM_HTML_MODE_LEGACY)

        binding.tvPrivacyPolicy.setOnClickListener {
            try {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://sites.google.com/qtonz.com/lumanexprivacypolicy/home")
                )
                startActivity(intent)
            } catch (_: Exception) {}
        }

        binding.tvNext.setOnClickListener {
            (activity as? OnboardingActivity)?.navigateToNextOnboardingStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = Onboarding4Fragment()
    }
}
