package com.example.launcherai.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.launcherai.databinding.FragmentSetupSearchBinding

class SetupSearchFragment : Fragment() {

    private var _binding: FragmentSetupSearchBinding? = null
    private val binding get() = _binding!!

    private val requestContactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val prefs = requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("key_contact_search", isGranted).apply()
        if (_binding != null) {
            binding.tglContactSearch.isChecked = isGranted
            if (!isGranted) {
                binding.tvContactSearchSub.text = "Permission denied. Contact search disabled until granted in System Settings."
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetupSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initSearchStep()
    }

    override fun onResume() {
        super.onResume()
        initSearchStep()
    }

    private fun initSearchStep() {
        if (_binding == null) return
        val context = requireContext()
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        // Mode Dropdown
        val currentMode = prefs.getString("key_search_mode", "Immersive") ?: "Immersive"
        binding.ddSearchMode.text = "$currentMode ▾"
        binding.ddSearchMode.setOnClickListener {
            showSingleChoiceDropdown("Mode", arrayOf("Immersive", "Standard")) { chosen ->
                binding.ddSearchMode.text = "$chosen ▾"
                prefs.edit().putString("key_search_mode", chosen).apply()
            }
        }

        // Shortcut Search Toggle
        val shortcutSearch = prefs.getBoolean("key_shortcut_search", true)
        binding.tglShortcutSearch.isChecked = shortcutSearch
        binding.tglShortcutSearch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("key_shortcut_search", isChecked).apply()
        }

        // Contact Search Toggle
        val hasContactPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val contactSearch = prefs.getBoolean("key_contact_search", false) && hasContactPerm
        binding.tglContactSearch.isChecked = contactSearch
        binding.tglContactSearch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                    requestContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                } else {
                    prefs.edit().putBoolean("key_contact_search", true).apply()
                }
            } else {
                prefs.edit().putBoolean("key_contact_search", false).apply()
            }
        }

        // Home Placement Dropdown
        val homePlacement = prefs.getString("key_search_bar_placement_home", "DOCK_BELOW") ?: "DOCK_BELOW"
        binding.ddSearchPlacementHome.text = when (homePlacement) {
            "DOCK_ABOVE" -> "Dock (Above icons) ▾"
            "TOP" -> "Top ▾"
            "HIDDEN" -> "Hidden ▾"
            else -> "Dock (Below icons) ▾"
        }
        binding.ddSearchPlacementHome.setOnClickListener {
            showSingleChoiceDropdown(
                "Home Search Bar Placement",
                arrayOf("Dock (Below icons)", "Dock (Above icons)", "Top", "Hidden")
            ) { chosen ->
                binding.ddSearchPlacementHome.text = "$chosen ▾"
                val value = when {
                    chosen.contains("Above") -> "DOCK_ABOVE"
                    chosen.contains("Top") -> "TOP"
                    chosen.contains("Hidden") -> "HIDDEN"
                    else -> "DOCK_BELOW"
                }
                prefs.edit().putString("key_search_bar_placement_home", value).apply()
            }
        }

        // Drawer Placement Dropdown
        val drawerPlacement = prefs.getString("key_search_bar_placement_drawer", "Top") ?: "Top"
        binding.ddSearchPlacementDrawer.text = "$drawerPlacement ▾"
        binding.ddSearchPlacementDrawer.setOnClickListener {
            showSingleChoiceDropdown("Drawer Search Bar Placement", arrayOf("Top", "Bottom", "Hidden")) { chosen ->
                binding.ddSearchPlacementDrawer.text = "$chosen ▾"
                prefs.edit().putString("key_search_bar_placement_drawer", chosen).apply()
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
