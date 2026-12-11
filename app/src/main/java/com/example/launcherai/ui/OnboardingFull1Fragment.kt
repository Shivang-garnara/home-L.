package com.example.launcherai.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.databinding.FragmentOnboardingFull1Binding

class OnboardingFull1Fragment : Fragment() {

    private var _binding: FragmentOnboardingFull1Binding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingFull1Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        activity?.let { act ->
            AdPresenter.showNativeFull1(act, binding.layoutAdNative)
        }
        binding.ivClose.setOnClickListener {
            (activity as? OnboardingActivity)?.navigateToNextOnboardingStep()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun newInstance() = OnboardingFull1Fragment()
    }
}
