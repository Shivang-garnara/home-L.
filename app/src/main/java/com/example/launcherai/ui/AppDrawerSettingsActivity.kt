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
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityAppDrawerSettingsBinding
import com.example.launcherai.databinding.DialogTabBarPlacementBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private var drawerAccentColor: Int = Color.parseColor("#06B6D4")
    private var hasCustomDrawerAccent: Boolean = false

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
        applyAppDrawerSettingsStyle()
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
        applyAppDrawerSettingsStyle()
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
        val adjustContrast = prefs.getBoolean("key_drawer_low_contrast_adjust", true)
        val hasCustomSurface = style.hasCustomSurface ||
            prefs.contains("key_drawer_background_color") ||
            prefs.contains("key_drawer_background_alpha")
        val rawSurface = prefs.getInt("key_drawer_background_color", style.surfaceColor)
        val alphaPercent = prefs.getInt("key_drawer_background_alpha", 0).coerceIn(0, 100)
        val alpha255 = (((100 - alphaPercent) * 255) / 100).coerceIn(0, 255)
        drawerSurfaceColor = if (hasCustomSurface && rawSurface != 0) {
            ColorUtils.setAlphaComponent(rawSurface, alpha255)
        } else {
            Color.TRANSPARENT
        }

        val hasCustomText = style.hasCustomText || prefs.contains("key_drawer_label_color")
        val rawLabel = if (hasCustomText) {
            prefs.getInt("key_drawer_label_color", style.textColor)
        } else {
            Color.WHITE
        }
        labelColor = if (adjustContrast && hasCustomSurface) {
            SearchBarConfig.resolveContrastColor(rawLabel, rawSurface, style.textMinContrast)
        } else {
            rawLabel
        }

        hasCustomDrawerAccent = style.hasCustomAccent || prefs.contains("key_drawer_fastscroll_color")
        val rawAccent = prefs.getInt("key_drawer_fastscroll_color", style.accentColor)
        drawerAccentColor = if (adjustContrast && hasCustomSurface) {
            SearchBarConfig.resolveContrastColor(rawAccent, rawSurface, style.accentMinContrast)
        } else {
            rawAccent
        }

        val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val searchCfg = SearchBarConfig.load(searchPrefs, SearchBarConfig.MODE_DRAWER)
        searchBarPlacement = prefs.getString("key_search_bar_placement_drawer", searchBarPlacement) ?: searchBarPlacement
        if (searchBarPlacement.equals("Hidden", ignoreCase = true)) searchBarPlacement = "None"
        binding.tvDrawerSearchBarPlacementValue.text = searchBarPlacement
        updatePullToSearchState()
        updatePlacementSettingsIcons()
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
        updatePlacementSettingsIcons()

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
            showOpenAppDrawerDialog()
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
            updatePreview()
        }
    }

    private fun showDrawerAnimationDropdown() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_transition_effect, null)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density

        val card = dialogView.findViewById<android.widget.LinearLayout>(R.id.cardTransitionDialog)
        val title = dialogView.findViewById<android.widget.TextView>(R.id.tvTransitionDialogTitle)
        val previewFrame = dialogView.findViewById<android.widget.FrameLayout>(R.id.frameTransitionPreview)
        val pagesContainer = dialogView.findViewById<android.widget.FrameLayout>(R.id.containerTransitionPages)
        val optionsContainer = dialogView.findViewById<android.widget.LinearLayout>(R.id.containerTransitionOptions)
        val btnCancel = dialogView.findViewById<android.widget.TextView>(R.id.btnTransitionCancel)
        (btnCancel.parent as? View)?.visibility = View.GONE

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(if (resolved.isDefaultDark) Color.parseColor("#1B1E27") else resolved.cardFill)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }
        previewFrame.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 10f * density
            setColor(Color.parseColor("#141720"))
        }
        previewFrame.foreground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 10f * density
            setColor(Color.TRANSPARENT)
            setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#888888"))
        }
        title.setTextColor(resolved.textPrimary)

        val padH = (10f * density).toInt()
        val padV = (10f * density).toInt()
        val sqColor = Color.parseColor("#D9D9D9")
        val sqRadius = 3f * density
        val sqSize = (22f * density).toInt()
        val sqGap = (6f * density).toInt()

        val previewPage = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
            )
            setPadding(padH, padV, padH, padV)

            addView(View(this@AppDrawerSettingsActivity).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    (22f * density).toInt()
                )
                background = GradientDrawable().apply {
                    cornerRadius = sqRadius
                    setColor(sqColor)
                }
            })

            addView(View(this@AppDrawerSettingsActivity).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(0, 0, 1f)
            })

            for (r in 0 until 2) {
                val row = android.widget.LinearLayout(this@AppDrawerSettingsActivity).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_HORIZONTAL
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        if (r > 0) topMargin = (6f * density).toInt()
                    }
                }
                for (c in 0 until 4) {
                    row.addView(View(this@AppDrawerSettingsActivity).apply {
                        layoutParams = android.widget.LinearLayout.LayoutParams(sqSize, sqSize).apply {
                            if (c > 0) marginStart = sqGap
                        }
                        background = GradientDrawable().apply {
                            cornerRadius = sqRadius
                            setColor(sqColor)
                        }
                    })
                }
                addView(row)
            }
        }
        pagesContainer.addView(previewPage)

        var pendingAnim = drawerAnimation.uppercase()
        if (pendingAnim !in listOf("ZOOM", "SLIDE", "FADE")) pendingAnim = "SLIDE"

        val previewAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1200L
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val p = anim.animatedValue as Float
                val h = pagesContainer.height.toFloat()
                when (pendingAnim) {
                    "ZOOM" -> {
                        val s = 0.72f + 0.28f * p
                        previewPage.scaleX = s
                        previewPage.scaleY = s
                        previewPage.translationY = 0f
                        previewPage.alpha = 0.15f + 0.85f * p
                    }
                    "FADE" -> {
                        previewPage.scaleX = 1f
                        previewPage.scaleY = 1f
                        previewPage.translationY = 0f
                        previewPage.alpha = p
                    }
                    else -> { // SLIDE
                        previewPage.scaleX = 1f
                        previewPage.scaleY = 1f
                        previewPage.translationY = (1f - p) * (h * 0.48f)
                        previewPage.alpha = 0.25f + 0.75f * p
                    }
                }
            }
        }

        val options = listOf(
            "ZOOM" to getString(R.string.drawer_anim_zoom),
            "SLIDE" to getString(R.string.drawer_anim_slide_up),
            "FADE" to getString(R.string.drawer_anim_fade)
        )
        val radioIndicators = mutableListOf<View>()
        val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.poppins_medium)
        val radioSize = (20f * density).toInt()
        val rowPadV = (8f * density).toInt()

        fun makeRadioDrawable(selected: Boolean): android.graphics.drawable.Drawable {
            if (!selected) {
                return GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.TRANSPARENT)
                    setStroke((1.5f * density).toInt().coerceAtLeast(1), Color.parseColor("#AEAEAE"))
                }
            }
            val outer = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke((1.5f * density).toInt().coerceAtLeast(1), resolved.accent)
            }
            val innerSize = (10f * density).toInt()
            val inner = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(resolved.accent)
                setSize(innerSize, innerSize)
            }
            return android.graphics.drawable.LayerDrawable(arrayOf(outer, inner)).apply {
                setLayerGravity(1, android.view.Gravity.CENTER)
            }
        }

        fun refreshRadioSelection() {
            options.forEachIndexed { idx, (value, _) ->
                radioIndicators[idx].background = makeRadioDrawable(value == pendingAnim)
            }
        }

        options.forEach { (value, labelText) ->
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, rowPadV, 0, rowPadV)
                setOnClickListener {
                    pendingAnim = value
                    drawerAnimation = value
                    binding.tvDrawerAnimationValue.text = labelText
                    getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("key_drawer_animation", drawerAnimation)
                        .apply()
                    refreshRadioSelection()
                    previewAnimator.cancel()
                    previewAnimator.start()
                }
            }

            val label = android.widget.TextView(this).apply {
                text = labelText
                textSize = 15f
                typeface = poppinsMedium
                setTextColor(resolved.textPrimary)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val radio = View(this).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(radioSize, radioSize)
            }
            radioIndicators.add(radio)
            row.addView(label)
            row.addView(radio)
            optionsContainer.addView(row)
        }
        refreshRadioSelection()

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val activityContent = window.decorView.findViewById<View>(android.R.id.content)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activityContent?.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }
        dialog.setOnDismissListener {
            previewAnimator.cancel()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(null)
            }
        }

        dialog.show()
        dialog.window?.let { w ->
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.5f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    w.setBackgroundBlurRadius(12)
                } catch (_: Throwable) {
                }
            }
            w.setLayout(
                (resources.displayMetrics.widthPixels - (32f * density).toInt()),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        previewFrame.post { previewAnimator.start() }
    }

    private fun updatePlacementSettingsIcons() {
        binding.btnSearchBarSettings.visibility =
            if (searchBarPlacement.equals("None", ignoreCase = true)) View.GONE else View.VISIBLE
        binding.btnTabBarSettings.visibility =
            if (tabBarPlacement.equals("None", ignoreCase = true)) View.GONE else View.VISIBLE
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
            updatePlacementSettingsIcons()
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
            updatePlacementSettingsIcons()
            updatePreview()
        }
    }

    private fun showTabBarPlacementDialog() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val dialogBinding = DialogTabBarPlacementBinding.inflate(layoutInflater)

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
            val options = arrayOf(
                getString(R.string.drawer_tab_type_classic),
                getString(R.string.drawer_tab_type_bubble)
            )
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
                try {
                    w.setBackgroundBlurRadius(12)
                } catch (_: Throwable) {
                }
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
            val bubbleColor = if (hasCustomDrawerAccent) drawerAccentColor else searchBarSurfaceColor
            binding.flPreviewTabPill.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 500f * density
                setColor(bubbleColor)
            }
            binding.tvPreviewTabLabel.setTextColor(
                if (ColorUtils.calculateLuminance(bubbleColor) > 0.65) Color.BLACK else Color.WHITE
            )
            binding.viewPreviewTabClassicIndicator.visibility = View.GONE
            binding.viewPreviewTabClassicDivider.visibility = View.GONE
        } else {
            binding.flPreviewTabPill.background = null
            binding.tvPreviewTabLabel.setTextColor(labelColor)
            binding.viewPreviewTabClassicIndicator.setBackgroundColor(
                if (hasCustomDrawerAccent) drawerAccentColor else Color.parseColor("#06B6D4")
            )
            binding.viewPreviewTabClassicDivider.setBackgroundColor(
                ColorUtils.setAlphaComponent(labelColor, 0x55)
            )
            binding.viewPreviewTabClassicIndicator.visibility = View.VISIBLE
            binding.viewPreviewTabClassicDivider.visibility = View.VISIBLE
        }

        binding.ivTabPreviewSearch.setColorFilter(labelColor)
        binding.ivTabPreviewPlayStore.setColorFilter(labelColor)
        binding.ivTabPreviewMenu.setColorFilter(labelColor)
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

        val previewItems = listOf(
            binding.itemPreview1,
            binding.itemPreview2,
            binding.itemPreview3,
            binding.itemPreview4
        )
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

        val isListStyle = drawerStyle.equals("List", ignoreCase = true)
        val isHorizontalStyle = drawerStyle.equals("Horizontal", ignoreCase = true)
        iconsView.orientation = if (isListStyle) {
            android.widget.LinearLayout.VERTICAL
        } else {
            android.widget.LinearLayout.HORIZONTAL
        }
        iconsView.gravity = if (isListStyle) {
            android.view.Gravity.START
        } else {
            android.view.Gravity.CENTER_HORIZONTAL
        }

        val baseIconDp = if (isListStyle) 26f else 42f
        val iconPx = (baseIconDp * density * (iconSizePercent / 100f)).toInt()
        previewItems.forEachIndexed { index, item ->
            if (isListStyle && index >= 2) {
                item.visibility = View.GONE
            } else {
                item.visibility = View.VISIBLE
            }
            item.orientation = if (isListStyle) {
                android.widget.LinearLayout.HORIZONTAL
            } else {
                android.widget.LinearLayout.VERTICAL
            }
            item.gravity = if (isListStyle) {
                android.view.Gravity.CENTER_VERTICAL
            } else {
                android.view.Gravity.CENTER
            }
            item.layoutParams = if (isListStyle) {
                android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = if (index == 0) (6f * density).toInt() else 0
                }
            } else {
                android.widget.LinearLayout.LayoutParams(
                    0,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
        }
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

        previewLabels.forEachIndexed { index, tv ->
            if (index == 0) {
                tv.text = getString(
                    if (isListStyle) {
                        R.string.drawer_preview_app_name_single
                    } else {
                        R.string.drawer_preview_app_name_multiline
                    }
                )
            }
            (tv.layoutParams as? android.widget.LinearLayout.LayoutParams)?.apply {
                if (isListStyle) {
                    marginStart = (12f * density).toInt()
                    topMargin = 0
                } else {
                    marginStart = 0
                    topMargin = (4f * density).toInt()
                }
                tv.layoutParams = this
            }
            tv.gravity = if (isListStyle) {
                android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            } else {
                android.view.Gravity.CENTER
            }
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
                if (labelSingleLine || isListStyle) {
                    tv.maxLines = 1
                    tv.isSingleLine = true
                } else {
                    tv.maxLines = 2
                    tv.isSingleLine = false
                }
            }
        }

        if (isHorizontalStyle) {
            val dotsRow = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = (8f * density).toInt()
                }
            }
            val activeDotColor = if (hasCustomDrawerAccent) drawerAccentColor else Color.parseColor("#06B6D4")
            val inactiveDotColor = ColorUtils.setAlphaComponent(labelColor, 0x55)
            val dotSize = (6f * density).toInt()
            val dotGap = (6f * density).toInt()
            for (i in 0 until 3) {
                val dot = View(this).apply {
                    layoutParams = android.widget.LinearLayout.LayoutParams(dotSize, dotSize).apply {
                        if (i < 2) marginEnd = dotGap
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(if (i == 0) activeDotColor else inactiveDotColor)
                    }
                }
                dotsRow.addView(dot)
            }
            val iconsIdx = previewParent.indexOfChild(iconsView)
            if (iconsIdx >= 0) {
                previewParent.addView(dotsRow, iconsIdx + 1)
            }
        }
    }

    private fun showOpenAppDrawerDialog() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val dialogView = layoutInflater.inflate(R.layout.dialog_open_app_drawer, null)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density

        val card = dialogView.findViewById<android.widget.LinearLayout>(R.id.cardOpenAppDrawerDialog)
        val tvTitle = dialogView.findViewById<android.widget.TextView>(R.id.tvOpenAppDrawerTitle)
        val rowHaptic = dialogView.findViewById<android.widget.LinearLayout>(R.id.rowOpenDrawerHaptic)
        val tvHapticLabel = dialogView.findViewById<android.widget.TextView>(R.id.tvOpenDrawerHapticLabel)
        val cbHaptic = dialogView.findViewById<android.widget.CheckBox>(R.id.cbOpenDrawerHaptic)
        val rowSwipeIndicator = dialogView.findViewById<android.widget.LinearLayout>(R.id.rowOpenDrawerSwipeIndicator)
        val tvSwipeTitle = dialogView.findViewById<android.widget.TextView>(R.id.tvOpenDrawerSwipeIndicatorTitle)
        val tvSwipeSubtitle = dialogView.findViewById<android.widget.TextView>(R.id.tvOpenDrawerSwipeIndicatorSubtitle)
        val swSwipeIndicator = dialogView.findViewById<android.widget.Switch>(R.id.swOpenDrawerSwipeIndicator)
//        val swSwipeIndicator = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.swOpenDrawerSwipeIndicator)
        val btnOk = dialogView.findViewById<android.widget.TextView>(R.id.btnOpenDrawerOk)

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(if (resolved.isDefaultDark) Color.parseColor("#1B1E27") else resolved.cardFill)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }
        tvTitle.setTextColor(resolved.textPrimary)
        tvHapticLabel.setTextColor(resolved.textPrimary)
        tvSwipeTitle.setTextColor(resolved.textPrimary)
        tvSwipeSubtitle.setTextColor(resolved.textSecondary)
        cbHaptic.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        if (!resolved.isDefaultDark || resolved.hasCustomAccent) {
            swSwipeIndicator.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        }

        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        btnOk.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        var hapticEnabled = prefs.getBoolean("key_drawer_haptic_feedback", true)
        var swipeIndicatorEnabled = prefs.getBoolean("key_drawer_swipe_indicator", true)
        cbHaptic.isChecked = hapticEnabled
        swSwipeIndicator.isChecked = swipeIndicatorEnabled

        rowHaptic.setOnClickListener { cbHaptic.toggle() }
        cbHaptic.setOnCheckedChangeListener { _, isChecked ->
            hapticEnabled = isChecked
        }

        rowSwipeIndicator.setOnClickListener { swSwipeIndicator.toggle() }
        swSwipeIndicator.setOnCheckedChangeListener { _, isChecked ->
            swipeIndicatorEnabled = isChecked
        }

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val activityContent = window.decorView.findViewById<View>(android.R.id.content)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activityContent?.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }
        dialog.setOnDismissListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(null)
            }
        }

        btnOk.setOnClickListener {
            prefs.edit()
                .putBoolean("key_drawer_haptic_feedback", hapticEnabled)
                .putBoolean("key_drawer_swipe_indicator", swipeIndicatorEnabled)
                .apply()
            dialog.dismiss()
        }

        dialog.show()
        dialog.window?.let { w ->
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.5f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    w.setBackgroundBlurRadius(12)
                } catch (_: Throwable) {
                }
            }
            w.setLayout(
                (resources.displayMetrics.widthPixels - (32f * density).toInt()),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun applyAppDrawerSettingsStyle() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val surface = resolved.surface
        val textPrimary = resolved.textPrimary
        val textSecondary = resolved.textSecondary
        val accent = resolved.accent
        val isLight = resolved.isLight

        SystemBarHelper.applySystemBars(this, isLightTheme = isLight, transparentBars = false, hideNavigationBar = true)
        @Suppress("DEPRECATION")
        window.statusBarColor = surface
        @Suppress("DEPRECATION")
        window.navigationBarColor = surface

        binding.root.setBackgroundColor(surface)
        binding.headerContainer.setBackgroundColor(surface)
        binding.btnBack.setColorFilter(textPrimary)
        (binding.headerContainer.getChildAt(1) as? TextView)?.setTextColor(textPrimary)

        listOf(
            binding.swDrawerLabelEnabled,
            binding.swDrawerFrequentApps,
            binding.swDrawerFrequentShortcuts,
            binding.swDrawerSmartFolders,
            binding.swDrawerPullToSearch,
            binding.swDrawerShowKeyboard,
            binding.swDrawerFastScroll,
            binding.swDrawerAppsFrequentApps,
            binding.swDrawerFoldersFirst
        ).forEach { sw ->
            sw.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, accent)
        }

        listOf(
            binding.cbDrawerMatchDesktopSize,
            binding.cbDrawerShadow,
            binding.cbDrawerSingleLine,
            binding.cbDrawerInfiniteScroll,
            binding.cbDrawerAutoClose,
            binding.cbDrawerRememberPosition
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        listOf(
            binding.tvDrawerFontValue,
            binding.tvDrawerStyleValue,
            binding.tvDrawerAnimationValue,
            binding.tvDrawerSearchBarPlacementValue,
            binding.tvDrawerTabBarPlacementValue,
            binding.tvOpenDrawerValue,
            binding.tvDrawerHelpImproveValue
        ).forEach { pill ->
            pill.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        }

        val chevronTint = android.content.res.ColorStateList.valueOf(textPrimary)
        listOf(
            binding.tvDrawerFontValue,
            binding.tvDrawerStyleValue,
            binding.tvDrawerAnimationValue,
            binding.tvDrawerSearchBarPlacementValue,
            binding.tvDrawerTabBarPlacementValue,
            binding.tvOpenDrawerValue,
            binding.tvDrawerHelpImproveValue
        ).forEach { tv ->
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(tv, chevronTint)
        }

        val scrollChild = (binding.root.getChildAt(2) as? android.widget.ScrollView)?.getChildAt(0) as? android.view.ViewGroup
        if (scrollChild != null) {
            val sectionIds = setOf(
                binding.tvSectionLayout.id
            )
            for (i in 0 until scrollChild.childCount) {
                val child = scrollChild.getChildAt(i)
                if (child is android.view.ViewGroup && child.id !in sectionIds) {
                    child.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
                    applyCardContentTheme(child, textPrimary, textSecondary, accent)
                } else if (child is TextView) {
                    child.setTextColor(textPrimary)
                }
            }
        }
    }

    private fun applyCardContentTheme(
        group: android.view.ViewGroup,
        textPrimary: Int,
        textSecondary: Int,
        accent: Int
    ) {
        val secondaryThresholdPx = resources.getDimension(com.intuit.ssp.R.dimen._10ssp) + 1f
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is TextView -> {
                    when (child.id) {
                        binding.tvDrawerTransitionEffectSubtitle.id -> child.setTextColor(accent)
                        binding.tvDrawerFontValue.id,
                        binding.tvDrawerStyleValue.id,
                        binding.tvDrawerAnimationValue.id,
                        binding.tvDrawerSearchBarPlacementValue.id,
                        binding.tvDrawerTabBarPlacementValue.id,
                        binding.tvOpenDrawerValue.id,
                        binding.tvDrawerHelpImproveValue.id -> child.setTextColor(textPrimary)
                        else -> child.setTextColor(
                            if (child.textSize <= secondaryThresholdPx) textSecondary else textPrimary
                        )
                    }
                }
                is ImageView -> {
                    if (child.id == binding.ivDrawerGridPreview.id) {
                        child.setColorFilter(accent)
                    } else {
                        child.setColorFilter(textPrimary)
                    }
                }
                is SeekBar -> {
                    val accentList = android.content.res.ColorStateList.valueOf(accent)
                    child.progressTintList = accentList
                    child.thumbTintList = accentList
                }
                is android.view.ViewGroup -> applyCardContentTheme(child, textPrimary, textSecondary, accent)
            }
        }
    }
}
