package com.example.launcherai.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.example.launcherai.data.repository.GridChangeResult
import com.example.launcherai.databinding.ActivityHomeScreenSettingsBinding
import kotlinx.coroutines.launch


class HomeScreenSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeScreenSettingsBinding
    private var activePopup: PopupWindow? = null

    // Current State
    private var iconSizePercent: Int = 100
    private var labelVisible: Boolean = true
    private var labelSizePercent: Int = 100
    private var labelFont: String = "Normal"
    private var labelColor: Int = Color.WHITE
    private var labelShadow: Boolean = true
    private var labelSingleLine: Boolean = true

    private var gridCols: Int = 5
    private var gridRows: Int = 6
    private var paddingHorizontalStep: Int = 0
    private var paddingVerticalStep: Int = 0

    // Search Placement State
    private var searchBarPlacement: String = "DOCK_BELOW"

    // Scroll & Page Transitions State
    private var wallpaperScroll: String = "ON"
    private var widgetCornerRadius: Int = 16
    private var transitionEffect: String = "SIMPLE"
    private var infiniteScroll: Boolean = false
    private var pageIndicatorStyle: String = "DOTS"
    private var pageIndicatorColor: Int = Color.WHITE

    // New Apps State
    private var addIconToHome: Boolean = false

    // Advanced State
    private var desktopLock: Boolean = false
    private var desktopShadow: Boolean = false
    private var widgetOverlap: Boolean = false
    private var overlapWhenPlacing: Boolean = false
    private var wallpaperZoomEffects: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(this, isLightTheme = false, transparentBars = false, hideNavigationBar = true)
        binding = ActivityHomeScreenSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        loadPreferences()
        setupViews()
        setupListeners()
        updatePreview()
    }

    private fun loadPreferences() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        iconSizePercent = prefs.getInt("key_icon_size_percent", 100)
        labelVisible = prefs.getBoolean("key_label_visible", true)
        labelSizePercent = prefs.getInt("key_label_size_percent", 100)
        labelFont = prefs.getString("key_label_font", "Normal") ?: "Normal"
        labelColor = prefs.getInt("key_label_color", Color.WHITE)
        labelShadow = prefs.getBoolean("key_label_shadow", true)
        labelSingleLine = prefs.getBoolean("key_label_single_line", true)

        val repository = (application as LauncherApplication).repository
        val currentGrid = repository.getGridConfig()
        gridCols = currentGrid.cols
        gridRows = currentGrid.rows

        paddingHorizontalStep = prefs.getInt("key_desktop_padding_horizontal", 0)
        paddingVerticalStep = prefs.getInt("key_desktop_padding_vertical", 0)

        searchBarPlacement = prefs.getString("key_search_bar_placement_home", "DOCK_BELOW") ?: "DOCK_BELOW"

        wallpaperScroll = prefs.getString("key_wallpaper_scroll", "ON") ?: "ON"
        widgetCornerRadius = prefs.getInt("key_widget_corner_radius", 16)
        transitionEffect = prefs.getString("key_page_transition_effect", "SIMPLE") ?: "SIMPLE"
        infiniteScroll = prefs.getBoolean("key_infinite_scroll", false)
        pageIndicatorStyle = prefs.getString("key_page_indicator_style", "DOTS") ?: "DOTS"
        pageIndicatorColor = prefs.getInt("key_page_indicator_color", Color.WHITE)

        addIconToHome = prefs.getBoolean("key_add_icon_to_home", false)

        desktopLock = prefs.getBoolean("key_desktop_lock", false)
        desktopShadow = prefs.getBoolean("key_desktop_shadow", false)
        widgetOverlap = prefs.getBoolean("key_widget_overlap", false)
        overlapWhenPlacing = prefs.getBoolean("key_overlap_when_placing", false)
        wallpaperZoomEffects = prefs.getBoolean("key_wallpaper_zoom_effects", false)
    }

    private fun setupViews() {
        binding.tvIconSizeValue.text = "$iconSizePercent%"
        binding.sbIconSize.progress = iconSizePercent

        binding.swLabelEnabled.isChecked = labelVisible
        binding.layoutLabelSubOptions.visibility = if (labelVisible) View.VISIBLE else View.GONE

        binding.tvLabelSizeValue.text = "$labelSizePercent%"
        binding.sbLabelSize.progress = labelSizePercent

        binding.tvFontValue.text = labelFont
        binding.swShadowEnabled.isChecked = labelShadow
        binding.swSingleLineEnabled.isChecked = labelSingleLine

        updateGridSubtitle()
        updatePaddingSubtitle()
        updateDockSubtitle()
        updateSearchBarPlacementUI()
        updateScrollSectionUI()
        binding.swAddIconToHome.isChecked = addIconToHome
        updateAdvancedSectionUI()
    }

    override fun onResume() {
        super.onResume()
        loadPreferences()
        applyHomeScreenSettingsStyle()
        updateGridSubtitle()
        updatePaddingSubtitle()
        updateDockSubtitle()
        updateSearchBarPlacementUI()
        updateScrollSectionUI()
        binding.swAddIconToHome.isChecked = addIconToHome
        updateAdvancedSectionUI()
    }

    private fun applyHomeScreenSettingsStyle() {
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
            binding.tvSectionLayout,
            binding.tvSectionSearch,
            binding.tvSectionScroll,
            binding.tvSectionNewApps,
            binding.tvSectionAdvanced
        ).forEach { it.setTextColor(textPrimary) }

        listOf(
            binding.swLabelEnabled,
            binding.swAddIconToHome,
            binding.swLockLayout,
            binding.swWidgetOverlap
        ).forEach { sw ->
            sw.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, accent)
        }

        listOf(
            binding.swShadowEnabled,
            binding.swSingleLineEnabled,
            binding.swShowShadow,
            binding.swOverlapWhenPlacing,
            binding.swWallpaperZoomEffects
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        listOf(
            binding.tvFontValue,
            binding.tvSearchBarPlacementSubtitle,
            binding.tvWallpaperScrollingValue,
            binding.pillPageIndicator
        ).forEach { pill ->
            pill.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        }

        val chevronTint = android.content.res.ColorStateList.valueOf(textPrimary)
        listOf(
            binding.tvFontValue,
            binding.tvSearchBarPlacementSubtitle,
            binding.tvWallpaperScrollingValue
        ).forEach { tv ->
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(tv, chevronTint)
        }
        binding.ivSearchBarPlacementSettings.setColorFilter(textPrimary)

        // Apply identical bg_ls_card styling to all setting cards in the ScrollView
        val scrollChild = (binding.root.getChildAt(2) as? android.widget.ScrollView)?.getChildAt(0) as? android.view.ViewGroup
        if (scrollChild != null) {
            for (i in 0 until scrollChild.childCount) {
                val child = scrollChild.getChildAt(i)
                if (child is android.view.ViewGroup && child.id !in setOf(
                        binding.tvSectionLayout.id,
                        binding.tvSectionSearch.id,
                        binding.tvSectionScroll.id,
                        binding.tvSectionNewApps.id,
                        binding.tvSectionAdvanced.id
                    )
                ) {
                    child.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
                    applyCardContentTheme(child, textPrimary, textSecondary, accent)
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
                        binding.tvTransitionEffectValue.id -> child.setTextColor(accent)
                        binding.tvFontValue.id,
                        binding.tvSearchBarPlacementSubtitle.id,
                        binding.tvWallpaperScrollingValue.id,
                        binding.tvPageIndicatorValue.id -> child.setTextColor(textPrimary)
                        else -> child.setTextColor(
                            if (child.textSize <= secondaryThresholdPx) textSecondary else textPrimary
                        )
                    }
                }
                is ImageView -> {
                    if (child.id == binding.ivDesktopGridPreview.id) {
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

    private fun updateSearchBarPlacementUI() {
        binding.tvSearchBarPlacementSubtitle.text = when (searchBarPlacement) {
            "NONE" -> getString(R.string.hs_placement_none)
            "WIDGET" -> getString(R.string.hs_placement_widget)
            "PERSISTENT", "TOP" -> getString(R.string.hs_placement_persistent)
            "DOCK_ABOVE" -> getString(R.string.setup_placement_dock_above)
            else -> getString(R.string.setup_placement_dock_below)
        }
        binding.ivSearchBarPlacementSettings.visibility =
            if (searchBarPlacement == "NONE") View.GONE else View.VISIBLE
    }

    private fun updateAdvancedSectionUI() {
        binding.swLockLayout.isChecked = desktopLock
        binding.swShowShadow.isChecked = desktopShadow
        binding.swWidgetOverlap.isChecked = widgetOverlap
        binding.swOverlapWhenPlacing.isChecked = overlapWhenPlacing
        binding.swWallpaperZoomEffects.isChecked = wallpaperZoomEffects

        binding.swOverlapWhenPlacing.isEnabled = widgetOverlap
        binding.rowOverlapWhenPlacing.alpha = if (widgetOverlap) 1.0f else 0.45f
    }

    private fun updateScrollSectionUI() {
        binding.tvWallpaperScrollingValue.text = when (wallpaperScroll) {
            "OFF" -> "Off"
            "REVERSE" -> "Reverse"
            else -> "On"
        }
        binding.tvWidgetCornerRadiusValue.text = "${widgetCornerRadius}dp"
        binding.sbWidgetCornerRadius.progress = widgetCornerRadius
        binding.tvTransitionEffectValue.text = WorkspacePageTransformer.Effect.fromString(transitionEffect).displayName
        binding.swInfiniteScroll.isChecked = infiniteScroll

        binding.tvPageIndicatorValue.text = when (pageIndicatorStyle) {
            "LINE" -> "Line"
            "NONE" -> "None"
            else -> "Dots"
        }
        binding.viewPageIndicatorColorSwatch.backgroundTintList = android.content.res.ColorStateList.valueOf(pageIndicatorColor)
        binding.viewPageIndicatorColorSwatch.visibility = if (pageIndicatorStyle == "NONE") View.GONE else View.VISIBLE
    }

    private fun updateDockSubtitle() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val dockEnabled = prefs.getBoolean("key_dock_enabled", true)
        val repository = (application as LauncherApplication).repository
        val dockIcons = repository.getDockCapacity()
        val dockBg = prefs.getString("key_dock_bg_style", "Transparent") ?: "Transparent"
        binding.tvDockSubtitle.text = if (dockEnabled) {
            "$dockIcons icons • $dockBg"
        } else {
            "Disabled"
        }
    }

    private fun updateGridSubtitle() {
        binding.tvDesktopGridSubtitle.text = "$gridRows ✕ $gridCols"
    }

    private fun stepToLabel(step: Int): String = when (step) {
        1 -> "Small"
        2 -> "Medium"
        3 -> "Large"
        else -> "None"
    }

    private fun updatePaddingSubtitle() {
        binding.tvPaddingSubtitle.text = "${stepToLabel(paddingHorizontalStep)} ✕ ${stepToLabel(paddingVerticalStep)}"
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        // Icon Size controls
        binding.btnIconSizeMinus.setOnClickListener {
            if (iconSizePercent > 70) {
                iconSizePercent -= 5
                binding.sbIconSize.progress = iconSizePercent
                saveIconSize()
            }
        }

        binding.btnIconSizePlus.setOnClickListener {
            if (iconSizePercent < 150) {
                iconSizePercent += 5
                binding.sbIconSize.progress = iconSizePercent
                saveIconSize()
            }
        }

        binding.sbIconSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                iconSizePercent = progress
                binding.tvIconSizeValue.text = "$iconSizePercent%"
                updatePreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                saveIconSize()
            }
        })

        // Label Switch
        binding.swLabelEnabled.setOnCheckedChangeListener { _, isChecked ->
            labelVisible = isChecked
            binding.layoutLabelSubOptions.visibility = if (isChecked) View.VISIBLE else View.GONE
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_label_visible", isChecked).apply()
            updatePreview()
        }

        binding.rowLabelToggle.setOnClickListener {
            binding.swLabelEnabled.toggle()
        }

        // Label Size Slider
        binding.sbLabelSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                labelSizePercent = progress
                binding.tvLabelSizeValue.text = "$labelSizePercent%"
                updatePreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                prefs.edit().putInt("key_label_size_percent", labelSizePercent).apply()
            }
        })

        // Font family selection popup
        binding.rowFont.setOnClickListener {
            showFontDialog()
        }
        binding.tvFontValue.setOnClickListener {
            showFontDialog()
        }

        // Shadow Switch
        binding.swShadowEnabled.setOnCheckedChangeListener { _, isChecked ->
            labelShadow = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_label_shadow", isChecked).apply()
            updatePreview()
        }
        binding.rowShadow.setOnClickListener {
            binding.swShadowEnabled.toggle()
        }

        // Single line Switch
        binding.swSingleLineEnabled.setOnCheckedChangeListener { _, isChecked ->
            labelSingleLine = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_label_single_line", isChecked).apply()
            updatePreview()
        }
        binding.rowSingleLine.setOnClickListener {
            binding.swSingleLineEnabled.toggle()
        }

        // Desktop Grid row
        binding.rowDesktopGrid.setOnClickListener {
            showDesktopGridDialog()
        }

        // Padding row
        binding.rowPadding.setOnClickListener {
            showPaddingDialog()
        }

        // Dock row
        binding.rowDock.setOnClickListener {
            startActivity(android.content.Intent(this, DockSettingsActivity::class.java))
        }

        // Search Placement Listener
        binding.rowSearchBarPlacement.setOnClickListener {
            showSearchBarPlacementDialog()
        }
        binding.tvSearchBarPlacementSubtitle.setOnClickListener {
            showSearchBarPlacementDialog()
        }
        binding.ivSearchBarPlacementSettings.setOnClickListener {
            val intent = android.content.Intent(this, SearchBarSettingsActivity::class.java).apply {
                putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_DESKTOP)
            }
            startActivity(intent)
        }

        // Scroll & Transitions Listeners
        binding.rowWallpaperScrolling.setOnClickListener {
            showWallpaperScrollingDialog()
        }

        binding.rowWidgetCornerRadius.setOnClickListener {
            showWidgetCornerRadiusDialog()
        }

        binding.btnWidgetRadiusMinus.setOnClickListener {
            if (widgetCornerRadius > 0) {
                widgetCornerRadius = (widgetCornerRadius - 2).coerceAtLeast(0)
                binding.sbWidgetCornerRadius.progress = widgetCornerRadius
                saveWidgetCornerRadius()
            }
        }

        binding.btnWidgetRadiusPlus.setOnClickListener {
            if (widgetCornerRadius < 32) {
                widgetCornerRadius = (widgetCornerRadius + 2).coerceAtMost(32)
                binding.sbWidgetCornerRadius.progress = widgetCornerRadius
                saveWidgetCornerRadius()
            }
        }

        binding.sbWidgetCornerRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                widgetCornerRadius = progress
                binding.tvWidgetCornerRadiusValue.text = "${widgetCornerRadius}dp"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                saveWidgetCornerRadius()
            }
        })

        binding.rowTransitionEffect.setOnClickListener {
            showTransitionEffectDialog()
        }

        binding.rowInfiniteScroll.setOnClickListener {
            binding.swInfiniteScroll.toggle()
        }
        binding.swInfiniteScroll.setOnCheckedChangeListener { _, isChecked ->
            infiniteScroll = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_infinite_scroll", isChecked).apply()
        }

        binding.rowPageIndicator.setOnClickListener {
            showPageIndicatorDialog()
        }

        // New Apps Listeners
        binding.rowAddIconToHome.setOnClickListener {
            binding.swAddIconToHome.toggle()
        }
        binding.swAddIconToHome.setOnCheckedChangeListener { _, isChecked ->
            addIconToHome = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_add_icon_to_home", isChecked).apply()
        }

        // Advanced Listeners
        binding.rowLockLayout.setOnClickListener {
            binding.swLockLayout.toggle()
        }
        binding.swLockLayout.setOnCheckedChangeListener { _, isChecked ->
            desktopLock = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_desktop_lock", isChecked).apply()
        }

        binding.rowShowShadow.setOnClickListener {
            binding.swShowShadow.toggle()
        }
        binding.swShowShadow.setOnCheckedChangeListener { _, isChecked ->
            desktopShadow = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_desktop_shadow", isChecked).apply()
        }

        binding.rowWidgetOverlap.setOnClickListener {
            binding.swWidgetOverlap.toggle()
        }
        binding.swWidgetOverlap.setOnCheckedChangeListener { _, isChecked ->
            widgetOverlap = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_widget_overlap", isChecked).apply()
            if (!isChecked && overlapWhenPlacing) {
                overlapWhenPlacing = false
                prefs.edit().putBoolean("key_overlap_when_placing", false).apply()
            }
            updateAdvancedSectionUI()
        }

        binding.rowOverlapWhenPlacing.setOnClickListener {
            if (widgetOverlap) {
                binding.swOverlapWhenPlacing.toggle()
            }
        }
        binding.swOverlapWhenPlacing.setOnCheckedChangeListener { _, isChecked ->
            if (widgetOverlap) {
                overlapWhenPlacing = isChecked
                val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                prefs.edit().putBoolean("key_overlap_when_placing", isChecked).apply()
            }
        }

        binding.rowWallpaperZoomEffects.setOnClickListener {
            binding.swWallpaperZoomEffects.toggle()
        }
        binding.swWallpaperZoomEffects.setOnCheckedChangeListener { _, isChecked ->
            wallpaperZoomEffects = isChecked
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("key_wallpaper_zoom_effects", isChecked).apply()
        }
    }

    private fun saveIconSize() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("key_icon_size_percent", iconSizePercent).apply()
        updatePreview()
    }

    private fun saveWidgetCornerRadius() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("key_widget_corner_radius", widgetCornerRadius).apply()
        binding.tvWidgetCornerRadiusValue.text = "${widgetCornerRadius}dp"
    }

    private fun showFontDialog() {
        val fonts = arrayOf("Normal", "Medium", "Condensed", "Light")
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvFontValue, fonts) { chosen ->
            labelFont = chosen
            binding.tvFontValue.text = labelFont
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("key_label_font", labelFont).apply()
            updatePreview()
        }
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun showDesktopGridDialog() {
        val dialog = DesktopGridDialogFragment.newInstance()
        dialog.setOnGridSavedListener { cols, rows, subgrid ->
            lifecycleScope.launch {
                val repository = (application as LauncherApplication).repository
                val result = repository.setGridConfig(cols, rows)
                if (result is GridChangeResult.Success) {
                    gridCols = cols
                    gridRows = rows
                    updateGridSubtitle()
                } else if (result is GridChangeResult.Failure) {
                    Toast.makeText(this@HomeScreenSettingsActivity, result.reason, Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show(supportFragmentManager, DesktopGridDialogFragment.TAG)
    }

    private fun showPaddingDialog() {
        val dialog = PaddingDialogFragment.newInstance()
        dialog.setOnPaddingSavedListener { horizStep, vertStep ->
            paddingHorizontalStep = horizStep
            paddingVerticalStep = vertStep
            updatePaddingSubtitle()
        }
        dialog.show(supportFragmentManager, PaddingDialogFragment.TAG)
    }

    private fun updatePreview() {
        val previewIcons = listOf(
            binding.ivPreview1,
            binding.ivPreview2,
            binding.ivPreview3,
            binding.ivPreview4,
            binding.ivPreview5
        )
        val previewLabels = listOf(
            binding.tvPreview1,
            binding.tvPreview2,
            binding.tvPreview3,
            binding.tvPreview4,
            binding.tvPreview5
        )

        // Scale icons: base 48dp * (iconSizePercent / 100)
        val density = resources.displayMetrics.density
        val iconPx = (48f * density * (iconSizePercent / 100f)).toInt()
        previewIcons.forEach { iv ->
            iv.layoutParams = iv.layoutParams.apply {
                width = iconPx
                height = iconPx
            }
        }

        // Apply label visibility & typography
        val typeface = when (labelFont) {
            "Medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            "Condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            "Light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            else -> Typeface.DEFAULT
        }

        val baseTextSizeSp = 11f
        val scaledTextSize = baseTextSizeSp * (labelSizePercent / 100f)

        previewLabels.forEach { tv ->
            if (!labelVisible) {
                tv.visibility = View.GONE
            } else {
                tv.visibility = View.VISIBLE
                tv.textSize = scaledTextSize
                tv.typeface = typeface
                tv.setTextColor(labelColor)
                val isDark = ColorUtils.calculateLuminance(labelColor) < 0.5
                if (labelShadow) {
                    if (isDark) {
                        tv.setShadowLayer(3f, 0f, 1f, 0x44FFFFFF.toInt())
                    } else {
                        tv.setShadowLayer(4f, 0f, 2f, 0x88000000.toInt())
                    }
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

    private fun showWallpaperScrollingDialog() {
        val options = arrayOf("On", "Off", "Reverse")
        SetupDropdownPopup.show(this, binding.tvWallpaperScrollingValue, options) { selected ->
            wallpaperScroll = when (selected) {
                "Off" -> "OFF"
                "Reverse" -> "REVERSE"
                else -> "ON"
            }
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("key_wallpaper_scroll", wallpaperScroll).apply()
            updateScrollSectionUI()
        }
    }

    private fun showWidgetCornerRadiusDialog() {
        val dialog = WidgetCornerRadiusDialogFragment.newInstance()
        dialog.setOnRadiusSavedListener { radius ->
            widgetCornerRadius = radius
            updateScrollSectionUI()
        }
        dialog.show(supportFragmentManager, WidgetCornerRadiusDialogFragment.TAG)
    }

    private fun showTransitionEffectDialog() {
        val effects = WorkspacePageTransformer.Effect.entries.toTypedArray()
        val options = effects.map { it.displayName }.toTypedArray()
        val currentEffect = WorkspacePageTransformer.Effect.fromString(transitionEffect)
        val currentIndex = effects.indexOf(currentEffect).coerceAtLeast(0)

        AlertDialog.Builder(this)
            .setTitle("Transition effect")
            .setSingleChoiceItems(options, currentIndex) { dialog, which ->
                transitionEffect = effects[which].name
                val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                prefs.edit().putString("key_page_transition_effect", transitionEffect).apply()
                updateScrollSectionUI()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPageIndicatorDialog() {
        val options = arrayOf("Dots", "Line", "None", "Change Accent Color...")
        AlertDialog.Builder(this)
            .setTitle("Page indicator")
            .setItems(options) { dialog, which ->
                val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                when (which) {
                    0 -> {
                        pageIndicatorStyle = "DOTS"
                        prefs.edit().putString("key_page_indicator_style", "DOTS").apply()
                        updateScrollSectionUI()
                    }
                    1 -> {
                        pageIndicatorStyle = "LINE"
                        prefs.edit().putString("key_page_indicator_style", "LINE").apply()
                        updateScrollSectionUI()
                    }
                    2 -> {
                        pageIndicatorStyle = "NONE"
                        prefs.edit().putString("key_page_indicator_style", "NONE").apply()
                        updateScrollSectionUI()
                    }
                    3 -> {
                        showPageIndicatorColorDialog()
                    }
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPageIndicatorColorDialog() {
        val dialog = LabelColorDialogFragment.newInstance()
        dialog.setOnColorSavedListener { color ->
            pageIndicatorColor = color
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putInt("key_page_indicator_color", color).apply()
            updateScrollSectionUI()
        }
        dialog.show(supportFragmentManager, LabelColorDialogFragment.TAG)
    }

    private fun showSearchBarPlacementDialog() {
        val noneLabel = getString(R.string.hs_placement_none)
        val widgetLabel = getString(R.string.hs_placement_widget)
        val dockAboveLabel = getString(R.string.setup_placement_dock_above)
        val dockBelowLabel = getString(R.string.setup_placement_dock_below)
        val persistentLabel = getString(R.string.hs_placement_persistent)

        val options = arrayOf(noneLabel, widgetLabel, dockAboveLabel, dockBelowLabel, persistentLabel)
        val values = arrayOf("NONE", "WIDGET", "DOCK_ABOVE", "DOCK_BELOW", "PERSISTENT")

        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvSearchBarPlacementSubtitle, options) { chosen ->
            val index = options.indexOf(chosen).coerceAtLeast(0)
            searchBarPlacement = values[index]
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("key_search_bar_placement_home", searchBarPlacement).apply()
            updateSearchBarPlacementUI()
        }
    }
}
