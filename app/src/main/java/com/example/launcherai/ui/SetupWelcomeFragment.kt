package com.example.launcherai.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.launcherai.databinding.FragmentSetupWelcomeBinding

class SetupWelcomeFragment : Fragment() {

    private var _binding: FragmentSetupWelcomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetupWelcomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val activity = requireActivity() as SetupActivity

        binding.btnGetStarted.setOnClickListener {
            if (!SetupFlowUtils.isDefaultLauncher(requireContext())) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(
                        RenderEffect.createBlurEffect(25f, 25f, Shader.TileMode.CLAMP)
                    )
                }
                val dialog = SetDefaultLauncherDialogFragment.newInstance(
                    onSetDefault = {
                        activity.requestSystemDefaultLauncher(SetupActivity.PendingActionAfterChooser.ADVANCE_TO_STEP_2)
                    },
                    onDismiss = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            binding.root.setRenderEffect(null)
                        }
                    }
                )
                dialog.show(childFragmentManager, SetDefaultLauncherDialogFragment.TAG)
            } else {
                activity.goNextStep()
            }
        }

        binding.btnSkipSetup.setOnClickListener {
            activity.completeSetupAndGoHome()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
