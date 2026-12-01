package com.example.launcherai.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.launcherai.databinding.FragmentSetupAllDoneBinding

class SetupAllDoneFragment : Fragment() {

    private var _binding: FragmentSetupAllDoneBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetupAllDoneBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val activity = requireActivity() as SetupActivity

        binding.btnBackAllDone.setOnClickListener {
            activity.onBackPressedDispatcher.onBackPressed()
        }

        binding.btnGoHome.setOnClickListener {
            SetupFlowUtils.markSetupCompleted(requireContext())
            if (!SetupFlowUtils.isDefaultLauncher(requireContext())) {
                activity.requestSystemDefaultLauncher(SetupActivity.PendingActionAfterChooser.GO_HOME_FINAL)
            } else {
                activity.completeSetupAndGoHome()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
