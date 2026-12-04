package com.example.launcherai.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.PopupWindow
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityAppDrawerSettingsBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dedicated App Drawer Settings activity aligned to the dark Figma design.
 * Provides live search-bar + 4-icon preview, layout controls, color navigation,
 * drawer style/placement dropdowns, smart options, apps section, horizontal scroll, and advanced options.
 */
class AppDrawerSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppDrawerSettingsBinding
    private var activePopup: PopupWindow? = null

    // Layout State
    private var iconSizePercent: Int = 125
    private var matchDesktopSize: Boolean = false
    private var labelVisible: Boolean = true
    private var labelFont: String = "Condensed"
    private var labelColor: Int = Color.WHITE
    private var labelShadow: Boolean = false
    private var labelSingleLine: Boolean = true
    private var gridCols: Int = 5
    private var gridRows: Int = 6
    private var drawerStyle: String = "Vertical"
    private var drawerAnimation: String = "SLIDE"
    private var searchBarPlacement: String = "Top"
    private var tabBarPlacement: String = "None"
    private var tabType: String = "Classic"
    private var isolateTabs: Boolean = false
    private var tabActionSearch: Boolean = true
    private var tabActionPlayStore: Boolean = false
    private var tabActionMenu: Boolean = false

    // Smart & Behavior State
    private var frequentApps: Boolean = false
    private var frequentShortcuts: Boolean = false
    private var smartFolders: Boolean = false
    private var helpImproveFolder: String = "Don't send"
    private var openDrawerMode: String = "Swipe"
    private var pullToSearch: Boolean = true
    private var showKeyboard: Boolean = false
    private var fastScroll: Boolean = true

    // Apps State
    private var foldersFirst: Boolean = true

    // Horizontal Scroll State
    private var infiniteScroll: Boolean = false
    private var transitionEffect: String = "NONE"

    // Advanced State
    private var autoClose: Boolean = true
    private var rememberPosition: Boolean = false

    // Preview Colors
    private var drawerSurfaceColor: Int = Color.TRANSPARENT
    private var searchBarSurfaceColor: Int = Color.parseColor("#A379F5")
    private var searchBarAccentColor: Int = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = true
        )
        binding = ActivityAppDrawerSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        loadPreferences()
        setupUI()
        setupListeners()
        updatePreview()
    }

    override fun onResume() {
        super.onResume()
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = true
        )
        loadPreviewStyle()
        updatePreview()
        updateDrawerGroupsSubtitle()
        updateHideAppsSubtitle()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            SystemBarHelper.applySystemBars(
                this,
                isLightTheme = false,
                transparentBars = false,
                hideNavigationBar = true
            )
        }
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun loadPreferences() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        // Layout
        matchDesktopSize = prefs.getBoolean("key_drawer_match_desktop_size", false)
        iconSizePercent = if (matchDesktopSize) {
            prefs.getInt("key_icon_size_percent", 125)
        } else {
            prefs.getInt("key_drawer_icon_size_percent", 125)
        }
        labelVisible = prefs.getBoolean("key_drawer_label_visible", true)
        labelFont = prefs.getString("key_drawer_label_font", "Condensed") ?: "Condensed"
        labelShadow = prefs.getBoolean("key_drawer_label_shadow", false)
        labelSingleLine = prefs.getBoolean("key_drawer_label_single_line", true)
        gridCols = prefs.getInt("key_drawer_grid_cols", 5)
        gridRows = prefs.getInt("key_drawer_grid_rows", 6)
        drawerStyle = prefs.getString("key_app_drawer_style", "Vertical") ?: "Vertical"
        drawerAnimation = prefs.getString("key_drawer_animation", "SLIDE") ?: "SLIDE"
        searchBarPlacement = prefs.getString("key_search_bar_placement_drawer", "Top") ?: "Top"
        if (searchBarPlacement.equals("Hidden", ignoreCase = true)) searchBarPlacement = "None"
        tabBarPlacement = prefs.getString("key_drawer_tab_bar_placement", "None") ?: "None"
        tabType = prefs.getString("key_drawer_tab_type", "Classic") ?: "Classic"
        isolateTabs = prefs.getBoolean("key_drawer_isolate_tabs", false)
        tabActionSearch = prefs.getBoolean("key_drawer_tab_action_search", true)
        tabActionPlayStore = prefs.getBoolean("key_drawer_tab_action_play_store", false)
        tabActionMenu = prefs.getBoolean("key_drawer_tab_action_menu", false)

        // Behavior
        frequentApps = prefs.getBoolean("key_drawer_frequent_apps", false)
        frequentShortcuts = prefs.getBoolean("key_drawer_frequent_shortcuts", false)
        smartFolders = prefs.getBoolean("key_drawer_smart_folders", false)
        helpImproveFolder = prefs.getString("key_drawer_help_improve_folder", "Don't send") ?: "Don't send"
        openDrawerMode = prefs.getString("key_drawer_open_mode", null)
            ?: if (prefs.getBoolean("key_drawer_swipe_to_open", true)) "Swipe" else "Button"
        pullToSearch = prefs.getBoolean("key_drawer_pull_to_search", true)
        showKeyboard = prefs.getBoolean("key_drawer_show_keyboard", false)
        fastScroll = prefs.getBoolean("key_drawer_fastscroll", true)

        // Apps
        foldersFirst = prefs.getBoolean("key_drawer_folders_first", true)

        // Horizontal Scroll
        infiniteScroll = prefs.getBoolean("key_drawer_infinite_scroll", false)
        transitionEffect = prefs.getString("key_drawer_transition_effect", "NONE") ?: "NONE"

        // Advanced
        autoClose = prefs.getBoolean("key_drawer_autoclose", true)
        rememberPosition = prefs.getBoolean("key_drawer_remember_position", false)

        loadPreviewStyle()
    }

    private fun loadPreviewStyle() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER)
        labelColor = if (prefs.contains("key_drawer_label_color")) {
            prefs.getInt("key_drawer_label_color", Color.WHITE)
        } else if (style.hasCustomText) {
            style.effectiveTextColor()
        } else {
            Color.WHITE
        }
        drawerSurfaceColor = if (style.hasCustomSurface && style.surfaceColor != 0) {
            ColorUtils.setAlphaComponent(style.surfaceColor, 0x66)
        } else {
            Color.TRANSPARENT
        }

        val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val searchCfg = SearchBarConfig.load(searchPrefs, SearchBarConfig.MODE_DRAWER)
        searchBarPlacement = prefs.getString("key_search_bar_placement_drawer", searchBarPlacement) ?: searchBarPlacement
        if (searchBarPlacement.equals("Hidden", ignoreCase = true)) searchBarPlacement = "None"
        binding.tvDrawerSearchBarPlacementValue.text = searchBarPlacement
        updatePullToSearchState()
        searchBarSurfaceColor = if (searchCfg.surfaceColor != 0) {
            searchCfg.surfaceColor
        } else {
            Color.parseColor("#A379F5")
        }
        searchBarAccentColor = if (searchCfg.accentColor != 0) searchCfg.accentColor else Color.WHITE
    }

    private fun setupUI() {
        // Icon Size & Match Desktop Size
        binding.cbDrawerMatchDesktopSize.isChecked = matchDesktopSize
        updateIconSizeControls()

        // Label
        binding.swDrawerLabelEnabled.isChecked = labelVisible
        binding.layoutDrawerLabelSubOptions.visibility = if (labelVisible) View.VISIBLE else View.GONE
        binding.tvDrawerFontValue.text = labelFont
        binding.cbDrawerShadow.isChecked = labelShadow
        binding.cbDrawerSingleLine.isChecked = labelSingleLine

        // Grid & Style & Placements
        binding.tvDrawerGridSubtitle.text = "$gridRows x $gridCols"
        binding.tvDrawerStyleValue.text = drawerStyle
        binding.tvDrawerAnimationValue.text = animationLabel(drawerAnimation)
        binding.tvDrawerSearchBarPlacementValue.text = searchBarPlacement
        binding.tvDrawerTabBarPlacementValue.text = tabBarPlacement

        // Smart & Behavior
        binding.swDrawerFrequentApps.isChecked = frequentApps
        binding.swDrawerAppsFrequentApps.isChecked = frequentApps
        binding.swDrawerFrequentShortcuts.isChecked = frequentShortcuts
        binding.swDrawerSmartFolders.isChecked = smartFolders
        binding.tvDrawerHelpImproveValue.text = helpImproveFolder
        binding.tvOpenDrawerValue.text = openDrawerMode
        binding.swDrawerPullToSearch.isChecked = pullToSearch
        updatePullToSearchState()
        binding.swDrawerShowKeyboard.isChecked = showKeyboard
        binding.swDrawerFastScroll.isChecked = fastScroll

        // Apps
        binding.swDrawerFoldersFirst.isChecked = foldersFirst
        updateDrawerGroupsSubtitle()
        updateHideAppsSubtitle()

        // Horizontal Scroll
        binding.cbDrawerInfiniteScroll.isChecked = infiniteScroll
        updateTransitionEffectSubtitle()

        // Advanced
        binding.cbDrawerAutoClose.isChecked = autoClose
        binding.cbDrawerRememberPosition.isChecked = rememberPosition
    }

    private fun setupListeners() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        binding.btnBack.setOnClickListener { finish() }

        // Icon Size
        binding.btnDrawerIconSizeMinus.setOnClickListener {
            if (!matchDesktopSize && iconSizePercent > 70) {
                iconSizePercent = (iconSizePercent - 5).coerceAtLeast(70)
                binding.sbDrawerIconSize.progress = iconSizePercent
                saveIconSize()
            }
        }

        binding.btnDrawerIconSizePlus.setOnClickListener {
            if (!matchDesktopSize && iconSizePercent < 150) {
                iconSizePercent = (iconSizePercent + 5).coerceAtMost(150)
                binding.sbDrawerIconSize.progress = iconSizePercent
                saveIconSize()
            }
        }

        binding.sbDrawerIconSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !matchDesktopSize) {
                    iconSizePercent = progress
                    binding.tvDrawerIconSizeValue.text = "$iconSizePercent%"
                    updatePreview()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                if (!matchDesktopSize) saveIconSize()
            }
        })

        // Match desktop size
        binding.rowDrawerMatchDesktopSize.setOnClickListener {
            binding.cbDrawerMatchDesktopSize.toggle()
        }
        binding.cbDrawerMatchDesktopSize.setOnCheckedChangeListener { _, isChecked ->
            matchDesktopSize = isChecked
            prefs.edit().putBoolean("key_drawer_match_desktop_size", isChecked).apply()
            if (isChecked) {
                iconSizePercent = prefs.getInt("key_icon_size_percent", 125)
                prefs.edit().putInt("key_drawer_icon_size_percent", iconSizePercent).apply()
            }
            updateIconSizeControls()
            updatePreview()
        }

        // Label
        binding.rowDrawerLabelToggle.setOnClickListener {
            binding.swDrawerLabelEnabled.toggle()
        }
        binding.swDrawerLabelEnabled.setOnCheckedChangeListener { _, isChecked ->
            labelVisible = isChecked
            binding.layoutDrawerLabelSubOptions.visibility = if (isChecked) View.VISIBLE else View.GONE
            prefs.edit().putBoolean("key_drawer_label_visible", isChecked).apply()
            updatePreview()
        }

        binding.rowDrawerFont.setOnClickListener { showFontDropdown() }
        binding.tvDrawerFontValue.setOnClickListener { showFontDropdown() }

        binding.rowDrawerShadow.setOnClickListener { binding.cbDrawerShadow.toggle() }
        binding.cbDrawerShadow.setOnCheckedChangeListener { _, isChecked ->
            labelShadow = isChecked
            prefs.edit().putBoolean("key_drawer_label_shadow", isChecked).apply()
            updatePreview()
        }

        binding.rowDrawerSingleLine.setOnClickListener { binding.cbDrawerSingleLine.toggle() }
        binding.cbDrawerSingleLine.setOnCheckedChangeListener { _, isChecked ->
            labelSingleLine = isChecked
            prefs.edit().putBoolean("key_drawer_label_single_line", isChecked).apply()
            updatePreview()
        }

        // Drawer Grid
        binding.rowDrawerGrid.setOnClickListener { showDrawerGridDialog() }

        // Color
        binding.rowDrawerColor.setOnClickListener {
            startActivity(DockColorActivity.createIntent(this, DockColorActivity.ColorTarget.APP_DRAWER))
        }

        // App Drawer Style
        binding.rowDrawerStyle.setOnClickListener { showDrawerStyleDropdown() }
        binding.tvDrawerStyleValue.setOnClickListener { showDrawerStyleDropdown() }

        // Transition animation
        binding.rowDrawerAnimation.setOnClickListener { showDrawerAnimationDropdown() }

        // Search bar placement
        binding.rowDrawerSearchBarPlacement.setOnClickListener {
            startActivity(
                Intent(this, SearchBarSettingsActivity::class.java)
                    .putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_DRAWER)
            )
        }
        binding.btnSearchBarSettings.setOnClickListener {
            startActivity(
                Intent(this, SearchBarSettingsActivity::class.java)
                    .putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_DRAWER)
            )
        }
        binding.tvDrawerSearchBarPlacementValue.setOnClickListener { showSearchBarPlacementDropdown() }

        // Tab bar placement
        binding.rowDrawerTabBarPlacement.setOnClickListener { showTabBarPlacementDialog() }
        binding.btnTabBarSettings.setOnClickListener { showTabBarPlacementDialog() }
        binding.tvDrawerTabBarPlacementValue.setOnClickListener { showTabBarPlacementDropdown() }

        // Frequently used apps (synced between Layout & Apps cards)
        binding.rowDrawerFrequentApps.setOnClickListener { binding.swDrawerFrequentApps.toggle() }
        binding.swDrawerFrequentApps.setOnCheckedChangeListener { _, isChecked ->
            frequentApps = isChecked
            if (binding.swDrawerAppsFrequentApps.isChecked != isChecked) {
                binding.swDrawerAppsFrequentApps.isChecked = isChecked
            }
            prefs.edit().putBoolean("key_drawer_frequent_apps", isChecked).apply()
        }

        // Frequently used shortcuts
        binding.rowDrawerFrequentShortcuts.setOnClickListener { binding.swDrawerFrequentShortcuts.toggle() }
        binding.swDrawerFrequentShortcuts.setOnCheckedChangeListener { _, isChecked ->
            frequentShortcuts = isChecked
            prefs.edit().putBoolean("key_drawer_frequent_shortcuts", isChecked).apply()
        }

        // Smart folders
        binding.rowDrawerSmartFolders.setOnClickListener { binding.swDrawerSmartFolders.toggle() }
        binding.swDrawerSmartFolders.setOnCheckedChangeListener { _, isChecked ->
            smartFolders = isChecked
            lifecycleScope.launch(Dispatchers.IO) {
                val repo = (application as? LauncherApplication)?.repository
                if (repo != null) {
                    repo.setSmartFoldersEnabled(isChecked)
                } else {
                    prefs.edit().putBoolean("key_drawer_smart_folders", isChecked).apply()
                }
            }
        }

        // Help improve folder
        binding.rowDrawerHelpImproveFolder.setOnClickListener { showHelpImproveDropdown() }
        binding.tvDrawerHelpImproveValue.setOnClickListener { showHelpImproveDropdown() }

        // Open app drawer
        binding.btnOpenDrawerSettings.setOnClickListener {
            startActivity(Intent(this, DrawerGroupsActivity::class.java))
        }
        binding.rowDrawerOpenAppDrawer.setOnClickListener { showOpenDrawerDropdown() }
        binding.tvOpenDrawerValue.setOnClickListener { showOpenDrawerDropdown() }

        // Pull to search
        binding.rowDrawerPullToSearch.setOnClickListener {
            if (searchBarPlacement != "None") binding.swDrawerPullToSearch.toggle()
        }
        binding.swDrawerPullToSearch.setOnCheckedChangeListener { _, isChecked ->
            pullToSearch = isChecked
            prefs.edit().putBoolean("key_drawer_pull_to_search", isChecked).apply()
        }

        // Show keyboard
        binding.rowDrawerShowKeyboard.setOnClickListener { binding.swDrawerShowKeyboard.toggle() }
        binding.swDrawerShowKeyboard.setOnCheckedChangeListener { _, isChecked ->
            showKeyboard = isChecked
            prefs.edit().putBoolean("key_drawer_show_keyboard", isChecked).apply()
        }

        // Fast scrollbar
        binding.rowDrawerFastScroll.setOnClickListener { binding.swDrawerFastScroll.toggle() }
        binding.swDrawerFastScroll.setOnCheckedChangeListener { _, isChecked ->
            fastScroll = isChecked
            prefs.edit().putBoolean("key_drawer_fastscroll", isChecked).apply()
        }

        // Apps Section
        binding.rowDrawerAppsFrequentApps.setOnClickListener { binding.swDrawerAppsFrequentApps.toggle() }
        binding.swDrawerAppsFrequentApps.setOnCheckedChangeListener { _, isChecked ->
            frequentApps = isChecked
            if (binding.swDrawerFrequentApps.isChecked != isChecked) {
                binding.swDrawerFrequentApps.isChecked = isChecked
            }
            prefs.edit().putBoolean("key_drawer_frequent_apps", isChecked).apply()
        }

        binding.rowDrawerGroups.setOnClickListener {
            startActivity(Intent(this, DrawerGroupsActivity::class.java))
        }

        binding.rowDrawerFoldersFirst.setOnClickListener { binding.swDrawerFoldersFirst.toggle() }
        binding.swDrawerFoldersFirst.setOnCheckedChangeListener { _, isChecked ->
            foldersFirst = isChecked
            prefs.edit().putBoolean("key_drawer_folders_first", isChecked).apply()
        }

        binding.rowDrawerHideApps.setOnClickListener { showHideAppsDialog() }

        // Horizontal Scroll Section
        binding.rowDrawerInfiniteScroll.setOnClickListener { binding.cbDrawerInfiniteScroll.toggle() }
        binding.cbDrawerInfiniteScroll.setOnCheckedChangeListener { _, isChecked ->
            infiniteScroll = isChecked
            prefs.edit().putBoolean("key_drawer_infinite_scroll", isChecked).apply()
        }

        binding.rowDrawerTransitionEffect.setOnClickListener { showTransitionEffectDropdown() }

        // Advanced Section
        binding.rowDrawerAutoClose.setOnClickListener { binding.cbDrawerAutoClose.toggle() }
        binding.cbDrawerAutoClose.setOnCheckedChangeListener { _, isChecked ->
            autoClose = isChecked
            prefs.edit().putBoolean("key_drawer_autoclose", isChecked).apply()
        }

        binding.rowDrawerRememberPosition.setOnClickListener { binding.cbDrawerRememberPosition.toggle() }
        binding.cbDrawerRememberPosition.setOnCheckedChangeListener { _, isChecked ->
            rememberPosition = isChecked
            prefs.edit().putBoolean("key_drawer_remember_position", isChecked).apply()
        }
    }

    private fun updateIconSizeControls() {
        binding.sbDrawerIconSize.progress = iconSizePercent
        binding.tvDrawerIconSizeValue.text = "$iconSizePercent%"
        binding.sbDrawerIconSize.isEnabled = !matchDesktopSize
        binding.btnDrawerIconSizeMinus.isEnabled = !matchDesktopSize
        binding.btnDrawerIconSizePlus.isEnabled = !matchDesktopSize
        val alpha = if (matchDesktopSize) 0.45f else 1f
        binding.sbDrawerIconSize.alpha = alpha
        binding.btnDrawerIconSizeMinus.alpha = alpha
        binding.btnDrawerIconSizePlus.alpha = alpha
    }

    private fun updatePullToSearchState() {
        val enabled = searchBarPlacement != "None"
        binding.rowDrawerPullToSearch.alpha = if (enabled) 1f else 0.5f
        binding.swDrawerPullToSearch.isEnabled = enabled
    }

    private fun saveIconSize() {
        getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            .edit()
            .putInt("key_drawer_icon_size_percent", iconSizePercent)
            .apply()
        updatePreview()
    }

    private fun showFontDropdown() {
        val fonts = arrayOf("Normal", "Medium", "Condensed", "Light")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDrawerFontValue, fonts) { chosen ->
            labelFont = chosen
            binding.tvDrawerFontValue.text = labelFont
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_drawer_label_font", labelFont)
                .apply()
            updatePreview()
        }
    }

    private fun showDrawerGridDialog() {
        val dialog = DrawerGridDialogFragment.newInstance()
        dialog.setOnGridSavedListener { cols, rows ->
            gridCols = cols
            gridRows = rows
            binding.tvDrawerGridSubtitle.text = "$gridRows x $gridCols"
        }
        dialog.show(supportFragmentManager, DrawerGridDialogFragment.TAG)
    }

    private fun showDrawerStyleDropdown() {
        val styles = arrayOf("Vertical", "List", "Horizontal")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDrawerStyleValue, styles) { chosen ->
            drawerStyle = chosen
            binding.tvDrawerStyleValue.text = drawerStyle
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_app_drawer_style", drawerStyle)
                .apply()
        }
    }

    private fun showDrawerAnimationDropdown() {
        val labels = arrayOf("Slide up", "Zoom", "Fade")
        val values = arrayOf("SLIDE", "ZOOM", "FADE")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDrawerAnimationValue, labels) { chosen ->
            val idx = labels.indexOf(chosen).coerceAtLeast(0)
            drawerAnimation = values[idx]
            binding.tvDrawerAnimationValue.text = labels[idx]
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_drawer_animation", drawerAnimation)
                .apply()
        }
    }

    private fun showSearchBarPlacementDropdown() {
        val placements = arrayOf("Top", "Bottom", "None")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDrawerSearchBarPlacementValue, placements) { chosen ->
            searchBarPlacement = chosen
            binding.tvDrawerSearchBarPlacementValue.text = searchBarPlacement
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_search_bar_placement_drawer", searchBarPlacement)
                .apply()
            updatePullToSearchState()
            updatePreview()
        }
    }

    private fun showTabBarPlacementDropdown() {
        val placements = arrayOf("None", "Top", "Bottom")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDrawerTabBarPlacementValue, placements) { chosen ->
            tabBarPlacement = chosen
            binding.tvDrawerTabBarPlacementValue.text = tabBarPlacement
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_drawer_tab_bar_placement", tabBarPlacement)
                .apply()
            updatePreview()
        }
    }

    private fun showTabBarPlacementDialog() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val dialogBinding = com.example.launcherai.databinding.DialogTabBarPlacementBinding.inflate(layoutInflater)

        dialogBinding.tvTabTypeValue.text = tabType
        dialogBinding.cbIsolateTabs.isChecked = isolateTabs
        dialogBinding.cbTabActionSearch.isChecked = tabActionSearch
        dialogBinding.cbTabActionPlayStore.isChecked = tabActionPlayStore
        dialogBinding.cbTabActionMenu.isChecked = tabActionMenu

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        val activityContent = window.decorView.findViewById<View>(android.R.id.content)
        val applyActivityBlur = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(
                    RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
                )
            }
        }
        applyActivityBlur()
        dialog.setOnDismissListener {
            activePopup?.dismiss()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(null)
            }
        }

        dialogBinding.rowTabType.setOnClickListener {
            val anchor = dialogBinding.tvTabTypeValue
            activePopup?.dismiss()

            val dp: (Int) -> Int = { value ->
                (value * resources.displayMetrics.density).toInt()
            }
            val dpF: (Float) -> Float = { value ->
                value * resources.displayMetrics.density
            }

            val card = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                minimumWidth = dp(119)
                elevation = dpF(8f)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    setColor(android.graphics.Color.parseColor("#222736"))
                    setStroke(dp(1), android.graphics.Color.parseColor("#2B2D36"))
                    cornerRadius = dpF(12f)
                }
            }

            val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.poppins_medium)
            val options = arrayOf("Classic", "Bubble")
            lateinit var popup: android.widget.PopupWindow

            options.forEachIndexed { index, option ->
                val itemView = android.widget.TextView(this).apply {
                    text = option
                    setTextColor(android.graphics.Color.WHITE)
                    setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 16f)
                    typeface = poppinsMedium
                    includeFontPadding = false
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    setOnClickListener {
                        tabType = option
                        dialogBinding.tvTabTypeValue.text = tabType
                        prefs.edit().putString("key_drawer_tab_type", tabType).apply()
                        updatePreview()
                        popup.dismiss()
                    }
                }
                card.addView(itemView)

                if (index < options.lastIndex) {
                    val divider = View(this).apply {
                        setBackgroundColor(android.graphics.Color.parseColor("#353A48"))
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                            dpF(1.5f).toInt().coerceAtLeast(1)
                        ).apply {
                            topMargin = dp(10)
                            bottomMargin = dp(10)
                        }
                    }
                    card.addView(divider)
                }
            }

            card.measure(
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            )
            val popupWidth = maxOf(dp(119), card.measuredWidth)

            popup = android.widget.PopupWindow(
                card,
                popupWidth,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                true
            ).apply {
                isOutsideTouchable = true
                elevation = dpF(8f)
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                setOnDismissListener {
                    if (activePopup === this) activePopup = null
                }
            }

            activePopup = popup
            val xOff = anchor.width - popupWidth
            popup.showAsDropDown(anchor, xOff, dp(6), android.view.Gravity.START)
        }
        dialogBinding.tvTabTypeValue.setOnClickListener { dialogBinding.rowTabType.performClick() }

        dialogBinding.rowIsolateTabs.setOnClickListener { dialogBinding.cbIsolateTabs.toggle() }
        dialogBinding.cbIsolateTabs.setOnCheckedChangeListener { _, isChecked ->
            isolateTabs = isChecked
            prefs.edit().putBoolean("key_drawer_isolate_tabs", isChecked).apply()
        }

        dialogBinding.rowTabActionSearch.setOnClickListener { dialogBinding.cbTabActionSearch.toggle() }
        dialogBinding.cbTabActionSearch.setOnCheckedChangeListener { _, isChecked ->
            tabActionSearch = isChecked
            prefs.edit().putBoolean("key_drawer_tab_action_search", isChecked).apply()
            updatePreview()
        }

        dialogBinding.rowTabActionPlayStore.setOnClickListener { dialogBinding.cbTabActionPlayStore.toggle() }
        dialogBinding.cbTabActionPlayStore.setOnCheckedChangeListener { _, isChecked ->
            tabActionPlayStore = isChecked
            prefs.edit().putBoolean("key_drawer_tab_action_play_store", isChecked).apply()
            updatePreview()
        }

        dialogBinding.rowTabActionMenu.setOnClickListener { dialogBinding.cbTabActionMenu.toggle() }
        dialogBinding.cbTabActionMenu.setOnCheckedChangeListener { _, isChecked ->
            tabActionMenu = isChecked
            prefs.edit().putBoolean("key_drawer_tab_action_menu", isChecked).apply()
            updatePreview()
        }

        dialog.show()
        dialog.window?.let { w ->
            w.setBackgroundDrawableResource(android.R.color.transparent)
            w.setDimAmount(0.5f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                w.setBackgroundBlurRadius(12)
            }
        }
    }

    private fun showHelpImproveDropdown() {
        val options = arrayOf("Don't send", "Send")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDrawerHelpImproveValue, options) { chosen ->
            helpImproveFolder = chosen
            binding.tvDrawerHelpImproveValue.text = helpImproveFolder
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_drawer_help_improve_folder", helpImproveFolder)
                .apply()
        }
    }

    private fun showOpenDrawerDropdown() {
        val options = arrayOf("Swipe", "Button", "Both")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvOpenDrawerValue, options) { chosen ->
            openDrawerMode = chosen
            binding.tvOpenDrawerValue.text = openDrawerMode
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_drawer_open_mode", openDrawerMode)
                .putBoolean("key_drawer_swipe_to_open", openDrawerMode != "Button")
                .apply()
        }
    }

    private fun showTransitionEffectDropdown() {
        val labels = arrayOf("None", "Simple", "Cube", "Card stack", "Tablet", "Revolving door", "Flip")
        val values = arrayOf("NONE", "SIMPLE", "CUBE", "CARD_STACK", "TABLET", "REVOLVING_DOOR", "FLIP")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.rowDrawerTransitionEffect, labels) { chosen ->
            val idx = labels.indexOf(chosen).coerceAtLeast(0)
            transitionEffect = values[idx]
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("key_drawer_transition_effect", transitionEffect)
                .apply()
            updateTransitionEffectSubtitle()
        }
    }

    private fun updateTransitionEffectSubtitle() {
        val label = when (transitionEffect.uppercase()) {
            "SIMPLE" -> "Simple"
            "CUBE" -> "Cube"
            "CARD_STACK" -> "Card stack"
            "TABLET" -> "Tablet"
            "REVOLVING_DOOR" -> "Revolving door"
            "FLIP" -> "Flip"
            else -> "Apply smooth effects when navigating between pages."
        }
        binding.tvDrawerTransitionEffectSubtitle.text = label
    }

    private fun animationLabel(value: String): String = when (value.uppercase()) {
        "ZOOM" -> "Zoom"
        "FADE" -> "Fade"
        else -> "Slide up"
    }

    private fun updateDrawerGroupsSubtitle() {
        lifecycleScope.launch(Dispatchers.IO) {
            val folders = (application as? LauncherApplication)?.repository?.getDrawerFoldersWithChildrenSync()
                ?: emptyList()
            withContext(Dispatchers.Main) {
                binding.tvDrawerGroupsSubtitle.text = when (folders.size) {
                    0 -> "Customize folders in the drawer"
                    1 -> "1 drawer folder configured"
                    else -> "${folders.size} drawer folders configured"
                }
            }
        }
    }

    private fun updateHideAppsSubtitle() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val hidden = prefs.getStringSet("key_hidden_packages", emptySet()) ?: emptySet()
        binding.tvDrawerHideAppsSubtitle.text = when (hidden.size) {
            0 -> "None hidden"
            1 -> "1 application hidden"
            else -> "${hidden.size} applications hidden"
        }
    }

    private fun showHideAppsDialog() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val hidden = prefs.getStringSet("key_hidden_packages", emptySet()) ?: emptySet()
        val dialog = HiddenAppsDialogFragment.newInstance(
            hiddenPackages = hidden,
            apps = null
        ) { _ ->
            updateHideAppsSubtitle()
        }
        dialog.show(supportFragmentManager, HiddenAppsDialogFragment.TAG)
    }

    private fun updatePreview() {
        val density = resources.displayMetrics.density

        // Drawer surface tint over wallpaper preview
        binding.viewPreviewOverlay.setBackgroundColor(drawerSurfaceColor)

        // Search bar pill preview
        binding.llDrawerPreviewSearchBar.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 500f * density
            setColor(searchBarSurfaceColor)
        }
        binding.ivPreviewSearchLogo.setColorFilter(searchBarAccentColor)
        binding.ivPreviewSearchMic.setColorFilter(searchBarAccentColor)
        binding.ivPreviewSearchSun.setColorFilter(searchBarAccentColor)

        // Tab bar Classic vs Bubble preview + menu action icons
        val isBubble = tabType.equals("Bubble", ignoreCase = true)
        binding.llDrawerPreviewTabBar.background = null
        if (isBubble) {
            binding.flPreviewTabPill.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 500f * density
                setColor(searchBarSurfaceColor)
            }
            binding.viewPreviewTabClassicIndicator.visibility = View.GONE
            binding.viewPreviewTabClassicDivider.visibility = View.GONE
        } else {
            binding.flPreviewTabPill.background = null
            binding.viewPreviewTabClassicIndicator.visibility = View.VISIBLE
            binding.viewPreviewTabClassicDivider.visibility = View.VISIBLE
        }

        binding.ivTabPreviewSearch.visibility = if (tabActionSearch) View.VISIBLE else View.GONE
        binding.ivTabPreviewPlayStore.visibility = if (tabActionPlayStore) View.VISIBLE else View.GONE
        binding.ivTabPreviewMenu.visibility = if (tabActionMenu) View.VISIBLE else View.GONE
        val hasTabActions = tabActionSearch || tabActionPlayStore || tabActionMenu
        binding.llPreviewTabActions.visibility = if (hasTabActions) View.VISIBLE else View.GONE

        // Reorder Search bar & Tab bar inside llPreviewContent based on Top / Bottom / None
        val previewParent = binding.llPreviewContent
        val searchView = binding.llDrawerPreviewSearchBar
        val tabView = binding.llDrawerPreviewTabBar
        val iconsView = binding.rowPreviewIcons

        val showSearchTop = searchBarPlacement.equals("Top", ignoreCase = true)
        val showSearchBottom = searchBarPlacement.equals("Bottom", ignoreCase = true)
        val showTabTop = tabBarPlacement.equals("Top", ignoreCase = true)
        val showTabBottom = tabBarPlacement.equals("Bottom", ignoreCase = true)

        searchView.visibility = if (showSearchTop || showSearchBottom) View.VISIBLE else View.GONE
        tabView.visibility = if (showTabTop || showTabBottom) View.VISIBLE else View.GONE

        previewParent.removeAllViews()
        if (showSearchTop) previewParent.addView(searchView)
        if (showTabTop) previewParent.addView(tabView)
        previewParent.addView(iconsView)
        if (showTabBottom) previewParent.addView(tabView)
        if (showSearchBottom) previewParent.addView(searchView)

        val gapPx = (10f * density).toInt()
        (searchView.layoutParams as? android.widget.LinearLayout.LayoutParams)?.apply {
            topMargin = if (showSearchBottom) gapPx else 0
            bottomMargin = if (showSearchTop && showTabTop) gapPx else 0
            searchView.layoutParams = this
        }
        (tabView.layoutParams as? android.widget.LinearLayout.LayoutParams)?.apply {
            topMargin = if (showTabBottom) gapPx else 0
            bottomMargin = 0
            tabView.layoutParams = this
        }
        (iconsView.layoutParams as? android.widget.LinearLayout.LayoutParams)?.apply {
            topMargin = if (showSearchTop || showTabTop) gapPx else 0
            bottomMargin = 0
            iconsView.layoutParams = this
        }

        val previewIcons = listOf(
            binding.ivPreview1,
            binding.ivPreview2,
            binding.ivPreview3,
            binding.ivPreview4
        )
        val previewLabels = listOf(
            binding.tvPreview1,
            binding.tvPreview2,
            binding.tvPreview3,
            binding.tvPreview4
        )

        val baseIconDp = 42f
        val iconPx = (baseIconDp * density * (iconSizePercent / 100f)).toInt()
        previewIcons.forEach { iv ->
            iv.layoutParams = iv.layoutParams.apply {
                width = iconPx
                height = iconPx
            }
        }

        val typeface = when (labelFont) {
            "Medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            "Condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            "Light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            else -> Typeface.DEFAULT
        }

        previewLabels.forEach { tv ->
            if (!labelVisible) {
                tv.visibility = View.GONE
            } else {
                tv.visibility = View.VISIBLE
                tv.typeface = typeface
                tv.setTextColor(labelColor)
                if (labelShadow) {
                    tv.setShadowLayer(4f, 0f, 2f, 0x99000000.toInt())
                } else {
                    tv.setShadowLayer(0f, 0f, 0f, 0)
                }
                if (labelSingleLine) {
                    tv.maxLines = 1
                    tv.isSingleLine = true
                } else {
                    tv.maxLines = 2
                    tv.isSingleLine = false
                }
            }
        }
    }
}
