package com.example.launcherai.ui

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.R
import com.example.launcherai.util.AppManager
import com.example.launcherai.databinding.ActivityFolderSettingsBinding
import com.example.launcherai.icons.FolderGeometry
import com.example.launcherai.icons.FolderIconRenderer
import com.example.launcherai.icons.IconShapeMasker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Nova Launcher Folders Settings Screen (SettingsFolder + FolderWindowSettings).
 * Includes live wallpaper opened-folder preview, Folder Icon Appearance navigation row,
 * Icon size + Match desktop size, expandable Label accordion, expandable 3-tab Colors accordion,
 * Mode-conditional Window/Immersive controls (Shadow, Card background, Align Bottom, Grid AUTO vs Picker),
 * Corner radius, Show folder name, Scroll direction, and Gestures & Behavior.
 */
class FolderSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFolderSettingsBinding
    private lateinit var prefs: SharedPreferences
    private var sampleDrawables: List<Drawable> = emptyList()

    private var activeColorTab = TAB_SURFACE
    private var isColorsExpanded = false
    private var activePopup: PopupWindow? = null

    // Folder Window state
    private var windowStyle: String = WINDOW_STYLE_WINDOW
    private var windowBgColor: Int = 0xFF202534.toInt()
    private var windowBgAlpha: Int = 80 // opacity % 0..100
    private var windowTextColor: Int = 0xFFFFFFFF.toInt()
    private var windowAccentColor: Int = 0xFFD54526.toInt()
    private var windowCornerRadius: Int = 16
    private var windowShadow: Boolean = true
    private var cardBackground: Boolean = false
    private var alignBottom: Boolean = false
    private var showFolderName: Boolean = true
    private var windowGridRows: Int = 3
    private var windowGridCols: Int = 4
    private var windowScrollDir: String = SCROLL_DIR_VERTICAL

    // Layout & Labels state
    private var matchDesktopSize: Boolean = true
    private var folderIconSizePercent: Int = 100
    private var folderLabelVisible: Boolean = true
    private var folderLabelSizePercent: Int = 100
    private var folderLabelFont: String = "Normal"
    private var folderLabelColor: Int = 0xFFFFFFFF.toInt()
    private var folderLabelShadow: Boolean = true
    private var folderLabelSingleLine: Boolean = true

    // Behavior state
    private var folderTapAction: String = TAP_ACTION_OPEN_FOLDER
    private var folderAutoClose: Boolean = true

    companion object {
        const val WINDOW_STYLE_WINDOW = "WINDOW"
        const val WINDOW_STYLE_IMMERSIVE = "IMMERSIVE"
        const val SCROLL_DIR_VERTICAL = "VERTICAL"
        const val SCROLL_DIR_HORIZONTAL = "HORIZONTAL"

        const val KEY_FOLDER_WINDOW_STYLE = "key_folder_window_style"
        const val KEY_FOLDER_WINDOW_BG_COLOR = "key_folder_window_bg_color"
        const val KEY_FOLDER_WINDOW_BG_ALPHA = "key_folder_window_bg_alpha"
        const val KEY_FOLDER_WINDOW_TEXT_COLOR = "key_folder_window_text_color"
        const val KEY_FOLDER_WINDOW_ACCENT_COLOR = "key_folder_window_accent_color"
        const val KEY_FOLDER_WINDOW_CORNER_RADIUS = "key_folder_window_corner_radius"
        const val KEY_FOLDER_WINDOW_SHADOW = "key_folder_window_shadow"
        const val KEY_FOLDER_IMMERSIVE_CARD_BG = "key_folder_immersive_card_bg"
        const val KEY_FOLDER_IMMERSIVE_ALIGN_BOTTOM = "key_folder_immersive_align_bottom"
        const val KEY_FOLDER_SHOW_NAME = "key_folder_show_name"
        const val KEY_FOLDER_GRID_ROWS = "key_folder_grid_rows"
        const val KEY_FOLDER_GRID_COLS = "key_folder_grid_cols"
        const val KEY_FOLDER_SCROLL_DIRECTION = "key_folder_scroll_direction"

        const val KEY_FOLDER_MATCH_DESKTOP_SIZE = "key_folder_match_desktop_size"
        const val KEY_FOLDER_ICON_SIZE_PERCENT = "key_folder_icon_size_percent"
        const val KEY_FOLDER_LABEL_VISIBLE = "key_folder_label_visible"
        const val KEY_FOLDER_LABEL_SIZE_PERCENT = "key_folder_label_size_percent"
        const val KEY_FOLDER_LABEL_FONT = "key_folder_label_font"
        const val KEY_FOLDER_LABEL_COLOR = "key_folder_label_color"
        const val KEY_FOLDER_LABEL_SHADOW = "key_folder_label_shadow"
        const val KEY_FOLDER_LABEL_SINGLE_LINE = "key_folder_label_single_line"

        const val KEY_FOLDER_TAP_ACTION = "key_folder_tap_action"
        const val KEY_FOLDER_AUTO_CLOSE = "key_folder_auto_close"
        const val TAP_ACTION_OPEN_FOLDER = "OPEN_FOLDER"
        const val TAP_ACTION_FIRST_APP = "FIRST_APP"

        private const val TAB_SURFACE = 0
        private const val TAB_TEXT = 1
        private const val TAB_ACCENT = 2
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = true
        )
        binding = ActivityFolderSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        loadState()
        applyFolderSettingsStyle()
        loadSampleIcons()
        setupListeners()
        refreshAllUi()
    }

    override fun onResume() {
        super.onResume()
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = true
        )
        applyFolderSettingsStyle()
        refreshFolderIconAppearanceRow()
        refreshOpenedFolderPreview()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun applyFolderSettingsStyle() {
        val resolved = SettingsCardStyleHelper.resolve(this)

        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.textPrimary)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        val cards = arrayOf(
            binding.cardIconSize,
            binding.rowMatchDesktopSize,
            binding.cardLabelAccordion,
            binding.cardColorsAccordion,
            binding.rowMode,
            binding.rowWindowShadow,
            binding.rowCardBackground,
            binding.rowAlignBottom,
            binding.rowCornerRadius,
            binding.rowShowFolderName,
            binding.rowFolderGrid,
            binding.rowScrollDirection,
            binding.rowFolderIconAppearance,
            binding.rowTapAction,
            binding.rowAutoClose
        )
        cards.forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        binding.cbMatchDesktopSize.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        binding.cbLabelShadow.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        binding.cbLabelSingleLine.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)

        val switches = listOf(
            binding.swFolderLabel,
            binding.swWindowShadow,
            binding.swCardBackground,
            binding.swAlignBottom,
            binding.swShowFolderName,
            binding.swAutoClose
        )
        val track = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        switches.forEach { sw ->
            sw.trackDrawable = track
        }

        binding.tvFolderLabelFontValue.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvModeValue.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvScrollDirectionValue.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
    }

    private fun loadState() {
        windowStyle = prefs.getString(KEY_FOLDER_WINDOW_STYLE, WINDOW_STYLE_WINDOW) ?: WINDOW_STYLE_WINDOW
        windowBgColor = prefs.getInt(KEY_FOLDER_WINDOW_BG_COLOR, ContextCompat.getColor(this, R.color.bg_dialog))
        windowBgAlpha = prefs.getInt(KEY_FOLDER_WINDOW_BG_ALPHA, 80).coerceIn(0, 100)
        windowTextColor = prefs.getInt(KEY_FOLDER_WINDOW_TEXT_COLOR, ContextCompat.getColor(this, R.color.white))
        windowAccentColor = prefs.getInt(KEY_FOLDER_WINDOW_ACCENT_COLOR, ContextCompat.getColor(this, R.color.nova_orange))
        windowCornerRadius = prefs.getInt(KEY_FOLDER_WINDOW_CORNER_RADIUS, 16).coerceIn(0, 32)
        windowShadow = prefs.getBoolean(KEY_FOLDER_WINDOW_SHADOW, true)
        cardBackground = prefs.getBoolean(KEY_FOLDER_IMMERSIVE_CARD_BG, true)
        alignBottom = prefs.getBoolean(KEY_FOLDER_IMMERSIVE_ALIGN_BOTTOM, true)
        showFolderName = prefs.getBoolean(KEY_FOLDER_SHOW_NAME, true)
        windowGridRows = prefs.getInt(KEY_FOLDER_GRID_ROWS, 3).coerceIn(2, 7)
        windowGridCols = prefs.getInt(KEY_FOLDER_GRID_COLS, 4).coerceIn(3, 6)
        windowScrollDir = prefs.getString(KEY_FOLDER_SCROLL_DIRECTION, SCROLL_DIR_VERTICAL) ?: SCROLL_DIR_VERTICAL

        matchDesktopSize = prefs.getBoolean(KEY_FOLDER_MATCH_DESKTOP_SIZE, true)
        folderIconSizePercent = prefs.getInt(KEY_FOLDER_ICON_SIZE_PERCENT, 100).coerceIn(70, 150)
        folderLabelVisible = prefs.getBoolean(KEY_FOLDER_LABEL_VISIBLE, true)
        folderLabelSizePercent = prefs.getInt(KEY_FOLDER_LABEL_SIZE_PERCENT, 100).coerceIn(80, 130)
        folderLabelFont = prefs.getString(KEY_FOLDER_LABEL_FONT, "Condensed") ?: "Condensed"
        folderLabelColor = prefs.getInt(KEY_FOLDER_LABEL_COLOR, windowTextColor)
        folderLabelShadow = prefs.getBoolean(KEY_FOLDER_LABEL_SHADOW, true)
        folderLabelSingleLine = prefs.getBoolean(KEY_FOLDER_LABEL_SINGLE_LINE, true)

        folderTapAction = prefs.getString(KEY_FOLDER_TAP_ACTION, TAP_ACTION_OPEN_FOLDER) ?: TAP_ACTION_OPEN_FOLDER
        folderAutoClose = prefs.getBoolean(KEY_FOLDER_AUTO_CLOSE, true)
    }



    private fun loadSampleIcons() {
        lifecycleScope.launch(Dispatchers.IO) {
            val apps = AppManager.getInstalledApps(this@FolderSettingsActivity)
            val icons = apps.take(9).mapNotNull { it.icon }
            val fallback = ContextCompat.getDrawable(this@FolderSettingsActivity, R.mipmap.ic_launcher)!!
            val resolved = if (icons.isNotEmpty()) icons else List(9) { fallback }
            withContext(Dispatchers.Main) {
                sampleDrawables = resolved
                refreshFolderIconAppearanceRow()
                refreshOpenedFolderPreview()
            }
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }

        // Folder icon appearance sub-screen entry
        binding.rowFolderIconAppearance.setOnClickListener {
            startActivity(Intent(this, FolderIconAppearanceActivity::class.java))
        }

        // Layout: Icon size + Match desktop size
        binding.sbFolderIconSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = 70 + progress
                if (fromUser && !matchDesktopSize) {
                    folderIconSizePercent = pct
                    prefs.edit().putInt(KEY_FOLDER_ICON_SIZE_PERCENT, pct).apply()
                    refreshIconSizeUi()
                    refreshOpenedFolderPreview()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        binding.btnIconSizeMinus.setOnClickListener {
            if (!matchDesktopSize && folderIconSizePercent > 70) {
                folderIconSizePercent = (folderIconSizePercent - 5).coerceAtLeast(70)
                prefs.edit().putInt(KEY_FOLDER_ICON_SIZE_PERCENT, folderIconSizePercent).apply()
                refreshIconSizeUi()
                refreshOpenedFolderPreview()
            }
        }
        binding.btnIconSizePlus.setOnClickListener {
            if (!matchDesktopSize && folderIconSizePercent < 150) {
                folderIconSizePercent = (folderIconSizePercent + 5).coerceAtMost(150)
                prefs.edit().putInt(KEY_FOLDER_ICON_SIZE_PERCENT, folderIconSizePercent).apply()
                refreshIconSizeUi()
                refreshOpenedFolderPreview()
            }
        }
        binding.cbMatchDesktopSize.setOnCheckedChangeListener { _, isChecked ->
            matchDesktopSize = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_MATCH_DESKTOP_SIZE, isChecked).apply()
            refreshIconSizeUi()
            refreshOpenedFolderPreview()
        }
        binding.rowMatchDesktopSize.setOnClickListener {
            binding.cbMatchDesktopSize.isChecked = !binding.cbMatchDesktopSize.isChecked
        }

        // Label card
        binding.rowLabelHeader.setOnClickListener {
            binding.swFolderLabel.isChecked = !binding.swFolderLabel.isChecked
        }
        binding.swFolderLabel.setOnCheckedChangeListener { _, isChecked ->
            folderLabelVisible = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_LABEL_VISIBLE, isChecked).apply()
            binding.containerLabelExpanded.visibility = if (isChecked) View.VISIBLE else View.GONE
            refreshOpenedFolderPreview()
        }
        binding.sbFolderLabelSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = (80 + progress).coerceIn(80, 130)
                binding.tvFolderLabelSizeValue.text = getString(R.string.folder_percent_format, pct)
                if (fromUser) {
                    folderLabelSizePercent = pct
                    prefs.edit().putInt(KEY_FOLDER_LABEL_SIZE_PERCENT, pct).apply()
                    refreshOpenedFolderPreview()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        binding.btnLabelFontDropdown.setOnClickListener {
            val fonts = arrayOf(
                getString(R.string.folder_font_normal),
                getString(R.string.folder_font_medium),
                getString(R.string.drawer_label_condensed),
                getString(R.string.folder_font_light)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.btnLabelFontDropdown, fonts) { chosen ->
                folderLabelFont = chosen
                prefs.edit().putString(KEY_FOLDER_LABEL_FONT, folderLabelFont).apply()
                binding.tvFolderLabelFontValue.text = folderLabelFont
                refreshOpenedFolderPreview()
            }
        }
        binding.rowLabelShadow.setOnClickListener {
            binding.cbLabelShadow.isChecked = !binding.cbLabelShadow.isChecked
        }
        binding.cbLabelShadow.setOnCheckedChangeListener { _, isChecked ->
            folderLabelShadow = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_LABEL_SHADOW, isChecked).apply()
            refreshOpenedFolderPreview()
        }
        binding.rowLabelSingleLine.setOnClickListener {
            binding.cbLabelSingleLine.isChecked = !binding.cbLabelSingleLine.isChecked
        }
        binding.cbLabelSingleLine.setOnCheckedChangeListener { _, isChecked ->
            folderLabelSingleLine = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_LABEL_SINGLE_LINE, isChecked).apply()
            refreshOpenedFolderPreview()
        }

        // Expandable 3-Tab Colors Accordion
        binding.rowColorsHeader.setOnClickListener {
            isColorsExpanded = !isColorsExpanded
            binding.containerColorsExpanded.visibility = if (isColorsExpanded) View.VISIBLE else View.GONE
            binding.ivColorsChevron.rotation = if (isColorsExpanded) 0f else -90f
            if (isColorsExpanded) rebuildPaletteGrids()
        }
        binding.tabColorSurface.setOnClickListener { switchColorTab(TAB_SURFACE) }
        binding.tabColorText.setOnClickListener { switchColorTab(TAB_TEXT) }
        binding.tabColorAccent.setOnClickListener { switchColorTab(TAB_ACCENT) }
        binding.rowCustomColor.setOnClickListener { showCustomHexDialog() }

        binding.sbWindowTransparency.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val transparency = progress.coerceIn(0, 100)
                binding.tvWindowTransparencyValue.text = getString(R.string.folder_percent_format, transparency)
                if (fromUser) {
                    windowBgAlpha = (100 - transparency).coerceIn(0, 100)
                    prefs.edit().putInt(KEY_FOLDER_WINDOW_BG_ALPHA, windowBgAlpha).apply()
                    refreshFolderIconAppearanceRow()
                    refreshOpenedFolderPreview()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Mode dropdown (Window | Immersive)
        binding.rowMode.setOnClickListener {
            val labels = arrayOf(
                getString(R.string.folder_settings_mode_window),
                getString(R.string.folder_settings_mode_immersive)
            )
            val immersiveStr = getString(R.string.folder_settings_mode_immersive)
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.tvModeValue, labels) { chosen ->
                windowStyle = if (chosen == immersiveStr) WINDOW_STYLE_IMMERSIVE else WINDOW_STYLE_WINDOW
                prefs.edit().putString(KEY_FOLDER_WINDOW_STYLE, windowStyle).apply()
                refreshModeDependentControls()
                refreshOpenedFolderPreview()
            }
        }

        // Window Shadow (WINDOW only)
        binding.swWindowShadow.setOnCheckedChangeListener { _, isChecked ->
            windowShadow = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_WINDOW_SHADOW, isChecked).apply()
            refreshOpenedFolderPreview()
        }
        binding.rowWindowShadow.setOnClickListener {
            binding.swWindowShadow.isChecked = !binding.swWindowShadow.isChecked
        }

        // Card background (IMMERSIVE only)
        binding.swCardBackground.setOnCheckedChangeListener { _, isChecked ->
            cardBackground = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_IMMERSIVE_CARD_BG, isChecked).apply()
            refreshModeDependentControls()
            refreshOpenedFolderPreview()
        }
        binding.rowCardBackground.setOnClickListener {
            binding.swCardBackground.isChecked = !binding.swCardBackground.isChecked
        }

        // Align Bottom (IMMERSIVE only)
        binding.swAlignBottom.setOnCheckedChangeListener { _, isChecked ->
            alignBottom = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_IMMERSIVE_ALIGN_BOTTOM, isChecked).apply()
            refreshOpenedFolderPreview()
        }
        binding.rowAlignBottom.setOnClickListener {
            binding.swAlignBottom.isChecked = !binding.swAlignBottom.isChecked
        }

        // Grid row (AUTO in Window; visual picker in Immersive)
        binding.rowFolderGrid.setOnClickListener {
            val resolved = FolderGeometry.resolveFolderWindowAppearance(
                windowStyle, windowShadow, cardBackground, alignBottom, windowCornerRadius, windowBgAlpha
            )
            if (resolved.isGridAutoLocked) return@setOnClickListener
            val dlg = FolderGridDialogFragment.newInstance()
            dlg.setOnGridSavedListener { cols, rows ->
                windowGridCols = cols
                windowGridRows = rows
                refreshModeDependentControls()
                refreshOpenedFolderPreview()
            }
            dlg.show(supportFragmentManager, FolderGridDialogFragment.TAG)
        }

        // Corner radius slider + stepper + clickable number
        binding.sbCornerRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                windowCornerRadius = progress.coerceIn(0, 32)
                binding.tvCornerRadiusValue.text = getString(R.string.folder_corner_radius_format, windowCornerRadius)
                if (fromUser) {
                    prefs.edit().putInt(KEY_FOLDER_WINDOW_CORNER_RADIUS, windowCornerRadius).apply()
                    refreshOpenedFolderPreview()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        binding.btnCornerRadiusMinus.setOnClickListener {
            if (binding.sbCornerRadius.isEnabled && windowCornerRadius > 0) {
                windowCornerRadius = (windowCornerRadius - 2).coerceAtLeast(0)
                prefs.edit().putInt(KEY_FOLDER_WINDOW_CORNER_RADIUS, windowCornerRadius).apply()
                binding.sbCornerRadius.progress = windowCornerRadius
                binding.tvCornerRadiusValue.text = getString(R.string.folder_corner_radius_format, windowCornerRadius)
                refreshOpenedFolderPreview()
            }
        }
        binding.btnCornerRadiusPlus.setOnClickListener {
            if (binding.sbCornerRadius.isEnabled && windowCornerRadius < 32) {
                windowCornerRadius = (windowCornerRadius + 2).coerceAtMost(32)
                prefs.edit().putInt(KEY_FOLDER_WINDOW_CORNER_RADIUS, windowCornerRadius).apply()
                binding.sbCornerRadius.progress = windowCornerRadius
                binding.tvCornerRadiusValue.text = getString(R.string.folder_corner_radius_format, windowCornerRadius)
                refreshOpenedFolderPreview()
            }
        }
        binding.tvCornerRadiusValue.setOnClickListener {
            if (!binding.sbCornerRadius.isEnabled) return@setOnClickListener
            val resolved = SettingsCardStyleHelper.resolve(this)
            val density = resources.displayMetrics.density
            val dialog = android.app.Dialog(this)
            dialog.window?.requestFeature(android.view.Window.FEATURE_NO_TITLE)
            dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))

            val root = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                val pad = (20 * density).toInt()
                setPadding(pad, pad, pad, pad)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 16f * density
                    setColor(resolved.cardFill)
                    setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
                }
            }

            val tvTitle = TextView(this).apply {
                text = getString(R.string.folder_corner_radius_dialog_title)
                textSize = 18f
                setTextColor(resolved.textPrimary)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            root.addView(tvTitle)

            val input = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                setText(windowCornerRadius.toString())
                setTextColor(resolved.textPrimary)
                setHintTextColor(resolved.textSecondary)
                backgroundTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (14 * density).toInt() }
            }
            root.addView(input)

            val btnRow = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (18 * density).toInt() }
            }

            val btnCancel = TextView(this).apply {
                text = getString(android.R.string.cancel)
                gravity = android.view.Gravity.CENTER
                textSize = 14f
                setTextColor(resolved.textPrimary)
                val hPad = (16 * density).toInt()
                val vPad = (10 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 12f * density
                    setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 28 else 42))
                    setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
                }
                layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = (8 * density).toInt()
                }
                setOnClickListener { dialog.dismiss() }
            }

            val btnOk = TextView(this).apply {
                text = getString(android.R.string.ok)
                gravity = android.view.Gravity.CENTER
                textSize = 14f
                setTextColor(
                    if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65)
                        android.graphics.Color.BLACK else android.graphics.Color.WHITE
                )
                val hPad = (16 * density).toInt()
                val vPad = (10 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 12f * density
                    setColor(resolved.accent)
                }
                layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (8 * density).toInt()
                }
                setOnClickListener {
                    val parsed = input.text.toString().toIntOrNull()?.coerceIn(0, 32)
                    if (parsed != null) {
                        windowCornerRadius = parsed
                        prefs.edit().putInt(KEY_FOLDER_WINDOW_CORNER_RADIUS, parsed).apply()
                        binding.sbCornerRadius.progress = parsed
                        binding.tvCornerRadiusValue.text = getString(R.string.folder_corner_radius_format, parsed)
                        refreshOpenedFolderPreview()
                    }
                    dialog.dismiss()
                }
            }

            btnRow.addView(btnCancel)
            btnRow.addView(btnOk)
            root.addView(btnRow)

            dialog.setContentView(root)
            dialog.show()
            dialog.window?.let { w ->
                w.setLayout((resources.displayMetrics.widthPixels * 0.88).toInt(), android.view.ViewGroup.LayoutParams.WRAP_CONTENT)
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.setDimAmount(0.6f)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    try {
                        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                        w.attributes = w.attributes.apply { blurBehindRadius = (35 * density).toInt() }
                    } catch (_: Throwable) {}
                }
            }
        }

        // Show folder name switch
        binding.swShowFolderName.setOnCheckedChangeListener { _, isChecked ->
            showFolderName = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_SHOW_NAME, isChecked).apply()
            refreshOpenedFolderPreview()
        }
        binding.rowShowFolderName.setOnClickListener {
            binding.swShowFolderName.isChecked = !binding.swShowFolderName.isChecked
        }

        // Scroll direction dropdown
        binding.rowScrollDirection.setOnClickListener {
            val labels = arrayOf(
                getString(R.string.folder_settings_scroll_vertical),
                getString(R.string.folder_settings_scroll_horizontal)
            )
            val horizontalStr = getString(R.string.folder_settings_scroll_horizontal)
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.tvScrollDirectionValue, labels) { chosen ->
                windowScrollDir = if (chosen == horizontalStr) SCROLL_DIR_HORIZONTAL else SCROLL_DIR_VERTICAL
                prefs.edit().putString(KEY_FOLDER_SCROLL_DIRECTION, windowScrollDir).apply()
                binding.tvScrollDirectionValue.text = chosen
                refreshOpenedFolderPreview()
            }
        }

        // Gestures & Behavior
        binding.rowTapAction.setOnClickListener {
            val items = arrayOf(
                getString(R.string.folder_tap_action_open_desc),
                getString(R.string.folder_tap_action_first_app_desc)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.rowTapAction, items) { chosen ->
                folderTapAction = if (chosen == items[1]) TAP_ACTION_FIRST_APP else TAP_ACTION_OPEN_FOLDER
                prefs.edit().putString(KEY_FOLDER_TAP_ACTION, folderTapAction).apply()
                refreshTapActionSummary()
            }
        }
        binding.swAutoClose.setOnCheckedChangeListener { _, isChecked ->
            folderAutoClose = isChecked
            prefs.edit().putBoolean(KEY_FOLDER_AUTO_CLOSE, isChecked).apply()
        }
        binding.rowAutoClose.setOnClickListener {
            binding.swAutoClose.isChecked = !binding.swAutoClose.isChecked
        }
    }

    private fun refreshAllUi() {
        binding.cbMatchDesktopSize.isChecked = matchDesktopSize
        binding.swFolderLabel.isChecked = folderLabelVisible
        binding.containerLabelExpanded.visibility = if (folderLabelVisible) View.VISIBLE else View.GONE
        binding.sbFolderLabelSize.progress = (folderLabelSizePercent - 80).coerceIn(0, 50)
        binding.tvFolderLabelSizeValue.text = getString(R.string.folder_percent_format, folderLabelSizePercent)
        binding.tvFolderLabelFontValue.text = folderLabelFont
        binding.cbLabelShadow.isChecked = folderLabelShadow
        binding.cbLabelSingleLine.isChecked = folderLabelSingleLine

        binding.sbWindowTransparency.progress = (100 - windowBgAlpha).coerceIn(0, 100)
        binding.tvWindowTransparencyValue.text = getString(R.string.folder_percent_format, 100 - windowBgAlpha)

        binding.swWindowShadow.isChecked = windowShadow
        binding.swCardBackground.isChecked = cardBackground
        binding.swAlignBottom.isChecked = alignBottom
        binding.sbCornerRadius.progress = windowCornerRadius
        binding.tvCornerRadiusValue.text = getString(R.string.folder_corner_radius_format, windowCornerRadius)
        binding.swShowFolderName.isChecked = showFolderName
        binding.tvScrollDirectionValue.text =
            if (windowScrollDir == SCROLL_DIR_HORIZONTAL) getString(R.string.folder_settings_scroll_horizontal) else getString(R.string.folder_settings_scroll_vertical)
        binding.swAutoClose.isChecked = folderAutoClose

        switchColorTab(activeColorTab)
        refreshColorBadge()
        refreshIconSizeUi()
        refreshModeDependentControls()
        refreshTapActionSummary()
        refreshFolderIconAppearanceRow()
        refreshOpenedFolderPreview()
    }

    private fun refreshIconSizeUi() {
        val desktopPct = prefs.getInt("key_desktop_icon_size_percent", 100).coerceIn(70, 150)
        val effective = if (matchDesktopSize) desktopPct else folderIconSizePercent
        binding.sbFolderIconSize.progress = (effective - 70).coerceIn(0, 80)
        binding.sbFolderIconSize.isEnabled = !matchDesktopSize
        binding.btnIconSizeMinus.isEnabled = !matchDesktopSize
        binding.btnIconSizePlus.isEnabled = !matchDesktopSize
        binding.sbFolderIconSize.alpha = if (matchDesktopSize) 0.45f else 1.0f
        binding.tvFolderIconSizeValue.text = if (matchDesktopSize) {
            getString(R.string.folder_match_desktop_suffix, effective)
        } else {
            getString(R.string.folder_percent_format, effective)
        }
    }

    private fun refreshModeDependentControls() {
        val resolved = FolderGeometry.resolveFolderWindowAppearance(
            style = windowStyle,
            shadowEnabled = windowShadow,
            cardBackgroundEnabled = cardBackground,
            alignBottomEnabled = alignBottom,
            cornerRadiusDp = windowCornerRadius,
            bgAlphaPercent = windowBgAlpha
        )
        binding.tvModeValue.text = if (resolved.isImmersive) getString(R.string.folder_settings_mode_immersive) else getString(R.string.folder_settings_mode_window)
        binding.rowWindowShadow.visibility = if (!resolved.isImmersive) View.VISIBLE else View.GONE
        binding.rowCardBackground.visibility = if (resolved.isImmersive) View.VISIBLE else View.GONE
        binding.rowAlignBottom.visibility = if (resolved.isImmersive) View.VISIBLE else View.GONE

        // Grid locked to AUTO in Window mode, interactive in Immersive mode
        binding.rowFolderGrid.isEnabled = !resolved.isGridAutoLocked
        binding.rowFolderGrid.alpha = if (resolved.isGridAutoLocked) 0.7f else 1.0f
        if (resolved.isGridAutoLocked) {
            binding.tvFolderGridTitle.setTextColor(ContextCompat.getColor(this, R.color.setup_text_secondary))
            binding.tvGridAutoBadge.visibility = View.VISIBLE
            binding.miniGridPreview.visibility = View.GONE
            binding.tvFolderGridSubtitle.visibility = View.GONE
        } else {
            binding.tvFolderGridTitle.setTextColor(ContextCompat.getColor(this, R.color.white))
            binding.tvGridAutoBadge.visibility = View.GONE
            binding.miniGridPreview.visibility = View.VISIBLE
            binding.miniGridPreview.isMiniThumbnail = true
            binding.miniGridPreview.setGrid(windowGridRows, windowGridCols)
            binding.tvFolderGridSubtitle.visibility = View.VISIBLE
            binding.tvFolderGridSubtitle.text = "$windowGridRows × $windowGridCols"
        }

        // Corner radius active when Window OR Immersive Card background is ON
        binding.sbCornerRadius.isEnabled = resolved.isCornerRadiusEnabled
        binding.btnCornerRadiusMinus.isEnabled = resolved.isCornerRadiusEnabled
        binding.btnCornerRadiusPlus.isEnabled = resolved.isCornerRadiusEnabled
        binding.rowCornerRadius.alpha = if (resolved.isCornerRadiusEnabled) 1.0f else 0.45f
    }

    private fun refreshTapActionSummary() {
        binding.tvTapActionSummary.text = if (folderTapAction == TAP_ACTION_FIRST_APP) {
            getString(R.string.folder_tap_action_first_app_desc)
        } else {
            getString(R.string.folder_tap_action_open_desc)
        }
    }

    private fun refreshFolderIconAppearanceRow() {
        val preview = prefs.getString("key_folder_icon_preview", FolderIconRenderer.PREVIEW_GRID)
            ?: FolderIconRenderer.PREVIEW_GRID
        val previewName = when (preview.uppercase()) {
            FolderIconRenderer.PREVIEW_GRID_9 -> getString(R.string.folder_appearance_grid_3x3)
            FolderIconRenderer.PREVIEW_RADIAL_5 -> getString(R.string.folder_appearance_radial)
            FolderIconRenderer.PREVIEW_RADIAL_9 -> getString(R.string.folder_appearance_radial_clustered)
            FolderIconRenderer.PREVIEW_STACK -> getString(R.string.folder_appearance_stack)
            FolderIconRenderer.PREVIEW_FAN -> getString(R.string.folder_appearance_fan)
            FolderIconRenderer.PREVIEW_LINE -> getString(R.string.folder_appearance_line)
            FolderIconRenderer.PREVIEW_FIRST_APP -> getString(R.string.folder_appearance_first_app)
            else -> getString(R.string.folder_appearance_grid)
        }
        val rawShape = prefs.getString("key_folder_icon_shape", FolderIconRenderer.SHAPE_SYSTEM)
            ?: FolderIconRenderer.SHAPE_SYSTEM
        val shapeLabel = if (rawShape == FolderIconRenderer.SHAPE_SYSTEM) getString(R.string.folder_appearance_adaptive) else rawShape
        val matched = prefs.getBoolean("key_folder_icon_match_window_color", true)
        val colorTag = if (matched) getString(R.string.folder_appearance_match_window) else getString(R.string.folder_appearance_custom_color)
        binding.tvFolderIconAppearanceSummary.text = "$previewName • $shapeLabel • $colorTag"

        if (sampleDrawables.isNotEmpty()) {
            val sizePx = (44 * resources.displayMetrics.density).toInt()
//            binding.ivFolderIconThumb.setImageDrawable(
//                FolderIconRenderer.renderFolderIconFromPrefs(this, sampleDrawables, sizePx)
//            )
        }
    }

    private fun switchColorTab(tab: Int) {
        activeColorTab = tab
        val activeColor = ContextCompat.getColor(this, R.color.accent_cyan)
        val inactiveColor = ContextCompat.getColor(this, R.color.setup_text_secondary)
        val activeTabBg = ContextCompat.getColor(this, R.color.setup_dropdown_bg)
        val tabs = arrayOf(binding.tabColorSurface, binding.tabColorText, binding.tabColorAccent)
        tabs.forEachIndexed { idx, tv ->
            val selected = idx == tab
            tv.setTextColor(if (selected) activeColor else inactiveColor)
            tv.setBackgroundColor(if (selected) activeTabBg else Color.TRANSPARENT)
        }
        if (isColorsExpanded) rebuildPaletteGrids()
    }

    private fun currentTabColor(): Int = when (activeColorTab) {
        TAB_TEXT -> windowTextColor
        TAB_ACCENT -> windowAccentColor
        else -> windowBgColor
    }

    private fun applyColorForActiveTab(color: Int) {
        when (activeColorTab) {
            TAB_TEXT -> {
                windowTextColor = color
                folderLabelColor = color
                prefs.edit()
                    .putInt(KEY_FOLDER_WINDOW_TEXT_COLOR, color)
                    .putInt(KEY_FOLDER_LABEL_COLOR, color)
                    .apply()
            }
            TAB_ACCENT -> {
                windowAccentColor = color
                prefs.edit().putInt(KEY_FOLDER_WINDOW_ACCENT_COLOR, color).apply()
            }
            else -> {
                windowBgColor = color
                prefs.edit().putInt(KEY_FOLDER_WINDOW_BG_COLOR, color).apply()
                refreshFolderIconAppearanceRow()
            }
        }
        rebuildPaletteGrids()
        refreshOpenedFolderPreview()
    }

    private fun refreshColorBadge() {
    }

    private fun rebuildPaletteGrids() {
        populateSwatchGrid(binding.gridSystemPalette, SearchBarConfig.SYSTEM_PALETTE_COLORS)
        populateSwatchGrid(binding.gridFixedPalette, SearchBarConfig.FIXED_PALETTE_COLORS)
        binding.tvCustomColorHex.text = String.format("#%06X", 0xFFFFFF and currentTabColor())
    }

    private fun populateSwatchGrid(grid: GridLayout, colors: IntArray) {
        grid.removeAllViews()
        val selected = currentTabColor()
        val density = resources.displayMetrics.density
        val sizePx = (38 * density).toInt()
        val marginPx = (5 * density).toInt()

        for (color in colors) {
            val circle = View(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = sizePx
                    height = sizePx
                    setMargins(marginPx, marginPx, marginPx, marginPx)
                }
                val isSelected = (color and 0xFFFFFF) == (selected and 0xFFFFFF)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (isSelected) {
                        setStroke((3 * density).toInt(), ContextCompat.getColor(this@FolderSettingsActivity, R.color.accent_cyan))
                    } else {
                        setStroke((1 * density).toInt(), ContextCompat.getColor(this@FolderSettingsActivity, R.color.ls_card_stroke))
                    }
                }
                setOnClickListener { applyColorForActiveTab(color) }
            }
            grid.addView(circle)
        }
    }

    private fun showCustomHexDialog() {
        val tabTitle = when (activeColorTab) {
            TAB_TEXT -> getString(R.string.folder_color_title_text)
            TAB_ACCENT -> getString(R.string.folder_color_title_accent)
            else -> getString(R.string.folder_color_title_surface)
        }
        val defaultCol = when (activeColorTab) {
            TAB_TEXT -> ContextCompat.getColor(this, R.color.white)
            TAB_ACCENT -> ContextCompat.getColor(this, R.color.nova_orange)
            else -> ContextCompat.getColor(this, R.color.bg_dialog)
        }
        NovaColorPickerBottomSheet.newInstance(
            title = tabTitle,
            initialColor = currentTabColor(),
            defaultColor = defaultCol
        ) { chosen ->
            applyColorForActiveTab(chosen)
        }.show(supportFragmentManager, NovaColorPickerBottomSheet.TAG)
    }

    private fun refreshOpenedFolderPreview() {
        val density = resources.displayMetrics.density
        val resolved = FolderGeometry.resolveFolderWindowAppearance(
            style = windowStyle,
            shadowEnabled = windowShadow,
            cardBackgroundEnabled = cardBackground,
            alignBottomEnabled = alignBottom,
            cornerRadiusDp = windowCornerRadius,
            bgAlphaPercent = windowBgAlpha
        )

        val targetCols = if (resolved.isImmersive) 4 else 2
        if (binding.previewAppsGrid.columnCount != targetCols) {
            if (targetCols < binding.previewAppsGrid.columnCount) {
                updatePreviewGridSpecs(targetCols)
                binding.previewAppsGrid.columnCount = targetCols
            } else {
                binding.previewAppsGrid.columnCount = targetCols
                updatePreviewGridSpecs(targetCols)
            }
        } else {
            updatePreviewGridSpecs(targetCols)
        }

        val isVerticalScroll = windowScrollDir == SCROLL_DIR_VERTICAL
        val padH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._16sdp)
        val padTop = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp)
        val padBottom = if (resolved.isImmersive) 0 else padTop
        binding.previewBackdrop.setPadding(padH, padTop, padH, padBottom)

        val lp = binding.previewFolderCard.layoutParams as FrameLayout.LayoutParams
        if (resolved.isImmersive) {
            lp.width = FrameLayout.LayoutParams.MATCH_PARENT
            lp.height = FrameLayout.LayoutParams.MATCH_PARENT
            lp.topMargin = (28 * density).toInt()
            lp.gravity = Gravity.BOTTOM
            binding.previewFolderCard.gravity = Gravity.TOP
            val cardPadH = (12 * density).toInt()
            val cardPadV = (20 * density).toInt()
            binding.previewFolderCard.setPadding(cardPadH, cardPadV, cardPadH, cardPadV)
            binding.previewFolderHeader.visibility = View.GONE
            binding.previewPageDotsVertical.visibility = View.GONE
            binding.previewImmersiveHeader.visibility = if (showFolderName) View.VISIBLE else View.GONE
        } else {
            lp.width = (146 * density).toInt()
            lp.height = FrameLayout.LayoutParams.WRAP_CONTENT
            lp.topMargin = 0
            lp.gravity = Gravity.END or Gravity.CENTER_VERTICAL
            binding.previewFolderCard.gravity = Gravity.TOP
            val cardPad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._10sdp)
            binding.previewFolderCard.setPadding(cardPad, cardPad, cardPad, cardPad)
            binding.previewImmersiveHeader.visibility = View.GONE
            binding.previewFolderHeader.visibility = if (showFolderName) View.VISIBLE else View.GONE
            binding.previewPageDots.visibility = if (isVerticalScroll) View.GONE else View.VISIBLE
            binding.previewPageDotsVertical.visibility = if (isVerticalScroll) View.VISIBLE else View.GONE
        }
        binding.previewFolderCard.layoutParams = lp

        binding.previewFolderCard.elevation = resolved.effectiveElevationDp * density
        val alphaInt = ((resolved.effectiveBackgroundAlpha / 100f) * 255).toInt().coerceIn(0, 255)
        val fillColor = if (resolved.showCardBackground) {
            ColorUtils.setAlphaComponent(windowBgColor, alphaInt)
        } else {
            Color.TRANSPARENT
        }
        val r = resolved.effectiveCornerRadiusDp * density
        binding.previewFolderCard.background = GradientDrawable().apply {
            setColor(fillColor)
            if (resolved.isImmersive) {
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            } else {
                cornerRadius = r
            }
        }

        // Folder header name + accent dots (Window bottom footer, Vertical dots, Immersive top header)
        val activeDotColor = windowAccentColor or 0xFF000000.toInt()
        val inactiveDotColor = ContextCompat.getColor(this, R.color.folder_inactive_dot)
        binding.tvPreviewFolderTitle.setTextColor(windowTextColor)
        binding.tvPreviewOverflowDots.setTextColor(windowTextColor)
        (binding.dotPreviewActive.background as? GradientDrawable)?.setColor(activeDotColor)
        (binding.dotPreviewInactive.background as? GradientDrawable)?.setColor(inactiveDotColor)
        (binding.dotPreviewVertActive.background as? GradientDrawable)?.setColor(activeDotColor)
        (binding.dotPreviewVertInactive.background as? GradientDrawable)?.setColor(inactiveDotColor)
        binding.tvPreviewImmersiveTitle.setTextColor(windowTextColor)
        binding.tvPreviewImmersiveOverflow.setTextColor(windowTextColor)
        (binding.dotPreviewImmersiveActive.background as? GradientDrawable)?.setColor(activeDotColor)
        (binding.dotPreviewImmersiveInactive.background as? GradientDrawable)?.setColor(inactiveDotColor)

        // Sample icons & labels
        val effectiveIconPct = if (matchDesktopSize) {
            prefs.getInt("key_desktop_icon_size_percent", 100)
        } else {
            folderIconSizePercent
        }
        val iconPx = (36f * density * (effectiveIconPct / 100f)).toInt().coerceIn((24 * density).toInt(), (48 * density).toInt())
        val iconShape = prefs.getString("key_icon_shape", "Round") ?: "Round"
        val iconViews = arrayOf(binding.ivSampleApp1, binding.ivSampleApp2, binding.ivSampleApp3, binding.ivSampleApp4)
        val labelViews = arrayOf(binding.tvSampleApp1, binding.tvSampleApp2, binding.tvSampleApp3, binding.tvSampleApp4)
        val previewDrawables = arrayOf(
            androidx.core.content.ContextCompat.getDrawable(this, R.mipmap.ic_launcher),
            androidx.core.content.ContextCompat.getDrawable(this, R.drawable.ic_messages),
            androidx.core.content.ContextCompat.getDrawable(this, R.drawable.ic_safari),
            androidx.core.content.ContextCompat.getDrawable(this, R.drawable.ic_preview_music)
        )
        val previewLabels = arrayOf(
            getString(R.string.app_name),
            "Messages",
            "Safari",
            "Music"
        )

        val tf = when (folderLabelFont) {
            "Medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            "Condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            "Light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            else -> Typeface.DEFAULT
        }

        for (i in 0 until 4) {
            val iv = iconViews[i]
            iv.layoutParams = iv.layoutParams.apply {
                width = iconPx
                height = iconPx
            }
            previewDrawables[i]?.let { rawDrawable ->
                val masked = IconShapeMasker.createMaskedIcon(this, rawDrawable, iconShape, effectiveIconPct, iconPx)
                iv.setImageDrawable(masked ?: rawDrawable)
            }

            val tv = labelViews[i]
            tv.text = previewLabels[i]
            tv.visibility = if (folderLabelVisible) View.VISIBLE else View.GONE
            tv.textSize = 10.5f * (folderLabelSizePercent / 100f)
            tv.typeface = tf
            tv.setTextColor(folderLabelColor)
            if (folderLabelShadow) {
                tv.setShadowLayer(3f, 0f, 1f, 0x88000000.toInt())
            } else {
                tv.setShadowLayer(0f, 0f, 0f, 0)
            }
            tv.maxLines = if (folderLabelSingleLine) 1 else 2
            tv.isSingleLine = folderLabelSingleLine
        }
    }

    private fun updatePreviewGridSpecs(cols: Int) {
        val previewItems = listOf(
            R.mipmap.ic_launcher to getString(R.string.app_name),
            R.drawable.ic_messages to "Messages",
            R.drawable.ic_safari to "Safari",
            R.drawable.ic_preview_music to "Music"
        )
        for (i in 0 until binding.previewAppsGrid.childCount) {
            val child = binding.previewAppsGrid.getChildAt(i)
            if (child is android.view.ViewGroup && i < previewItems.size) {
                (child.getChildAt(0) as? android.widget.ImageView)?.setImageResource(previewItems[i].first)
                (child.getChildAt(1) as? TextView)?.text = previewItems[i].second
            }
            val glp = child.layoutParams as GridLayout.LayoutParams
            glp.rowSpec = GridLayout.spec(i / cols)
            glp.columnSpec = GridLayout.spec(i % cols, 1f)
            child.layoutParams = glp
        }
    }
}
