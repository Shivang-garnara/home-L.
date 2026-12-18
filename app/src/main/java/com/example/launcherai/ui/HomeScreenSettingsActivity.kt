package com.example.launcherai.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.graphics.ColorUtils
import android.view.LayoutInflater
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.data.repository.GridChangeResult
import com.example.launcherai.databinding.ActivityHomeScreenSettingsBinding
import kotlinx.coroutines.launch


class HomeScreenSettingsActivity : BaseActivity<ActivityHomeScreenSettingsBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityHomeScreenSettingsBinding {
        return ActivityHomeScreenSettingsBinding.inflate(inflater)
    }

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

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        loadBanner()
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

        binding.tvFontValue.text = getFontDisplayLabel(labelFont)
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

        binding.root.setBackgroundColor(surface)
        binding.headerContainer.setBackgroundColor(surface)
        binding.btnBack.setColorFilter(accent)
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
            binding.tvWallpaperScrollingValue,
            binding.tvWidgetCornerRadiusValue
        ).forEach { tv ->
            androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(tv, chevronTint)
        }
        binding.ivSearchBarPlacementSettings.setColorFilter(accent)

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
                    if (child.id == binding.ivDesktopGridPreview.id ||
                        child.id == binding.ivSearchBarPlacementSettings.id ||
                        child.id == binding.btnWidgetRadiusMinus.id ||
                        child.id == binding.btnWidgetRadiusPlus.id
                    ) {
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
            "OFF" -> getString(R.string.off)
            "REVERSE" -> getString(R.string.reverse)
            else -> getString(R.string.on)
        }
        binding.tvWidgetCornerRadiusValue.text = "${widgetCornerRadius}dp"
        binding.sbWidgetCornerRadius.progress = widgetCornerRadius
        binding.tvTransitionEffectValue.text = WorkspacePageTransformer.Effect.fromString(transitionEffect).getDisplayName(this)
        binding.swInfiniteScroll.isChecked = infiniteScroll

        binding.tvPageIndicatorValue.text = when (pageIndicatorStyle) {
            "LINE" -> "────"
            "SCALE_DOTS" -> "• ● •"
            "NONE" -> getString(R.string.off)
            else -> "• • •"
        }
        binding.viewPageIndicatorColorSwatch.backgroundTintList = android.content.res.ColorStateList.valueOf(pageIndicatorColor)
        binding.viewPageIndicatorColorSwatch.visibility = View.GONE
    }

    private fun updateDockSubtitle() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val dockEnabled = prefs.getBoolean("key_dock_enabled", true)
        val repository = (application as LauncherApplication).repository
        val dockIcons = repository.getDockCapacity()
        val rawDockBg = prefs.getString("key_dock_bg_style", "Transparent") ?: "Transparent"
        val dockBg = when (rawDockBg.lowercase()) {
            "transparent" -> getString(R.string.transparent)
            "custom" -> getString(R.string.custom_color)
            else -> rawDockBg
        }
        binding.tvDockSubtitle.text = if (dockEnabled) {
            getString(R.string.dock_subtitle_format, dockIcons, dockBg)
        } else {
            getString(R.string.disabled)
        }
    }

    private fun updateGridSubtitle() {
        binding.tvDesktopGridSubtitle.text = "$gridRows ✕ $gridCols"
    }

    private fun stepToLabel(step: Int): String = when (step) {
        1 -> getString(R.string.size_small)
        2 -> getString(R.string.size_medium)
        3 -> getString(R.string.size_large)
        else -> getString(R.string.none)
    }

    private fun updatePaddingSubtitle() {
        binding.tvPaddingSubtitle.text = "${stepToLabel(paddingHorizontalStep)} ✕ ${stepToLabel(paddingVerticalStep)}"
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            InterManager.updateCount()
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
            openActivityWithInter(android.content.Intent(this, DockSettingsActivity::class.java))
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
            openActivityWithInter(intent)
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

    private fun getFontDisplayLabel(key: String): String = when (key) {
        "Medium" -> getString(R.string.font_medium)
        "Condensed" -> getString(R.string.font_condensed)
        "Light" -> getString(R.string.font_light)
        else -> getString(R.string.font_normal)
    }

    private fun showFontDialog() {
        val fontKeys = arrayOf("Normal", "Medium", "Condensed", "Light")
        val fontDisplayLabels = arrayOf(
            getString(R.string.font_normal),
            getString(R.string.font_medium),
            getString(R.string.font_condensed),
            getString(R.string.font_light)
        )
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvFontValue, fontDisplayLabels) { chosenDisplay ->
            val index = fontDisplayLabels.indexOf(chosenDisplay)
            val chosenKey = if (index >= 0) fontKeys[index] else "Normal"
            labelFont = chosenKey
            binding.tvFontValue.text = chosenDisplay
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
        binding.ivPreview1.setImageResource(R.mipmap.ic_launcher)
        binding.tvPreview1.text = getString(R.string.app_name)
        binding.ivPreview2.setImageResource(R.drawable.ic_messages)
        binding.tvPreview2.text = "Messages"
        binding.ivPreview3.setImageResource(R.drawable.ic_safari)
        binding.tvPreview3.text = "Safari"
        binding.ivPreview4.setImageResource(R.drawable.ic_preview_music)
        binding.tvPreview4.text = "Music"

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
        val keys = arrayOf("ON", "OFF", "REVERSE")
        val options = arrayOf(
            getString(R.string.on),
            getString(R.string.off),
            getString(R.string.reverse)
        )
        SetupDropdownPopup.show(this, binding.tvWallpaperScrollingValue, options) { selected ->
            val idx = options.indexOf(selected).coerceAtLeast(0)
            wallpaperScroll = keys[idx]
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
        val dialogView = layoutInflater.inflate(R.layout.dialog_transition_effect, null)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density

        val card = dialogView.findViewById<LinearLayout>(R.id.cardTransitionDialog)
        val title = dialogView.findViewById<TextView>(R.id.tvTransitionDialogTitle)
        val previewFrame = dialogView.findViewById<android.widget.FrameLayout>(R.id.frameTransitionPreview)
        val pagesContainer = dialogView.findViewById<android.widget.FrameLayout>(R.id.containerTransitionPages)
        val optionsContainer = dialogView.findViewById<LinearLayout>(R.id.containerTransitionOptions)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnTransitionCancel)
        val btnOk = dialogView.findViewById<TextView>(R.id.btnTransitionOk)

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

        val cancelFill = if (resolved.isDefaultDark) {
            Color.parseColor("#173C49")
        } else {
            androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, 36)
        }
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(cancelFill)
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
        }
        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }

        title.setTextColor(resolved.textPrimary)
        btnCancel.setTextColor(resolved.textPrimary)
        btnOk.setTextColor(
            if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.5) Color.BLACK else Color.WHITE
        )

        val dialogEffects = listOf(
            WorkspacePageTransformer.Effect.NONE,
            WorkspacePageTransformer.Effect.SIMPLE,
            WorkspacePageTransformer.Effect.CUBE,
            WorkspacePageTransformer.Effect.CARD_STACK,
            WorkspacePageTransformer.Effect.TABLET,
            WorkspacePageTransformer.Effect.REVOLVING_DOOR,
            WorkspacePageTransformer.Effect.FLIP
        )
        var pendingEffect = WorkspacePageTransformer.Effect.fromString(transitionEffect)
        if (pendingEffect !in dialogEffects) {
            pendingEffect = WorkspacePageTransformer.Effect.SIMPLE
        }

        fun buildPreviewPage(isNoneLayout: Boolean): LinearLayout {
            val padH = (10f * density).toInt()
            val padV = (10f * density).toInt()
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
                setPadding(padH, padV, padH, padV)

                val sqColor = Color.parseColor("#D9D9D9")
                val sqRadius = 3f * density
                val sqSize = (22f * density).toInt()
                val sqGap = (6f * density).toInt()

                if (!isNoneLayout) {
                    val widgetBar = View(this@HomeScreenSettingsActivity).apply {
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            (22f * density).toInt()
                        )
                        background = GradientDrawable().apply {
                            cornerRadius = sqRadius
                            setColor(sqColor)
                        }
                    }
                    addView(widgetBar)
                }

                addView(View(this@HomeScreenSettingsActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 0, 1f)
                })

                val rowCount = if (isNoneLayout) 1 else 2
                for (r in 0 until rowCount) {
                    val row = LinearLayout(this@HomeScreenSettingsActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                        ).apply {
                            if (r > 0) topMargin = (6f * density).toInt()
                        }
                    }
                    for (c in 0 until 4) {
                        val sq = View(this@HomeScreenSettingsActivity).apply {
                            layoutParams = LinearLayout.LayoutParams(sqSize, sqSize).apply {
                                if (c > 0) marginStart = sqGap
                            }
                            background = GradientDrawable().apply {
                                cornerRadius = sqRadius
                                setColor(sqColor)
                            }
                        }
                        row.addView(sq)
                    }
                    addView(row)
                }
            }
        }

        var pageA = buildPreviewPage(pendingEffect == WorkspacePageTransformer.Effect.NONE)
        var pageB = buildPreviewPage(pendingEffect == WorkspacePageTransformer.Effect.NONE)
        pagesContainer.addView(pageA)
        pagesContainer.addView(pageB)

        val transformer = WorkspacePageTransformer(pendingEffect)
        val previewAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1400L
            repeatCount = android.animation.ValueAnimator.INFINITE
            repeatMode = android.animation.ValueAnimator.REVERSE
            interpolator = android.view.animation.AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                val p = anim.animatedValue as Float
                val w = pagesContainer.width.toFloat()
                if (w <= 0f) return@addUpdateListener

                if (pendingEffect == WorkspacePageTransformer.Effect.NONE) {
                    pageA.alpha = if (p < 0.5f) 1f else 0f
                    pageB.alpha = if (p >= 0.5f) 1f else 0f
                    pageA.translationX = 0f
                    pageB.translationX = 0f
                    pageA.rotationY = 0f
                    pageB.rotationY = 0f
                    pageA.scaleX = 1f
                    pageA.scaleY = 1f
                    pageB.scaleX = 1f
                    pageB.scaleY = 1f
                } else {
                    transformer.effect = pendingEffect
                    pageA.translationX = 0f
                    pageB.translationX = 0f
                    transformer.transformPage(pageA, -p)
                    transformer.transformPage(pageB, 1f - p)
                    pageA.translationX += (-p) * w
                    pageB.translationX += (1f - p) * w
                }
            }
        }

        val radioIndicators = mutableListOf<View>()
        val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.poppins_medium)
        val radioSize = (20f * density).toInt()
        val rowPadV = (7f * density).toInt()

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
            dialogEffects.forEachIndexed { idx, effect ->
                radioIndicators[idx].background = makeRadioDrawable(effect == pendingEffect)
            }
        }

        dialogEffects.forEach { effect ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, rowPadV, 0, rowPadV)
                setOnClickListener {
                    val wasNone = pendingEffect == WorkspacePageTransformer.Effect.NONE
                    val isNowNone = effect == WorkspacePageTransformer.Effect.NONE
                    pendingEffect = effect
                    if (wasNone != isNowNone) {
                        pagesContainer.removeAllViews()
                        pageA = buildPreviewPage(isNowNone)
                        pageB = buildPreviewPage(isNowNone)
                        pagesContainer.addView(pageA)
                        pagesContainer.addView(pageB)
                    }
                    refreshRadioSelection()
                }
            }

            val radio = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(radioSize, radioSize).apply {
                    marginEnd = (10f * density).toInt()
                }
            }

            val label = TextView(this).apply {
                text = effect.getDisplayName(this@HomeScreenSettingsActivity)
                textSize = 15f
                typeface = poppinsMedium
                gravity = android.view.Gravity.LEFT or android.view.Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                textDirection = View.TEXT_DIRECTION_LTR
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            radioIndicators.add(radio)
            row.addView(radio)
            row.addView(label)
            optionsContainer.addView(row)
        }
        refreshRadioSelection()

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        forceLtrViewHierarchy(dialogView)

        dialog.setOnDismissListener { previewAnimator.cancel() }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnOk.setOnClickListener {
            transitionEffect = pendingEffect.name
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("key_page_transition_effect", transitionEffect).apply()
            updateScrollSectionUI()
            dialog.dismiss()
        }

        dialog.show()
        dialog.window?.let { w ->
            w.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
            w.decorView.textDirection = View.TEXT_DIRECTION_LTR
            forceLtrViewHierarchy(w.decorView)
            w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.5f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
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

    private fun showPageIndicatorDialog() {
        val values = arrayOf("NONE", "DOTS", "SCALE_DOTS", "LINE")
        val density = resources.displayMetrics.density
        val padV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp)
        val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.poppins_medium)

        fun makeDot(sizeDp: Float, color: Int): View = View(this).apply {
            val px = (sizeDp * density).toInt()
            layoutParams = LinearLayout.LayoutParams(px, px)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
        }

        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.showViews(
            activity = this,
            anchor = binding.pillPageIndicator,
            itemCount = values.size,
            createView = { index, textColor ->
                when (index) {
                    0 -> TextView(this).apply {
                        text = getString(R.string.off)
                        setTextColor(textColor)
                        textSize = 15f
                        typeface = poppinsMedium
                        includeFontPadding = false
                        setPadding(0, padV, 0, padV)
                    }
                    1 -> LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setPadding(0, padV, 0, padV)
                        val gap = (6f * density).toInt()
                        addView(makeDot(8f, textColor))
                        addView(makeDot(8f, textColor).apply {
                            (layoutParams as LinearLayout.LayoutParams).marginStart = gap
                        })
                        addView(makeDot(8f, textColor).apply {
                            (layoutParams as LinearLayout.LayoutParams).marginStart = gap
                        })
                    }
                    2 -> LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setPadding(0, padV, 0, padV)
                        val gap = (6f * density).toInt()
                        addView(makeDot(8f, textColor))
                        addView(makeDot(10f, textColor).apply {
                            (layoutParams as LinearLayout.LayoutParams).marginStart = gap
                        })
                        addView(makeDot(8f, textColor).apply {
                            (layoutParams as LinearLayout.LayoutParams).marginStart = gap
                        })
                    }
                    else -> LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = android.view.Gravity.CENTER_VERTICAL
                        setPadding(0, padV + (4f * density).toInt(), 0, padV + (4f * density).toInt())
                        addView(View(this@HomeScreenSettingsActivity).apply {
                            layoutParams = LinearLayout.LayoutParams(
                                (43f * density).toInt(),
                                (2f * density).toInt().coerceAtLeast(2)
                            )
                            setBackgroundColor(textColor)
                        })
                    }
                }
            }
        ) { index ->
            pageIndicatorStyle = values[index]
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            prefs.edit().putString("key_page_indicator_style", pageIndicatorStyle).apply()
            updateScrollSectionUI()
        }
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
    private fun openActivityWithInter(intent: android.content.Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    private fun loadBanner() {
        AdPresenter.loadBannerAll(this, binding.banner)
    }

    override fun onBackPressed() {
        super.onBackPressed()
        InterManager.updateCount()
        finish()
    }
}
