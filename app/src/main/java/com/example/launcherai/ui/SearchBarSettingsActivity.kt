package com.example.launcherai.ui

import android.app.Dialog
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import com.example.launcherai.data.appdata.ResolvedStyle
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.Quad
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.databinding.ActivitySearchBarSettingsBinding
import java.util.Collections

class SearchBarSettingsActivity : BaseActivity<ActivitySearchBarSettingsBinding>() {

    override fun inflateBinding(inflater: LayoutInflater): ActivitySearchBarSettingsBinding {
        return ActivitySearchBarSettingsBinding.inflate(inflater)
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var config: SearchBarConfig
    private var mode: String = SearchBarConfig.MODE_DESKTOP

    private var activeColorTab = TAB_SURFACE
    private var isColorsExpanded = false
    private lateinit var actionAdapter: AdditionalActionsAdapter
    private lateinit var itemTouchHelper: ItemTouchHelper
    private var activeGearDialog: Dialog? = null

    companion object {
        const val EXTRA_MODE = "extra_bar_mode"
        private const val TAB_SURFACE = 0
        private const val TAB_TEXT = 1
        private const val TAB_ACCENT = 2
    }

    override fun initView(savedInstanceState: Bundle?) {
        val resolved = SettingsCardStyleHelper.resolve(this)
        SystemBarHelper.applyStatusBarInsets(binding.root)
        prefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        mode = intent.getStringExtra(EXTRA_MODE) ?: SearchBarConfig.MODE_DESKTOP
        config = SearchBarConfig.load(prefs, mode)

        binding.btnBack.setOnClickListener {
            InterManager.updateCount()
            finish() }

        binding.tvBarTitle.text = when (mode) {
            SearchBarConfig.MODE_DRAWER -> getString(R.string.search_drawer_bar_title)
            SearchBarConfig.MODE_NOVA_NOW -> getString(R.string.search_nova_bar_screen_title)
            else -> getString(R.string.desktop_search_bar)
        }

        loadBanner()
        setupWallpaperBackdrop()
        setupPlacementAndModeVisibility()
        setupColorsAccordion()
        setupSlidersAndCheckboxes()
        setupLogoSelector()
        setupAdditionalActions()
        setupSearchInterface()
        refreshAllUi()
        applySearchBarSettingsStyle(resolved)
    }

    override fun onDestroy() {
        activeGearDialog?.dismiss()
        activeGearDialog = null
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized) {
            config = SearchBarConfig.load(prefs, mode)
            refreshAllUi()
        }
    }

    private fun applySearchBarSettingsStyle(resolved: ResolvedStyle) {
        binding.root.setBackgroundColor(resolved.surface)
        binding.layoutHeader.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.accent)
        binding.tvBarTitle.setTextColor(resolved.textPrimary)

        listOf(
            binding.rowPlacement,
            binding.rowNovaNowEnable,
            binding.rowNovaNowShadowEnable,
            binding.rowNovaNowCornerRadius,
            binding.rowNovaNowColor,
            binding.cardColorsAccordion,
            binding.cardTransparencyAndChecks,
            binding.rowCornerRadius,
            binding.cardLogoSelector,
            binding.rowNovaSearchInterface,
            binding.rowDirectlyUseGoogleApp
        ).forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
            fun applyTextColors(v: android.view.View) {
                when (v) {
                    is android.widget.TextView -> {
                        v.setTextColor(resolved.textPrimary)
                        androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(
                            v,
                            android.content.res.ColorStateList.valueOf(resolved.accent)
                        )
                    }

                    is android.widget.SeekBar -> {
                        val accentList = android.content.res.ColorStateList.valueOf(resolved.accent)
                        v.progressTintList = accentList
                        v.thumbTintList = accentList
                    }

                    is android.widget.ImageView -> {
                        if (card != binding.cardLogoSelector) {
                            v.setColorFilter(resolved.accent)
                        } else if (v == binding.btnLogo0 || v == binding.btnLogo2) {
                            v.setColorFilter(resolved.textPrimary)
                        }
                    }
                }
                if (v is android.view.ViewGroup) {
                    for (i in 0 until v.childCount) applyTextColors(v.getChildAt(i))
                }
            }
            applyTextColors(card)
        }

        val trackEnable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        val trackShadow = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        binding.swNovaNowEnable.trackDrawable = trackEnable
        binding.swNovaNowShadowEnable.trackDrawable = trackShadow

        binding.tvNovaNowEnableLabel.setTextColor(resolved.textPrimary)
        binding.tvNovaNowAppearanceTitle.setTextColor(resolved.textPrimary)
        binding.tvNovaNowShadowEnableLabel.setTextColor(resolved.textPrimary)
        binding.tvNovaNowCornerRadiusLabel.setTextColor(resolved.textPrimary)
        binding.tvNovaNowCornerRadiusValue.setTextColor(resolved.textSecondary)
        binding.btnNovaNowCornerRadiusMinus.setColorFilter(resolved.accent)
        binding.btnNovaNowCornerRadiusPlus.setColorFilter(resolved.accent)
        binding.tvNovaNowColorLabel.setTextColor(resolved.textPrimary)
        binding.ivNovaNowColorChevron.setColorFilter(resolved.accent)

        binding.btnPlacementDropdown.background =
            SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.btnPlacementDropdown.setTextColor(resolved.textPrimary)
        binding.ivColorRowIcon.setColorFilter(resolved.accent)
        binding.ivColorsChevron.setColorFilter(resolved.accent)

        val accentTint = android.content.res.ColorStateList.valueOf(resolved.accent)
        binding.sbCornerRadius.progressTintList = accentTint
        binding.sbNovaNowCornerRadius.progressTintList = accentTint

        listOf(
            binding.cbWireframe,
            binding.cbShadow,
            binding.cbMonochrome,
            binding.cbDirectlyUseGoogle
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        listOf(
            binding.indLogo0,
            binding.indLogo1,
            binding.indLogo2,
            binding.indLogo3
        ).forEach { it.setBackgroundColor(resolved.accent) }

        listOf(
            binding.tvSectionLogo,
            binding.tvSectionAdditionalActions,
            binding.tvSectionSearchInterface
        ).forEach { it.setTextColor(resolved.textPrimary) }
    }

    private fun saveConfig() {
        SearchBarConfig.save(prefs, config)
        refreshLivePreview()
    }

    private fun setupWallpaperBackdrop() {
        try {
            val wm = WallpaperManager.getInstance(this)
            val wp = wm.drawable
            if (wp != null) {
                binding.previewBackdrop.background = wp
            }
        } catch (_: Exception) {
            // Keep dark fallback background
        }
    }

    private fun setupPlacementAndModeVisibility() {
        if (mode == SearchBarConfig.MODE_NOVA_NOW) {
            binding.rowPlacement.visibility = View.GONE
            binding.rowNovaNowEnable.visibility = View.VISIBLE
            binding.containerNovaNowAppearance.visibility = View.VISIBLE
            binding.cardColorsAccordion.visibility = View.GONE
            binding.cardTransparencyAndChecks.visibility = View.GONE
            binding.rowCornerRadius.visibility = View.GONE
            binding.sectionLogo.visibility = View.GONE
            binding.sectionAdditionalActions.visibility = View.GONE
            binding.sectionSearchInterface.visibility = View.GONE

            binding.swNovaNowEnable.isChecked = config.enabled
            binding.swNovaNowEnable.setOnCheckedChangeListener { _, isChecked ->
                config = config.copy(enabled = isChecked)
                saveConfig()
            }
            binding.rowNovaNowEnable.setOnClickListener { binding.swNovaNowEnable.toggle() }

            binding.swNovaNowShadowEnable.isChecked = config.hasShadow
            binding.swNovaNowShadowEnable.setOnCheckedChangeListener { _, isChecked ->
                config = config.copy(hasShadow = isChecked)
                saveConfig()
            }
            binding.rowNovaNowShadowEnable.setOnClickListener { binding.swNovaNowShadowEnable.toggle() }

            val rad = config.cornerRadius.coerceIn(0, 100)
            binding.sbNovaNowCornerRadius.max = 100
            binding.sbNovaNowCornerRadius.progress = rad
            binding.tvNovaNowCornerRadiusValue.text = "${rad}%"
            binding.sbNovaNowCornerRadius.setOnSeekBarChangeListener(object :
                SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    binding.tvNovaNowCornerRadiusValue.text = "${progress}%"
                    if (fromUser) {
                        config = config.copy(cornerRadius = progress)
                        saveConfig()
                    }
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
            binding.btnNovaNowCornerRadiusMinus.setOnClickListener {
                val next = (config.cornerRadius - 5).coerceIn(0, 100)
                binding.sbNovaNowCornerRadius.progress = next
                config = config.copy(cornerRadius = next)
                saveConfig()
            }
            binding.btnNovaNowCornerRadiusPlus.setOnClickListener {
                val next = (config.cornerRadius + 5).coerceIn(0, 100)
                binding.sbNovaNowCornerRadius.progress = next
                config = config.copy(cornerRadius = next)
                saveConfig()
            }

            binding.rowNovaNowColor.setOnClickListener {
                openActivityWithInter(DockColorActivity.createSearchBarIntent(this, mode))
            }
        } else {
            binding.rowPlacement.visibility = View.VISIBLE
            binding.rowNovaNowEnable.visibility = View.GONE
            binding.containerNovaNowAppearance.visibility = View.GONE
            binding.sbCornerRadius.max = 28
            if (mode == SearchBarConfig.MODE_DRAWER) {
                binding.rowDirectlyUseGoogleApp.visibility = View.GONE
            }

            binding.btnPlacementDropdown.setOnClickListener {
                if (mode == SearchBarConfig.MODE_DESKTOP) {
                    val labels = arrayOf(
                        getString(R.string.hs_placement_none),
                        getString(R.string.hs_placement_widget),
                        getString(R.string.setup_placement_dock_above),
                        getString(R.string.setup_placement_dock_below),
                        getString(R.string.hs_placement_persistent)
                    )
                    val values = arrayOf("NONE", "WIDGET", "DOCK_ABOVE", "DOCK_BELOW", "PERSISTENT")
                    SetupDropdownPopup.show(this, binding.btnPlacementDropdown, labels) { chosen ->
                        val idx = labels.indexOf(chosen).coerceAtLeast(0)
                        config = config.copy(placement = values[idx])
                        saveConfig()
                        refreshPlacementLabel()
                    }
                } else {
                    val labels = arrayOf(
                        getString(R.string.hs_placement_none),
                        getString(R.string.setup_placement_top),
                        getString(R.string.setup_placement_bottom)
                    )
                    val values = arrayOf("None", "Top", "Bottom")
                    SetupDropdownPopup.show(this, binding.btnPlacementDropdown, labels) { chosen ->
                        val idx = labels.indexOf(chosen).coerceAtLeast(0)
                        config = config.copy(placement = values[idx])
                        saveConfig()
                        refreshPlacementLabel()
                    }
                }
            }
        }
    }

    // =========================================================================
    // COLORS ACCORDION (SYSTEM PALETTE + FIXED COLORS + CUSTOM COLOR + 3 TABS)
    // =========================================================================
    private fun setupColorsAccordion() {
        binding.rowColorsHeader.setOnClickListener {
            openActivityWithInter(DockColorActivity.createSearchBarIntent(this, mode))
        }

        binding.tabColorSurface.setOnClickListener { switchColorTab(TAB_SURFACE) }
        binding.tabColorText.setOnClickListener { switchColorTab(TAB_TEXT) }
        binding.tabColorAccent.setOnClickListener { switchColorTab(TAB_ACCENT) }

        binding.sbMinimumContrast.setOnSeekBarChangeListener(object :
            SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val delta = (20 + progress).coerceIn(20, 50)
                binding.tvMinimumContrastValue.text = "${delta}Δ"
                if (fromUser) {
                    config = when (activeColorTab) {
                        TAB_TEXT -> config.copy(textMinContrast = delta)
                        TAB_ACCENT -> config.copy(accentMinContrast = delta)
                        else -> config
                    }
                    saveConfig()
                    refreshColorBadges()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.rowCustomColor.setOnClickListener {
            showCustomColorDialog()
        }
    }

    private fun switchColorTab(tab: Int) {
        activeColorTab = tab
        val resolved = SettingsCardStyleHelper.resolve(this)
        val activeColor = resolved.accent
        val inactiveColor = resolved.textSecondary

        val tabs = arrayOf(binding.tabColorSurface, binding.tabColorText, binding.tabColorAccent)
        tabs.forEachIndexed { idx, tv ->
            val selected = idx == tab
            tv.setTextColor(if (selected) activeColor else inactiveColor)
            tv.setBackgroundColor(
                if (selected) androidx.core.graphics.ColorUtils.setAlphaComponent(
                    resolved.accent,
                    32
                )
                else Color.TRANSPARENT
            )
        }
        val showContrast = (tab == TAB_TEXT || tab == TAB_ACCENT)
        binding.rowMinimumContrast.visibility = if (showContrast) View.VISIBLE else View.GONE
        if (showContrast) {
            refreshMinimumContrastSlider()
        }
        rebuildPaletteGrids()
    }

    private fun refreshMinimumContrastSlider() {
        val delta =
            if (activeColorTab == TAB_TEXT) config.textMinContrast else config.accentMinContrast
        binding.sbMinimumContrast.progress = (delta - 20).coerceIn(0, 30)
        binding.tvMinimumContrastValue.text = "${delta}Δ"

        val bgHsl = FloatArray(3)
        androidx.core.graphics.ColorUtils.colorToHSL(
            config.surfaceColor or 0xFF000000.toInt(),
            bgHsl
        )
        val l = bgHsl[2]
        val startL = (if (l <= 0.5f) l + 0.20f else l - 0.20f).coerceIn(0f, 1f)
        val endL = (if (l <= 0.5f) l + 0.50f else l - 0.50f).coerceIn(0f, 1f)
        val startColor = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(0f, 0f, startL))
        val endColor = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(0f, 0f, endL))
        val density = resources.displayMetrics.density
        binding.trackMinimumContrast.background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(startColor, endColor)
        ).apply {
            cornerRadius = 6f * density
        }
    }

    private fun currentTabColor(): Int = when (activeColorTab) {
        TAB_TEXT -> config.textColor
        TAB_ACCENT -> config.accentColor
        else -> config.surfaceColor
    }

    private fun applyColorForActiveTab(color: Int) {
        config = when (activeColorTab) {
            TAB_TEXT -> config.copy(textColor = color)
            TAB_ACCENT -> config.copy(accentColor = color)
            else -> config.copy(surfaceColor = color)
        }
        saveConfig()
        rebuildPaletteGrids()
        refreshColorBadges()
    }

    private fun rebuildPaletteGrids() {
        populateSwatchGrid(binding.gridSystemPalette, SearchBarConfig.SYSTEM_PALETTE_COLORS)
        populateSwatchGrid(binding.gridFixedPalette, SearchBarConfig.FIXED_PALETTE_COLORS)
        binding.tvCustomColorHex.text = String.format("#%06X", 0xFFFFFF and currentTabColor())
    }

    private fun populateSwatchGrid(grid: android.widget.GridLayout, colors: IntArray) {
        grid.removeAllViews()
        val selected = currentTabColor()
        val density = resources.displayMetrics.density
        val sizePx = (40 * density).toInt()
        val marginPx = (5 * density).toInt()

        for (color in colors) {
            val circle = View(this).apply {
                layoutParams = android.widget.GridLayout.LayoutParams().apply {
                    width = sizePx
                    height = sizePx
                    setMargins(marginPx, marginPx, marginPx, marginPx)
                }
                val isSelected = (color and 0xFFFFFF) == (selected and 0xFFFFFF)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (isSelected) {
                        setStroke(
                            (3 * density).toInt(),
                            SettingsCardStyleHelper.resolve(this@SearchBarSettingsActivity).accent
                        )
                    } else {
                        setStroke((1 * density).toInt(), Color.parseColor("#33FFFFFF"))
                    }
                }
                setOnClickListener { applyColorForActiveTab(color) }
            }
            grid.addView(circle)
        }
    }

    private fun showCustomColorDialog() {
        val tabTitle = when (activeColorTab) {
            TAB_TEXT -> "Text color"
            TAB_ACCENT -> "Accent color"
            else -> "Surface color"
        }
        NovaColorPickerBottomSheet.newInstance(
            title = tabTitle,
            initialColor = currentTabColor()
        ) { chosen ->
            applyColorForActiveTab(chosen)
        }.show(supportFragmentManager, NovaColorPickerBottomSheet.TAG)
    }

    // =========================================================================
    // TRANSPARENCY, WIREFRAME, SHADOW, CORNER RADIUS
    // =========================================================================
    private fun setupSlidersAndCheckboxes() {
        // Transparency (Figma: white-gradient track with white thumb)
        val density = resources.displayMetrics.density
        val trackHeight = (5f * density).toInt().coerceAtLeast(2)
        val transparencyTrack = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor("#33FFFFFF"), Color.WHITE)
        ).apply {
            cornerRadius = trackHeight / 2f
            setSize(-1, trackHeight)
        }
        binding.sbTransparency.progressDrawable = android.graphics.drawable.LayerDrawable(
            arrayOf(transparencyTrack)
        ).apply {
            setLayerHeight(0, trackHeight)
            setLayerGravity(0, android.view.Gravity.CENTER_VERTICAL)
        }
        binding.sbTransparency.thumbTintList =
            android.content.res.ColorStateList.valueOf(Color.WHITE)

        binding.sbTransparency.progress = config.transparencyPercent
        binding.tvTransparencyValue.text = "${config.transparencyPercent}%"
        binding.sbTransparency.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    config = config.copy(transparencyPercent = progress)
                    binding.tvTransparencyValue.text = "$progress%"
                    saveConfig()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        binding.btnTransparencyDec.setOnClickListener {
            val next = (config.transparencyPercent - 5).coerceAtLeast(0)
            config = config.copy(transparencyPercent = next)
            binding.sbTransparency.progress = next
            binding.tvTransparencyValue.text = "$next%"
            saveConfig()
        }
        binding.btnTransparencyInc.setOnClickListener {
            val next = (config.transparencyPercent + 5).coerceAtMost(100)
            config = config.copy(transparencyPercent = next)
            binding.sbTransparency.progress = next
            binding.tvTransparencyValue.text = "$next%"
            saveConfig()
        }
        binding.tvTransparencyValue.setOnClickListener {
            showPrecisionNumberDialog("Transparency", config.transparencyPercent, 0, 100) { v ->
                config = config.copy(transparencyPercent = v)
                binding.sbTransparency.progress = v
                binding.tvTransparencyValue.text = "$v%"
                saveConfig()
            }
        }

        // Wireframe & Shadow
        binding.cbWireframe.isChecked = config.isWireframe
        binding.cbWireframe.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(isWireframe = isChecked)
            saveConfig()
        }
        binding.cbShadow.isChecked = config.hasShadow
        binding.cbShadow.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(hasShadow = isChecked)
            saveConfig()
        }

        // Corner Radius
        val maxRad = if (mode == SearchBarConfig.MODE_NOVA_NOW) 100 else 28
        val suffix = if (mode == SearchBarConfig.MODE_NOVA_NOW) "%" else "dp"
        binding.sbCornerRadius.max = maxRad
        binding.sbCornerRadius.progress = config.cornerRadius.coerceIn(0, maxRad)
        binding.tvCornerRadiusValue.text = "${config.cornerRadius}$suffix"
        binding.sbCornerRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    config = config.copy(cornerRadius = progress)
                    binding.tvCornerRadiusValue.text = "$progress$suffix"
                    saveConfig()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        binding.btnRadiusDec.setOnClickListener {
            val step = if (mode == SearchBarConfig.MODE_NOVA_NOW) 5 else 1
            val next = (config.cornerRadius - step).coerceAtLeast(0)
            config = config.copy(cornerRadius = next)
            binding.sbCornerRadius.progress = next
            binding.tvCornerRadiusValue.text = "$next$suffix"
            saveConfig()
        }
        binding.btnRadiusInc.setOnClickListener {
            val step = if (mode == SearchBarConfig.MODE_NOVA_NOW) 5 else 1
            val next = (config.cornerRadius + step).coerceAtMost(maxRad)
            config = config.copy(cornerRadius = next)
            binding.sbCornerRadius.progress = next
            binding.tvCornerRadiusValue.text = "$next$suffix"
            saveConfig()
        }
        binding.tvCornerRadiusValue.setOnClickListener {
            showPrecisionNumberDialog("Widget corner radius", config.cornerRadius, 0, maxRad) { v ->
                config = config.copy(cornerRadius = v)
                binding.sbCornerRadius.progress = v
                binding.tvCornerRadiusValue.text = "$v$suffix"
                saveConfig()
            }
        }
    }

    private fun showPrecisionNumberDialog(
        title: String,
        current: Int,
        min: Int,
        max: Int,
        onApply: (Int) -> Unit
    ) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val v = input.text.toString().toIntOrNull()?.coerceIn(min, max) ?: current
                onApply(v)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // =========================================================================
    // LOGO SELECTOR + MONOCHROME
    // =========================================================================
    private fun setupLogoSelector() {
        val buttons =
            arrayOf(binding.btnLogo0, binding.btnLogo1, binding.btnLogo2, binding.btnLogo3)
        buttons.forEachIndexed { idx, view ->
            view.setOnClickListener {
                config = config.copy(logoStyle = idx)
                saveConfig()
                refreshLogoSelection()
            }
        }

        binding.tvNovaSearchInterfaceTitle.text = "${getString(R.string.app_name)} Search"
        binding.cbMonochrome.isChecked = config.isMonochrome
        binding.cbMonochrome.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(isMonochrome = isChecked)
            saveConfig()
        }
    }

    // =========================================================================
    // ADDITIONAL ACTIONS (REORDER + CHECKBOX + GEAR DIALOGS)
    // =========================================================================
    private fun setupAdditionalActions() {
        val items = config.orderedActions.toMutableList()
        actionAdapter = AdditionalActionsAdapter(items)
        binding.rvAdditionalActions.setHasFixedSize(false)
        binding.rvAdditionalActions.layoutManager = LinearLayoutManager(this)
        binding.rvAdditionalActions.adapter = actionAdapter

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.adapterPosition
                val to = target.adapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
                Collections.swap(actionAdapter.items, from, to)
                actionAdapter.notifyItemMoved(from, to)
                config = config.copy(orderedActions = actionAdapter.items.toList())
                saveConfig()
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
        }
        itemTouchHelper = ItemTouchHelper(callback)
        itemTouchHelper.attachToRecyclerView(binding.rvAdditionalActions)
    }

    // =========================================================================
    // SEARCH INTERFACE (NOVA SEARCH + DIRECTLY USE GOOGLE APP SWAP)
    // =========================================================================
    private fun setupSearchInterface() {
        binding.rowNovaSearchInterface.setOnClickListener {
            finish()
        }

        binding.cbDirectlyUseGoogle.isChecked = config.useGoogleAppDirectly
        binding.cbDirectlyUseGoogle.setOnCheckedChangeListener { _, isChecked ->
            // Smart Nova swap: replace Google App row with Nova Search (and vice-versa)
            val newOrder = config.orderedActions.map { action ->
                when {
                    isChecked && action == SearchBarConfig.ACTION_GOOGLE_APP -> SearchBarConfig.ACTION_NOVA_SEARCH
                    !isChecked && action == SearchBarConfig.ACTION_NOVA_SEARCH -> SearchBarConfig.ACTION_GOOGLE_APP
                    else -> action
                }
            }
            val newEnabled = config.enabledActions.map { action ->
                when {
                    isChecked && action == SearchBarConfig.ACTION_GOOGLE_APP -> SearchBarConfig.ACTION_NOVA_SEARCH
                    !isChecked && action == SearchBarConfig.ACTION_NOVA_SEARCH -> SearchBarConfig.ACTION_GOOGLE_APP
                    else -> action
                }
            }.toSet()
            val newLogo =
                if (isChecked) SearchBarConfig.LOGO_GOOGLE_G else SearchBarConfig.LOGO_NOVA_DOTS
            config = config.copy(
                useGoogleAppDirectly = isChecked,
                orderedActions = newOrder,
                enabledActions = newEnabled,
                logoStyle = newLogo
            )
            saveConfig()
            actionAdapter.replaceAll(newOrder)
            refreshLogoSelection()
        }
    }

    // =========================================================================
    // SUB-DIALOGS FOR GEAR ICONS (WEATHER, ASSISTANT, DATE)
    // =========================================================================
    private fun showWeatherGearDialog() {
        if (activeGearDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp)
        val rowPadH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp)
        val rowPadV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._10sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._10sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        val tvTitle = TextView(this).apply {
            text = getString(R.string.weather_dialog_title)
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            setPadding(0, 0, 0, gap)
        }
        container.addView(tvTitle)

        // Units row
        val rowUnits = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
            background = SettingsCardStyleHelper.createCardBackground(
                this@SearchBarSettingsActivity,
                resolved
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        }
        val tvUnitsLabel = TextView(this).apply {
            text = getString(R.string.weather_units_title)
            textSize = 14f
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        fun formatUnits(units: String): String =
            if (units == "Fahrenheit") getString(R.string.weather_unit_fahrenheit) else getString(R.string.weather_unit_celsius)

        val tvUnitsValue = TextView(this).apply {
            text = formatUnits(config.weatherUnits)
            textSize = 13f
            setTextColor(resolved.textPrimary)
            background = SettingsCardStyleHelper.createDropdownPillBackground(
                this@SearchBarSettingsActivity,
                resolved
            )
            setPadding(
                (12 * density).toInt(),
                (6 * density).toInt(),
                (12 * density).toInt(),
                (6 * density).toInt()
            )
        }
        rowUnits.addView(tvUnitsLabel)
        rowUnits.addView(tvUnitsValue)
        rowUnits.setOnClickListener {
            val next = if (config.weatherUnits == "Fahrenheit") "Celsius" else "Fahrenheit"
            config = config.copy(weatherUnits = next)
            tvUnitsValue.text = formatUnits(next)
            saveConfig()
        }
        container.addView(rowUnits)

        // Open in Custom Tab row
        val rowCustomTab = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
            background = SettingsCardStyleHelper.createCardBackground(
                this@SearchBarSettingsActivity,
                resolved
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        }
        val tvCustomTabLabel = TextView(this).apply {
            text = getString(R.string.weather_open_custom_tab)
            textSize = 14f
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val swCustomTab = Switch(this).apply {
            isChecked = config.weatherCustomTab
            trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(
                this@SearchBarSettingsActivity,
                resolved.accent
            )
            thumbDrawable = ContextCompat.getDrawable(
                this@SearchBarSettingsActivity,
                R.drawable.bg_switch_thumb_cyan
            )
            setOnCheckedChangeListener { _, isChecked ->
                config = config.copy(weatherCustomTab = isChecked)
                saveConfig()
            }
        }
        rowCustomTab.addView(tvCustomTabLabel)
        rowCustomTab.addView(swCustomTab)
        rowCustomTab.setOnClickListener { swCustomTab.toggle() }
        container.addView(rowCustomTab)

        // Location row
        val rowLocation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
            background = SettingsCardStyleHelper.createCardBackground(
                this@SearchBarSettingsActivity,
                resolved
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        }
        val tvLocationLabel = TextView(this).apply {
            text = getString(R.string.weather_location_title)
            textSize = 14f
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        fun formatLocation(loc: String): String =
            if (loc == "Auto") getString(R.string.weather_location_auto) else getString(R.string.weather_location_manual)

        val tvLocationValue = TextView(this).apply {
            text = formatLocation(config.weatherLocation)
            textSize = 13f
            setTextColor(resolved.textPrimary)
            background = SettingsCardStyleHelper.createDropdownPillBackground(
                this@SearchBarSettingsActivity,
                resolved
            )
            setPadding(
                (12 * density).toInt(),
                (6 * density).toInt(),
                (12 * density).toInt(),
                (6 * density).toInt()
            )
        }
        rowLocation.addView(tvLocationLabel)
        rowLocation.addView(tvLocationValue)
        rowLocation.setOnClickListener {
            val next = if (config.weatherLocation == "Auto") "Manual" else "Auto"
            config = config.copy(weatherLocation = next)
            tvLocationValue.text = formatLocation(next)
            saveConfig()
        }
        container.addView(rowLocation)

        val tvNotice = TextView(this).apply {
            text = getString(R.string.weather_accuweather_notice)
            textSize = 12f
            setTextColor(resolved.textSecondary)
            setPadding(0, (4 * density).toInt(), 0, (14 * density).toInt())
        }
        container.addView(tvNotice)

        val btnOk = TextView(this).apply {
            text = getString(R.string.hs_ok)
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
                setColor(resolved.accent)
            }
            layoutParams = LinearLayout.LayoutParams(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._100sdp),
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._36sdp)
            ).apply { gravity = Gravity.END }
        }
        container.addView(btnOk)

        val dialog = buildThemedDialog(container)
        btnOk.setOnClickListener { dialog.dismiss() }
        activeGearDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showAssistantGearDialog() {
        val options = arrayOf("Assistant", "Gemini")
        showSingleChoiceGearDialog(
            title = getString(R.string.assistant_icon_title),
            options = options,
            current = config.assistantIcon
        ) { chosen ->
            config = config.copy(assistantIcon = chosen)
            saveConfig()
        }
    }

    private fun showDateGearDialog() {
        val optionKeys = arrayOf("January 31", "Jan 31", "1/31")
        val options = arrayOf(
            getString(R.string.date_format_long),
            getString(R.string.date_format_medium),
            getString(R.string.date_format_short)
        )
        val currentLabel = when (config.dateFormat) {
            "Jan 31" -> getString(R.string.date_format_medium)
            "1/31" -> getString(R.string.date_format_short)
            else -> getString(R.string.date_format_long)
        }
        showSingleChoiceGearDialog(
            title = getString(R.string.date_format_title),
            options = options,
            current = currentLabel
        ) { chosen ->
            val idx = options.indexOf(chosen).coerceAtLeast(0)
            config = config.copy(dateFormat = optionKeys[idx])
            saveConfig()
        }
    }

    private fun showSingleChoiceGearDialog(
        title: String,
        options: Array<String>,
        current: String,
        onSelected: (String) -> Unit
    ) {
        if (activeGearDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp)
        val rowPadH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)
        val rowPadV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._11sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._9sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            textDirection = View.TEXT_DIRECTION_LTR
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        val tvTitle = TextView(this).apply {
            text = title
            textSize = 17f
            gravity = Gravity.LEFT
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            textDirection = View.TEXT_DIRECTION_LTR
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            setPadding(0, 0, 0, gap)
        }
        container.addView(tvTitle)

        var dialogRef: Dialog? = null
        options.forEach { option ->
            val isSelected = option.equals(current, ignoreCase = true)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                textDirection = View.TEXT_DIRECTION_LTR
                setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
                background = SettingsCardStyleHelper.createCardBackground(
                    this@SearchBarSettingsActivity,
                    resolved
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = gap }
            }
            val tvOption = TextView(this).apply {
                text = option
                textSize = 14f
                gravity = Gravity.LEFT or Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_LTR
                textDirection = View.TEXT_DIRECTION_LTR
                setTextColor(if (isSelected) resolved.accent else resolved.textPrimary)
                layoutParams =
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = (10 * density).toInt()
                    }
            }
            val ivCheck = ImageView(this).apply {
                val size = (18 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size)
                if (isSelected) {
                    setImageResource(R.drawable.ic_setup_check_cyan)
                    setColorFilter(resolved.accent)
                    visibility = View.VISIBLE
                } else {
                    visibility = View.INVISIBLE
                }
            }
            row.addView(tvOption)
            row.addView(ivCheck)
            row.setOnClickListener {
                onSelected(option)
                dialogRef?.dismiss()
            }
            container.addView(row)
        }

        val btnCancel = TextView(this).apply {
            text = getString(android.R.string.cancel)
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(resolved.textPrimary)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
                setColor(ColorUtils.setAlphaComponent(resolved.accent, 24))
                setStroke(
                    resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                    resolved.accent
                )
            }
            layoutParams = LinearLayout.LayoutParams(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._100sdp),
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._36sdp)
            ).apply {
                gravity = Gravity.END
                topMargin = (4 * density).toInt()
            }
        }
        container.addView(btnCancel)

        val dialog = buildThemedDialog(container)
        dialogRef = dialog
        btnCancel.setOnClickListener { dialog.dismiss() }
        activeGearDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun buildThemedDialog(contentView: View): Dialog {
        contentView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        contentView.textDirection = View.TEXT_DIRECTION_LTR
        forceLtrViewHierarchy(contentView)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.root.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }
        return Dialog(this).apply {
            window?.apply {
                requestFeature(Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
                decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
                decorView.textDirection = View.TEXT_DIRECTION_LTR
            }
            setContentView(contentView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                activeGearDialog = null
            }
        }
    }

    private fun createOpaqueDialogBackground(
        resolved: ResolvedStyle
    ): android.graphics.drawable.Drawable? {
        if (resolved.isDefaultDark) {
            return ContextCompat.getDrawable(this, R.drawable.bg_popup)?.mutate()
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._14sdp)
            setColor(resolved.cardFill or 0xFF000000.toInt())
            setStroke(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                resolved.cardStroke
            )
        }
    }

    private fun openActivityWithInter(intent: Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    // =========================================================================
    // REFRESH UI & LIVE SEARCH BAR PREVIEW
    // =========================================================================
    private fun refreshAllUi() {
        refreshPlacementLabel()
        refreshColorBadges()
        refreshLogoSelection()
        if (mode == SearchBarConfig.MODE_NOVA_NOW) {
            if (binding.swNovaNowEnable.isChecked != config.enabled) {
                binding.swNovaNowEnable.isChecked = config.enabled
            }
            if (binding.swNovaNowShadowEnable.isChecked != config.hasShadow) {
                binding.swNovaNowShadowEnable.isChecked = config.hasShadow
            }
            val rad = config.cornerRadius.coerceIn(0, 100)
            if (binding.sbNovaNowCornerRadius.progress != rad) {
                binding.sbNovaNowCornerRadius.progress = rad
            }
            binding.tvNovaNowCornerRadiusValue.text = "${rad}%"
        }
        refreshLivePreview()
    }

    private fun refreshPlacementLabel() {
        binding.btnPlacementDropdown.text = if (mode == SearchBarConfig.MODE_DESKTOP) {
            when (config.placement) {
                "NONE" -> getString(R.string.hs_placement_none)
                "WIDGET" -> getString(R.string.hs_placement_widget)
                "DOCK_ABOVE" -> getString(R.string.setup_placement_dock_above)
                "DOCK_BELOW" -> getString(R.string.setup_placement_dock_below)
                "PERSISTENT" -> getString(R.string.hs_placement_persistent)
                else -> getString(R.string.setup_placement_dock_below)
            }
        } else {
            when (config.placement) {
                "Top" -> getString(R.string.setup_placement_top)
                "Bottom" -> getString(R.string.setup_placement_bottom)
                "Hidden", "None" -> getString(R.string.setup_placement_hidden)
                else -> config.placement
            }
        }
    }

    private fun refreshColorBadges() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.badgeColorPreview.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(config.surfaceColor)
            setStroke((1.5f * resources.displayMetrics.density).toInt(), resolved.accent)
        }
        binding.tvBadgeTt.setTextColor(config.effectiveTextColor())
        binding.viewBadgeAccentDot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(config.effectiveAccentColor())
        }
        binding.tvCustomColorHex.text = String.format("#%06X", 0xFFFFFF and currentTabColor())
    }

    private fun refreshLogoSelection() {
        val inds = arrayOf(binding.indLogo0, binding.indLogo1, binding.indLogo2, binding.indLogo3)
        inds.forEachIndexed { idx, view ->
            view.visibility = if (idx == config.logoStyle) View.VISIBLE else View.INVISIBLE
        }
    }

    private fun refreshLivePreview() {
        val density = resources.displayMetrics.density
        binding.liveSearchBarPreview.background =
            SearchBarConfig.buildBarBackground(config, density)
        binding.liveSearchBarPreview.elevation = if (config.hasShadow) 6f * density else 0f

        val logoRes = if (mode == SearchBarConfig.MODE_NOVA_NOW) {
            R.drawable.ic_search
        } else {
            when (config.logoStyle) {
                SearchBarConfig.LOGO_CALENDAR_SEARCH -> R.drawable.ic_bar_logo_calendar_search
                SearchBarConfig.LOGO_MAGNIFIER -> R.drawable.ic_search
                SearchBarConfig.LOGO_GOOGLE_G -> R.drawable.ic_bar_logo_google_g
                else -> R.drawable.ic_bar_logo_nova_dots
            }
        }
        binding.ivPreviewLeftLogo.setImageResource(logoRes)
        binding.ivPreviewLeftLogo.setColorFilter(
            if (mode == SearchBarConfig.MODE_NOVA_NOW) config.effectiveTextColor() else config.effectiveAccentColor()
        )

        binding.tvPreviewHint.text =
            if (mode == SearchBarConfig.MODE_NOVA_NOW) "Search apps" else ""
        binding.tvPreviewHint.setTextColor(config.effectiveTextColor())

        binding.containerPreviewActions.removeAllViews()
        if (mode != SearchBarConfig.MODE_NOVA_NOW) {
            val iconSize = (22 * density).toInt()
            val padEnd = (10 * density).toInt()

            for (action in config.orderedActions) {
                if (!config.enabledActions.contains(action)) continue
                if (action == SearchBarConfig.ACTION_DATE) {
                    val tv = TextView(this).apply {
                        text = SearchBarConfig.formatDate(config.dateFormat)
                        textSize = 12f
                        setTextColor(config.textColor)
                        setPadding(padEnd, 0, 4, 0)
                    }
                    binding.containerPreviewActions.addView(tv)
                } else {
                    val res = when (action) {
                        SearchBarConfig.ACTION_WEATHER -> R.drawable.ic_bar_weather
                        SearchBarConfig.ACTION_VOICE_SEARCH -> R.drawable.ic_bar_voice_search
                        SearchBarConfig.ACTION_ASSISTANT -> R.drawable.ic_bar_assistant
                        SearchBarConfig.ACTION_PLAY_STORE -> R.drawable.ic_bar_play_store
                        SearchBarConfig.ACTION_GOOGLE_APP -> R.drawable.ic_bar_logo_google_g
                        SearchBarConfig.ACTION_NOVA_SEARCH -> R.drawable.ic_bar_logo_nova_dots
                        SearchBarConfig.ACTION_APP_DRAWER -> R.drawable.ic_bar_app_drawer
                        SearchBarConfig.ACTION_GOOGLE_LENS -> R.drawable.ic_bar_lens
                        else -> R.drawable.ic_search
                    }
                    val iv = ImageView(this).apply {
                        layoutParams =
                            LinearLayout.LayoutParams(iconSize + padEnd, iconSize).apply {
                                marginStart = (4 * density).toInt()
                            }
                        setImageResource(res)
                        setColorFilter(config.effectiveAccentColor())
                    }
                    binding.containerPreviewActions.addView(iv)
                }
            }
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

    // =========================================================================
    // RECYCLERVIEW ADAPTER FOR ADDITIONAL ACTIONS
    // =========================================================================
    inner class AdditionalActionsAdapter(
        val items: MutableList<String>
    ) : RecyclerView.Adapter<AdditionalActionsAdapter.ActionVH>() {

        fun replaceAll(newItems: List<String>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ActionVH {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_search_bar_action, parent, false)
            return ActionVH(view)
        }

        override fun onBindViewHolder(holder: ActionVH, position: Int) {
            val key = items[position]
            val (title, subtitle, iconRes, hasGear) = when (key) {
                SearchBarConfig.ACTION_WEATHER -> Quad(
                    getString(R.string.weather_dialog_title),
                    getString(R.string.powered_by_accuweather),
                    R.drawable.ic_bar_weather,
                    true
                )

                SearchBarConfig.ACTION_VOICE_SEARCH -> Quad(
                    getString(R.string.nova_action_voice_search),
                    null,
                    R.drawable.ic_bar_voice_search,
                    false
                )

                SearchBarConfig.ACTION_ASSISTANT -> Quad(
                    getString(R.string.nova_action_assist),
                    null,
                    R.drawable.ic_bar_assistant,
                    true
                )

                SearchBarConfig.ACTION_PLAY_STORE -> Quad(
                    getString(R.string.play_store_title),
                    null,
                    R.drawable.ic_bar_play_store,
                    false
                )

                SearchBarConfig.ACTION_GOOGLE_APP -> Quad(
                    getString(R.string.google_app_title),
                    null,
                    R.drawable.ic_bar_logo_google_g,
                    false
                )

                SearchBarConfig.ACTION_NOVA_SEARCH -> Quad(
                    getString(R.string.launcher_search_title),
                    null,
                    R.drawable.ic_bar_logo_nova_dots,
                    false
                )

                SearchBarConfig.ACTION_APP_DRAWER -> Quad(
                    getString(R.string.app_drawer_title),
                    null,
                    R.drawable.ic_bar_app_drawer,
                    false
                )

                SearchBarConfig.ACTION_DATE -> Quad(
                    getString(R.string.date_format_title),
                    null,
                    R.drawable.ic_bar_date,
                    true
                )

                SearchBarConfig.ACTION_GOOGLE_LENS -> Quad(
                    getString(R.string.nova_action_google_lens),
                    null,
                    R.drawable.ic_bar_lens,
                    false
                )

                else -> Quad(key, null, R.drawable.ic_search, false)
            }

            val resolved = SettingsCardStyleHelper.resolve(this@SearchBarSettingsActivity)
            holder.itemView.background = SettingsCardStyleHelper.createCardBackground(
                this@SearchBarSettingsActivity,
                resolved
            )
            holder.tvTitle.setTextColor(resolved.textPrimary)
            holder.tvSubtitle.setTextColor(resolved.textSecondary)
            holder.btnGear.setColorFilter(resolved.accent)
            holder.ivHandle.setColorFilter(resolved.accent)
            holder.cbEnabled.background = SettingsCardStyleHelper.createCheckboxDrawable(
                this@SearchBarSettingsActivity,
                resolved
            )
            if (key == SearchBarConfig.ACTION_APP_DRAWER || key == SearchBarConfig.ACTION_DATE) {
                holder.ivIcon.setColorFilter(resolved.textPrimary)
            } else {
                holder.ivIcon.clearColorFilter()
            }

            holder.tvTitle.text = title
            if (subtitle != null) {
                holder.tvSubtitle.visibility = View.VISIBLE
                holder.tvSubtitle.text = subtitle
            } else {
                holder.tvSubtitle.visibility = View.GONE
            }
            holder.ivIcon.setImageResource(iconRes)

            holder.btnGear.visibility = if (hasGear) View.VISIBLE else View.GONE
            holder.btnGear.setOnClickListener {
                when (key) {
                    SearchBarConfig.ACTION_WEATHER -> showWeatherGearDialog()
                    SearchBarConfig.ACTION_ASSISTANT -> showAssistantGearDialog()
                    SearchBarConfig.ACTION_DATE -> showDateGearDialog()
                }
            }

            holder.cbEnabled.setOnCheckedChangeListener(null)
            holder.cbEnabled.isChecked = config.enabledActions.contains(key)
            holder.cbEnabled.setOnCheckedChangeListener { _, isChecked ->
                val newSet = config.enabledActions.toMutableSet()
                if (isChecked) newSet.add(key) else newSet.remove(key)
                config = config.copy(enabledActions = newSet)
                saveConfig()
            }

            holder.ivHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    itemTouchHelper.startDrag(holder)
                }
                false
            }
        }

        override fun getItemCount(): Int = items.size

        inner class ActionVH(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivActionIcon)
            val tvTitle: TextView = view.findViewById(R.id.tvActionTitle)
            val tvSubtitle: TextView = view.findViewById(R.id.tvActionSubtitle)
            val btnGear: ImageButton = view.findViewById(R.id.btnActionSettings)
            val cbEnabled: CheckBox = view.findViewById(R.id.cbActionEnabled)
            val ivHandle: ImageView = view.findViewById(R.id.ivDragHandle)
        }
    }


}
