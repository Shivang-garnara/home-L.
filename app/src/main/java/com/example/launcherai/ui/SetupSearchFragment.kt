package com.example.launcherai.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.launcherai.R
import com.example.launcherai.databinding.FragmentSetupSearchBinding

class SetupSearchFragment : Fragment() {

    private var _binding: FragmentSetupSearchBinding? = null
    private val binding get() = _binding!!
    private var activePopup: PopupWindow? = null

    private val requestContactsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val prefs = requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean("key_contact_permission_requested", true)
            .putBoolean("key_contact_search", isGranted)
            .apply()
        if (_binding != null) {
            binding.tglContactSearch.isChecked = isGranted
            if (!isGranted) {
                binding.tvContactSearchSub.text = getString(R.string.setup_contact_permission_denied)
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
        view?.postDelayed({
            com.example.launcherai.LauncherApplication.instance.shouldShowResumeAd = true
        }, 1000L)
    }

    private fun initSearchStep() {
        if (_binding == null) return
        val context = requireContext()
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        // Mode Dropdown
        val modeImmersive = getString(R.string.setup_search_mode_immersive)
        val modeStandard = getString(R.string.setup_search_mode_standard)
        val currentMode = prefs.getString("key_search_mode", "Immersive") ?: "Immersive"
        binding.ddSearchMode.text = if (currentMode == "Standard") modeStandard else modeImmersive
        binding.ddSearchMode.setOnClickListener { anchor ->
            showDropdownPopup(anchor, arrayOf(modeImmersive, modeStandard)) { chosen ->
                binding.ddSearchMode.text = chosen
                val value = if (chosen == modeStandard) "Standard" else "Immersive"
                prefs.edit().putString("key_search_mode", value).apply()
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
        if (hasContactPerm && !prefs.getBoolean("key_contact_search", false)) {
            prefs.edit().putBoolean("key_contact_search", true).apply()
        }
        val contactSearch = prefs.getBoolean("key_contact_search", false) && hasContactPerm
        binding.tglContactSearch.setOnCheckedChangeListener(null)
        binding.tglContactSearch.isChecked = contactSearch
        binding.tglContactSearch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                    binding.tglContactSearch.isChecked = false
                    showContactPermissionDialog()
                } else {
                    prefs.edit().putBoolean("key_contact_search", true).apply()
                }
            } else {
                prefs.edit().putBoolean("key_contact_search", false).apply()
            }
        }

        // Home Placement Dropdown
        val dockBelow = getString(R.string.setup_placement_dock_below)
        val dockAbove = getString(R.string.setup_placement_dock_above)
        val placementTop = getString(R.string.setup_placement_top)
        val placementBottom = getString(R.string.setup_placement_bottom)
        val placementHidden = getString(R.string.setup_placement_hidden)

        val homePlacement = prefs.getString("key_search_bar_placement_home", "DOCK_BELOW") ?: "DOCK_BELOW"
        binding.ddSearchPlacementHome.text = when (homePlacement) {
            "DOCK_ABOVE" -> dockAbove
            "TOP" -> placementTop
            "HIDDEN" -> placementHidden
            else -> dockBelow
        }
        binding.ddSearchPlacementHome.setOnClickListener { anchor ->
            showDropdownPopup(
                anchor,
                arrayOf(dockBelow, dockAbove, placementTop, placementHidden)
            ) { chosen ->
                binding.ddSearchPlacementHome.text = chosen
                val value = when (chosen) {
                    dockAbove -> "DOCK_ABOVE"
                    placementTop -> "TOP"
                    placementHidden -> "HIDDEN"
                    else -> "DOCK_BELOW"
                }
                prefs.edit().putString("key_search_bar_placement_home", value).apply()
            }
        }

        // Drawer Placement Dropdown
        val drawerPlacement = prefs.getString("key_search_bar_placement_drawer", "Top") ?: "Top"
        binding.ddSearchPlacementDrawer.text = when (drawerPlacement) {
            "Bottom" -> placementBottom
            "Hidden" -> placementHidden
            else -> placementTop
        }
        binding.ddSearchPlacementDrawer.setOnClickListener { anchor ->
            showDropdownPopup(anchor, arrayOf(placementTop, placementBottom, placementHidden)) { chosen ->
                binding.ddSearchPlacementDrawer.text = chosen
                val value = when (chosen) {
                    placementBottom -> "Bottom"
                    placementHidden -> "Hidden"
                    else -> "Top"
                }
                prefs.edit().putString("key_search_bar_placement_drawer", value).apply()
            }
        }
    }

    private var contactPermissionDialog: androidx.appcompat.app.AlertDialog? = null

    private fun showContactPermissionDialog() {
        if (_binding == null) return
        if (contactPermissionDialog?.isShowing == true) return
        val ctx = requireContext()
        val resolved = SettingsCardStyleHelper.resolve(ctx)
        val permView = LayoutInflater.from(ctx).inflate(R.layout.dialog_contact_permission, null)

        val card = permView.findViewById<android.widget.LinearLayout>(R.id.cardContactPermission)
        val iconCircle = permView.findViewById<android.widget.FrameLayout>(R.id.containerContactPermIcon)
        val ivIcon = permView.findViewById<android.widget.ImageView>(R.id.ivContactPermIcon)
        val tvTitle = permView.findViewById<android.widget.TextView>(R.id.tvContactPermTitle)
        val tvDesc = permView.findViewById<android.widget.TextView>(R.id.tvContactPermDesc)
        val btnAllow = permView.findViewById<android.widget.TextView>(R.id.btnContactPermAllow)
        val btnDeny = permView.findViewById<android.widget.TextView>(R.id.btnContactPermDeny)

        val density = resources.displayMetrics.density
        card.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 24f * density
            setColor(resolved.cardFill)
            setStroke((1 * density).toInt(), resolved.cardStroke)
        }

        val circleColor = androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, 28)
        iconCircle.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(circleColor)
        }
        ivIcon.setColorFilter(resolved.accent)
        tvTitle.setTextColor(resolved.textPrimary)
        tvDesc.setTextColor(resolved.textSecondary)

        val btnRadius = 12f * density
        btnAllow.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(resolved.accent)
        }
        btnAllow.setTextColor(
            if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65) android.graphics.Color.BLACK else android.graphics.Color.WHITE
        )

        val denyFill = androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, 28)
        btnDeny.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(denyFill)
        }
        btnDeny.setTextColor(resolved.accent)

        val dialog = androidx.appcompat.app.AlertDialog.Builder(ctx)
            .setView(permView)
            .setCancelable(true)
            .create()

        dialog.setOnCancelListener {
            if (_binding != null) {
                binding.tglContactSearch.isChecked = false
            }
        }

        btnAllow.setOnClickListener {
            dialog.dismiss()
            val activity = activity ?: return@setOnClickListener
            val prefs = ctx.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            val wasRequested = prefs.getBoolean("key_contact_permission_requested", false)
            val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                activity, Manifest.permission.READ_CONTACTS
            )
            if (wasRequested && !shouldShowRationale) {
                try {
                    com.example.launcherai.LauncherApplication.instance.shouldShowResumeAd = false
                    com.ads.qtonz.admob.AppOpenManager.getInstance().disableAppResume()
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", activity.packageName, null)
                    }
                    startActivity(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else {
                prefs.edit().putBoolean("key_contact_permission_requested", true).apply()
                requestContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        }

        btnDeny.setOnClickListener {
            dialog.dismiss()
            if (_binding != null) {
                binding.tglContactSearch.isChecked = false
            }
            val prefs = ctx.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_contact_search", false).apply()
        }

        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
        contactPermissionDialog = dialog
        dialog.show()
    }

    private fun showDropdownPopup(
        anchor: View,
        options: Array<String>,
        onSelected: (String) -> Unit
    ) {
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, anchor, options, onSelected)
    }

    override fun onDestroyView() {
        contactPermissionDialog?.dismiss()
        contactPermissionDialog = null
        activePopup?.dismiss()
        activePopup = null
        super.onDestroyView()
        _binding = null
    }
}
