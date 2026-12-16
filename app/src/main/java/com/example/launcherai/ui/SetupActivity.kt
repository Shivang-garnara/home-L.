package com.example.launcherai.ui

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.launcherai.MainActivity
import com.example.launcherai.R
import android.view.LayoutInflater
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.databinding.ActivitySetupBinding

class SetupActivity : BaseActivity<ActivitySetupBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun shouldRequireInternet(): Boolean = false

    override fun inflateBinding(inflater: LayoutInflater): ActivitySetupBinding {
        return ActivitySetupBinding.inflate(inflater)
    }

    var currentStep = 1
        private set

    enum class PendingActionAfterChooser {
        NONE,
        ADVANCE_TO_STEP_2,
        GO_HOME_FINAL
    }

    private var pendingActionAfterChooser = PendingActionAfterChooser.NONE

    val defaultLauncherRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { _ ->
        val action = pendingActionAfterChooser
        pendingActionAfterChooser = PendingActionAfterChooser.NONE
        SetupFlowUtils.setPendingStepAfterDefaultLauncher(this, -1)
        when (action) {
            PendingActionAfterChooser.ADVANCE_TO_STEP_2 -> goNextStep()
            PendingActionAfterChooser.GO_HOME_FINAL -> completeSetupAndGoHome()
            else -> {}
        }
    }

    override fun initView(savedInstanceState: Bundle?) {
        val adapter = SetupPagerAdapter(this)
        binding.viewPagerSetup.adapter = adapter
        binding.viewPagerSetup.isUserInputEnabled = false

        initHeaderAndNavListeners()
        setupBackHandler()

        val intentStep = intent.getIntExtra("setup_step", -1)
        val initialStep = if (intentStep != -1) {
            intentStep
        } else if (savedInstanceState != null) {
            savedInstanceState.getInt(KEY_SAVED_SETUP_STEP, 1)
        } else {
            1
        }
        updateStepVisibility(initialStep)

        if (intent.getBooleanExtra("open_more_shapes", false)) {
            val dialog = MoreShapesDialogFragment.newInstance()
            dialog.show(supportFragmentManager, MoreShapesDialogFragment.TAG)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_SAVED_SETUP_STEP, currentStep)
    }

    private fun initHeaderAndNavListeners() {
//        binding.btnBackSetup.setOnClickListener {
//            goPreviousStep()
//        }

        binding.fabNextSetup.setOnClickListener {
            goNextStep()
        }
    }

    fun goNextStep() {
        if (currentStep < 5) {
            updateStepVisibility(currentStep + 1)
        }
    }

    fun goPreviousStep() {
        if (currentStep > 1) {
            updateStepVisibility(currentStep - 1)
        } else {
            finish()
        }
    }

    fun updateStepVisibility(step: Int) {
        currentStep = step
        SetupFlowUtils.saveSetupCurrentStep(this, step)

        binding.viewPagerSetup.setCurrentItem(step - 1, true)

//        binding.headerSetupBar.visibility = if (step > 1) View.VISIBLE else View.GONE
        binding.fabNextSetup.visibility = if (step in 2..4) View.VISIBLE else View.GONE

//        if (step in 2..4) {
//            binding.progressSetup.visibility = View.VISIBLE
//            binding.ivProgressChecked.visibility = View.GONE
//            binding.progressSetup.progress = when (step) {
//                2 -> 25
//                3 -> 50
//                4 -> 75
//                else -> 100
//            }
//        } else if (step == 5) {
//            binding.progressSetup.visibility = View.GONE
//            binding.ivProgressChecked.visibility = View.VISIBLE
//        }
    }

    fun requestSystemDefaultLauncher(action: PendingActionAfterChooser) {
        pendingActionAfterChooser = action
        if (action == PendingActionAfterChooser.ADVANCE_TO_STEP_2) {
            SetupFlowUtils.setPendingStepAfterDefaultLauncher(this, 2)
        }
        var launched = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    defaultLauncherRoleLauncher.launch(intent)
                    launched = true
                }
            } catch (e: Exception) {
                launched = false
            }
        }
        if (!launched) {
            try {
                val intent = Intent(Settings.ACTION_HOME_SETTINGS)
                defaultLauncherRoleLauncher.launch(intent)
            } catch (e: Exception) {
                try {
                    val intent = Intent(Settings.ACTION_SETTINGS)
                    defaultLauncherRoleLauncher.launch(intent)
                } catch (e2: Exception) {
                    SetupFlowUtils.setPendingStepAfterDefaultLauncher(this, -1)
                    Toast.makeText(this, "Please select LauncherAI as Home App in Android Settings > Apps > Default Apps", Toast.LENGTH_LONG).show()
                    if (action == PendingActionAfterChooser.ADVANCE_TO_STEP_2) {
                        goNextStep()
                    } else if (action == PendingActionAfterChooser.GO_HOME_FINAL) {
                        completeSetupAndGoHome()
                    }
                }
            }
        }
    }

    fun completeSetupAndGoHome() {
        SetupFlowUtils.markSetupCompleted(this)

        val intent = Intent(this, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_HOME)
            putExtra("skip_wizard", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onStop() {
        super.onStop()
        if (SetupFlowUtils.isSetupCompleted(this)) {
            finish()
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goPreviousStep()
            }
        })
    }

    private class SetupPagerAdapter(activity: AppCompatActivity) : FragmentStateAdapter(activity) {
        override fun getItemCount(): Int = 5

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> SetupWelcomeFragment()
                1 -> SetupSearchFragment()
                2 -> SetupAppDrawerFragment()
                3 -> SetupIconStyleFragment()
                4 -> SetupAllDoneFragment()
                else -> SetupWelcomeFragment()
            }
        }
    }

    companion object {
        private const val KEY_SAVED_SETUP_STEP = "key_saved_setup_step"
    }
}
