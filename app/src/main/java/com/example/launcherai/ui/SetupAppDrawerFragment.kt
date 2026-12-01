package com.example.launcherai.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.LauncherApplication
import com.example.launcherai.databinding.FragmentSetupAppDrawerBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SetupAppDrawerFragment : Fragment() {

    private var _binding: FragmentSetupAppDrawerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetupAppDrawerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initAppDrawerStep()
    }

    override fun onResume() {
        super.onResume()
        initAppDrawerStep()
    }

    private fun initAppDrawerStep() {
        if (_binding == null) return
        val context = requireContext()
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        // Dropdown: App Drawer Style (Vertical, List, Horizontal)
        val currentStyle = prefs.getString("key_app_drawer_style", "Vertical") ?: "Vertical"
        binding.ddAppDrawerStyle.text = "$currentStyle ▾"

        binding.ddAppDrawerStyle.setOnClickListener {
            showSingleChoiceDropdown("App Drawer Style", arrayOf("Vertical", "List", "Horizontal")) { chosen ->
                binding.ddAppDrawerStyle.text = "$chosen ▾"
                prefs.edit().putString("key_app_drawer_style", chosen).apply()
            }
        }

        // Toggles
        val showKb = prefs.getBoolean("key_drawer_show_keyboard", true)
        val freqApps = prefs.getBoolean("key_drawer_frequent_apps", true)
        val freqShortcuts = prefs.getBoolean("key_drawer_frequent_shortcuts", true)
        val smartFolders = prefs.getBoolean("key_drawer_smart_folders", true)

        binding.tglShowKeyboard.isChecked = showKb
        binding.tglFrequentApps.isChecked = freqApps
        binding.tglFrequentShortcuts.isChecked = freqShortcuts
        binding.tglSmartFolders.isChecked = smartFolders

        binding.tglShowKeyboard.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("key_drawer_show_keyboard", isChecked).apply()
        }

        binding.tglFrequentApps.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("key_drawer_frequent_apps", isChecked).apply()
        }

        binding.tglFrequentShortcuts.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("key_drawer_frequent_shortcuts", isChecked).apply()
        }

        binding.tglSmartFolders.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("key_drawer_smart_folders", isChecked).apply()
            val repo = (requireActivity().application as? LauncherApplication)?.repository
            if (repo != null) {
                viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
                    repo.setSmartFoldersEnabled(isChecked)
                }
            }
        }
    }

    private fun showSingleChoiceDropdown(title: String, options: Array<String>, onSelected: (String) -> Unit) {
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setItems(options) { _, which ->
                onSelected(options[which])
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
