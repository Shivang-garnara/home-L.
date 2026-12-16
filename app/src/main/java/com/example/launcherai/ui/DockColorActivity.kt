package com.example.launcherai.ui

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.widget.TextViewCompat
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.DockBackgroundConfig
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.databinding.ActivityDockColorBinding
import com.example.launcherai.icons.FolderIconRenderer
import com.example.launcherai.util.AppManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt


class DockColorActivity : BaseActivity<ActivityDockColorBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityDockColorBinding {
        return ActivityDockColorBinding.inflate(inflater)
    }

    enum class ColorTarget(val key: String) {
        DOCK("dock"),
        HOME_SCREEN("home_screen"),
        APP_DRAWER("app_drawer"),
        FOLDERS("folders"),
        FOLDER_ICON("folder_icon"),
        SEARCH_BAR("search_bar"),
        POPUP_MENU("popup_menu"),
        FEED_PAGE("feed_page"),
        LAUNCHER_SETTINGS("launcher_settings");

        companion object {
            fun fromKey(key: String?): ColorTarget =
                entries.firstOrNull { it.key == key } ?: DOCK
        }
    }

    private enum class Tab { SURFACE, TEXT, ACCENT }

    private var target: ColorTarget = ColorTarget.DOCK
    private var activeTab: Tab = Tab.SURFACE
    private var dockBgConfig: DockBackgroundConfig = DockBackgroundConfig()
    private var searchBarMode: String = SearchBarConfig.MODE_DESKTOP
    private var searchBarConfig: SearchBarConfig? = null
    private var surfaceColor: Int = Color.parseColor("#884725")
    private var textColor: Int = Color.WHITE
    private var accentColor: Int = Color.parseColor("#06B6D4")
    private var textMinContrast: Int = 20
    private var accentMinContrast: Int = 35
    private var drawerTransparencyPercent: Int = 0
    private var folderIconTransparencyPercent: Int = 20
    private var popupTransparencyPercent: Int = 0
    private var feedTransparencyPercent: Int = 0
    private var launcherSettingsTransparencyPercent: Int = 0
    private var folderIconSampleDrawables: List<Drawable> = emptyList()
    private var hasCustomDrawerAccent: Boolean = false
    private var adjustLowContrast: Boolean = true
    private var updatingSlidersProgrammatically = false
    private val currentHsv = floatArrayOf(0f, 0f, 1f)
    private var activePopup: PopupWindow? = null

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        binding.ivDockPrev1.setImageResource(R.mipmap.ic_launcher)
        binding.tvDockPrev1.text = getString(R.string.app_name)
        binding.ivDrawerPrev1.setImageResource(R.mipmap.ic_launcher)
        binding.tvDrawerPrev1.text = getString(R.string.app_name)

        loadBanner()
        target = ColorTarget.fromKey(intent.getStringExtra(EXTRA_TARGET))
        searchBarMode = intent.getStringExtra(EXTRA_SEARCH_BAR_MODE) ?: SearchBarConfig.MODE_DESKTOP
        loadState()
        setupListeners()
        applyTheme()
        selectTab(Tab.SURFACE)
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun loadState() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        dockBgConfig = DockBackgroundConfig.load(this)
        when (target) {
            ColorTarget.DOCK -> {
                surfaceColor = dockBgConfig.color
                textColor = prefs.getInt("key_dock_label_color", Color.WHITE)
                textMinContrast = prefs.getInt("key_dock_text_min_contrast", 20).coerceIn(20, 99)
                adjustLowContrast = prefs.getBoolean("key_dock_low_contrast_adjust", true)
            }
            ColorTarget.HOME_SCREEN -> {
                val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.HOME_SCREEN)
                surfaceColor = style.surfaceColor
                textColor = prefs.getInt("key_label_color", style.textColor)
                textMinContrast = style.textMinContrast.coerceIn(20, 99)
                adjustLowContrast = prefs.getBoolean("key_home_low_contrast_adjust", true)
            }
            ColorTarget.APP_DRAWER -> {
                val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER)
                surfaceColor = prefs.getInt("key_drawer_background_color", style.surfaceColor)
                textColor = prefs.getInt("key_drawer_label_color", style.textColor)
                accentColor = style.accentColor
                hasCustomDrawerAccent = style.hasCustomAccent
                textMinContrast = style.textMinContrast.coerceIn(20, 99)
                accentMinContrast = style.accentMinContrast.coerceIn(20, 99)
                drawerTransparencyPercent = prefs.getInt("key_drawer_background_alpha", 0).coerceIn(0, 100)
                adjustLowContrast = prefs.getBoolean("key_drawer_low_contrast_adjust", true)
                binding.dockPreviewBar.visibility = View.GONE
                binding.drawerPreviewContainer.visibility = View.VISIBLE
                binding.viewDrawerPreviewOverlay.visibility = View.VISIBLE
                binding.tabAccent.visibility = View.VISIBLE
            }
            ColorTarget.FOLDERS -> {
                val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.FOLDERS)
                surfaceColor = prefs.getInt(FolderSettingsActivity.KEY_FOLDER_WINDOW_BG_COLOR, style.surfaceColor)
                textColor = prefs.getInt(FolderSettingsActivity.KEY_FOLDER_WINDOW_TEXT_COLOR, style.textColor)
                textMinContrast = style.textMinContrast.coerceIn(20, 99)
                adjustLowContrast = prefs.getBoolean("key_folder_low_contrast_adjust", true)
            }
            ColorTarget.FOLDER_ICON -> {
                surfaceColor = prefs.getInt("key_folder_icon_bg_color", 0xFFE0E0E0.toInt())
                folderIconTransparencyPercent = prefs.getInt("key_folder_icon_bg_alpha", 20).coerceIn(0, 100)
                binding.dockPreviewBar.visibility = View.GONE
                binding.folderIconPreviewContainer.visibility = View.VISIBLE
                binding.tabText.visibility = View.GONE
                binding.tabAccent.visibility = View.GONE
                loadFolderIconSampleDrawables()
            }
            ColorTarget.SEARCH_BAR -> {
                val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                val cfg = SearchBarConfig.load(searchPrefs, searchBarMode)
                searchBarConfig = cfg
                surfaceColor = cfg.surfaceColor
                textColor = cfg.textColor
                accentColor = cfg.accentColor
                textMinContrast = cfg.textMinContrast.coerceIn(20, 99)
                accentMinContrast = cfg.accentMinContrast.coerceIn(20, 99)
                adjustLowContrast = prefs.getBoolean("key_search_bar_low_contrast_adjust", true)
                binding.dockPreviewBar.visibility = View.GONE
                binding.searchBarPreviewPill.visibility = View.VISIBLE
                binding.tabAccent.visibility = View.VISIBLE
            }
            ColorTarget.POPUP_MENU -> {
                val lfPrefs = getSharedPreferences(PopupMenuSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                surfaceColor = lfPrefs.getInt(
                    PopupMenuSettingsActivity.KEY_POPUP_COLOR,
                    PopupMenuSettingsActivity.DEFAULT_POPUP_COLOR
                )
                textColor = lfPrefs.getInt(PopupMenuSettingsActivity.KEY_POPUP_TEXT_COLOR, Color.WHITE)
                popupTransparencyPercent = lfPrefs.getInt(PopupMenuSettingsActivity.KEY_POPUP_TRANSPARENCY, 0).coerceIn(0, 100)
                textMinContrast = lfPrefs.getInt("key_popup_text_min_contrast", 20).coerceIn(20, 99)
                adjustLowContrast = prefs.getBoolean("key_popup_low_contrast_adjust", true)
                binding.tvHeaderTitle.text = getString(R.string.popup_menu_header_title)
                binding.dockPreviewBar.visibility = View.GONE
                binding.popupMenuPreviewBubble.visibility = View.VISIBLE
                binding.tabAccent.visibility = View.GONE
            }
            ColorTarget.FEED_PAGE -> {
                val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI)
                surfaceColor = style.surfaceColor
                textColor = style.textColor
                accentColor = style.accentColor
                textMinContrast = style.textMinContrast.coerceIn(20, 99)
                accentMinContrast = style.accentMinContrast.coerceIn(20, 99)
                feedTransparencyPercent = prefs.getInt("key_feed_bg_transparency", 0).coerceIn(0, 100)
                adjustLowContrast = prefs.getBoolean("key_feed_low_contrast_adjust", true)
                binding.tvHeaderTitle.text = "LauncherAI Now"
                binding.cardDockPreviewContainer.visibility = View.GONE
                binding.tabAccent.visibility = View.VISIBLE
            }
            ColorTarget.LAUNCHER_SETTINGS -> {
                val style = SurfaceStyleConfig.loadSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS)
                surfaceColor = style.surfaceColor
                textColor = style.textColor
                accentColor = style.accentColor
                textMinContrast = style.textMinContrast.coerceIn(20, 99)
                accentMinContrast = style.accentMinContrast.coerceIn(20, 99)
                launcherSettingsTransparencyPercent = prefs.getInt("key_ls_bg_transparency", 0).coerceIn(0, 100)
                adjustLowContrast = prefs.getBoolean("key_ls_low_contrast_adjust", true)
                binding.tvHeaderTitle.text = "LauncherAI Settings"
                binding.cardDockPreviewContainer.visibility = View.GONE
                binding.tabAccent.visibility = View.VISIBLE
            }
        }
    }

    private fun currentColor(): Int = when (activeTab) {
        Tab.SURFACE -> surfaceColor
        Tab.TEXT -> textColor
        Tab.ACCENT -> accentColor
    }

    private fun applyColor(color: Int, syncSliders: Boolean = true) {
        val opaque = color or 0xFF000000.toInt()
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        if (activeTab == Tab.SURFACE) {
            surfaceColor = opaque
            when (target) {
                ColorTarget.DOCK -> {
                    dockBgConfig = dockBgConfig.copy(color = opaque)
                    dockBgConfig.save(this)
                }
                ColorTarget.HOME_SCREEN ->
                    SurfaceStyleConfig.saveSurfaceColor(this, SurfaceStyleConfig.SurfaceId.HOME_SCREEN, opaque)
                ColorTarget.APP_DRAWER ->
                    SurfaceStyleConfig.saveSurfaceColor(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER, opaque)
                ColorTarget.FOLDERS ->
                    SurfaceStyleConfig.saveSurfaceColor(this, SurfaceStyleConfig.SurfaceId.FOLDERS, opaque)
                ColorTarget.FOLDER_ICON ->
                    prefs.edit().putInt("key_folder_icon_bg_color", opaque).apply()
                ColorTarget.SEARCH_BAR -> {
                    val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                    val updated = (searchBarConfig ?: SearchBarConfig.load(searchPrefs, searchBarMode)).copy(surfaceColor = opaque)
                    searchBarConfig = updated
                    SearchBarConfig.save(searchPrefs, updated)
                }
                ColorTarget.POPUP_MENU -> {
                    getSharedPreferences(PopupMenuSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                        .edit().putInt(PopupMenuSettingsActivity.KEY_POPUP_COLOR, opaque).apply()
                }
                ColorTarget.FEED_PAGE ->
                    SurfaceStyleConfig.saveSurfaceColor(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI, opaque)
                ColorTarget.LAUNCHER_SETTINGS ->
                    SurfaceStyleConfig.saveSurfaceColor(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS, opaque)
            }
        } else if (activeTab == Tab.ACCENT) {
            accentColor = opaque
            if (target == ColorTarget.SEARCH_BAR) {
                val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                val updated = (searchBarConfig ?: SearchBarConfig.load(searchPrefs, searchBarMode)).copy(accentColor = opaque)
                searchBarConfig = updated
                SearchBarConfig.save(searchPrefs, updated)
            } else if (target == ColorTarget.APP_DRAWER) {
                hasCustomDrawerAccent = true
                SurfaceStyleConfig.saveAccentColor(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER, opaque)
            } else if (target == ColorTarget.FEED_PAGE) {
                SurfaceStyleConfig.saveAccentColor(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI, opaque)
            } else if (target == ColorTarget.LAUNCHER_SETTINGS) {
                SurfaceStyleConfig.saveAccentColor(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS, opaque)
            }
        } else {
            textColor = opaque
            when (target) {
                ColorTarget.DOCK -> prefs.edit().putInt("key_dock_label_color", opaque).apply()
                ColorTarget.HOME_SCREEN ->
                    SurfaceStyleConfig.saveTextColor(this, SurfaceStyleConfig.SurfaceId.HOME_SCREEN, opaque)
                ColorTarget.APP_DRAWER ->
                    SurfaceStyleConfig.saveTextColor(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER, opaque)
                ColorTarget.FOLDERS ->
                    SurfaceStyleConfig.saveTextColor(this, SurfaceStyleConfig.SurfaceId.FOLDERS, opaque)
                ColorTarget.FOLDER_ICON -> Unit
                ColorTarget.SEARCH_BAR -> {
                    val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                    val updated = (searchBarConfig ?: SearchBarConfig.load(searchPrefs, searchBarMode)).copy(textColor = opaque)
                    searchBarConfig = updated
                    SearchBarConfig.save(searchPrefs, updated)
                }
                ColorTarget.POPUP_MENU -> {
                    getSharedPreferences(PopupMenuSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                        .edit().putInt(PopupMenuSettingsActivity.KEY_POPUP_TEXT_COLOR, opaque).apply()
                }
                ColorTarget.FEED_PAGE ->
                    SurfaceStyleConfig.saveTextColor(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI, opaque)
                ColorTarget.LAUNCHER_SETTINGS ->
                    SurfaceStyleConfig.saveTextColor(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS, opaque)
            }
        }
        updatePreview()
        if (activeTab == Tab.SURFACE) {
            refreshPalettes()
        } else if (usesFullContrastPalette()) {
            refreshAccentPalettes()
            refreshLowContrastPreviewStrips()
        } else {
            refreshTextContrastSwatches()
            refreshLowContrastPreviewStrips()
        }
        if (syncSliders) {
            syncCustomSlidersFromColor(opaque)
        } else {
            updateCustomSliderTrackColors(opaque)
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            InterManager.updateCount()
            finish() }
        binding.tvCustomColorHex.setOnClickListener { showHexColorDialog() }
        binding.tabSurface.setOnClickListener { selectTab(Tab.SURFACE) }
        binding.tabText.setOnClickListener { selectTab(Tab.TEXT) }
        binding.tabAccent.setOnClickListener { selectTab(Tab.ACCENT) }

        binding.btnTransparencyMinus.setOnClickListener {
            val cur = when (target) {
                ColorTarget.SEARCH_BAR -> searchBarConfig?.transparencyPercent ?: 0
                ColorTarget.APP_DRAWER -> drawerTransparencyPercent
                ColorTarget.FOLDER_ICON -> folderIconTransparencyPercent
                ColorTarget.POPUP_MENU -> popupTransparencyPercent
                else -> dockBgConfig.transparencyPercent
            }
            val next = (cur - 5).coerceAtLeast(0)
            binding.sbTransparency.progress = next
            saveTransparency(next)
        }
        binding.btnTransparencyPlus.setOnClickListener {
            val cur = when (target) {
                ColorTarget.SEARCH_BAR -> searchBarConfig?.transparencyPercent ?: 0
                ColorTarget.APP_DRAWER -> drawerTransparencyPercent
                ColorTarget.FOLDER_ICON -> folderIconTransparencyPercent
                ColorTarget.POPUP_MENU -> popupTransparencyPercent
                else -> dockBgConfig.transparencyPercent
            }
            val next = (cur + 5).coerceAtMost(100)
            binding.sbTransparency.progress = next
            saveTransparency(next)
        }
        binding.sbTransparency.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) saveTransparency(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnMinContrastMinus.setOnClickListener {
            val cur = if (activeTab == Tab.ACCENT) accentMinContrast else textMinContrast
            val next = (cur - 5).coerceIn(20, 99)
            saveMinContrast(next)
        }
        binding.btnMinContrastPlus.setOnClickListener {
            val cur = if (activeTab == Tab.ACCENT) accentMinContrast else textMinContrast
            val next = (cur + 5).coerceIn(20, 99)
            saveMinContrast(next)
        }
        binding.sbMinContrast.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    saveMinContrast((progress + 20).coerceIn(20, 99))
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.tvLowContrastMode.setOnClickListener { anchor ->
            val options = arrayOf(
                getString(R.string.color_low_contrast_adjust),
                getString(R.string.color_low_contrast_ignore)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, anchor, options) { chosen ->
                adjustLowContrast = chosen == getString(R.string.color_low_contrast_adjust)
                binding.tvLowContrastMode.text = chosen
                saveLowContrastMode()
                refreshLowContrastPreviewStrips()
                updatePreview()
            }
        }

        bindHsvControl(
            seekBar = binding.sbHue,
            btnMinus = binding.btnHueMinus,
            btnPlus = binding.btnHuePlus,
            maxVal = 360,
            step = 10,
            onValueChanged = { v ->
                currentHsv[0] = v.toFloat()
                binding.tvHueValue.text = "${v}°"
                applyColor(Color.HSVToColor(currentHsv), syncSliders = false)
            }
        )
        bindHsvControl(
            seekBar = binding.sbSaturation,
            btnMinus = binding.btnSaturationMinus,
            btnPlus = binding.btnSaturationPlus,
            maxVal = 100,
            step = 5,
            onValueChanged = { v ->
                currentHsv[1] = v / 100f
                binding.tvSaturationValue.text = "$v%"
                applyColor(Color.HSVToColor(currentHsv), syncSliders = false)
            }
        )
        bindHsvControl(
            seekBar = binding.sbBrightness,
            btnMinus = binding.btnBrightnessMinus,
            btnPlus = binding.btnBrightnessPlus,
            maxVal = 100,
            step = 5,
            onValueChanged = { v ->
                currentHsv[2] = v / 100f
                binding.tvBrightnessValue.text = "$v%"
                applyColor(Color.HSVToColor(currentHsv), syncSliders = false)
            }
        )
    }

    private fun showHexColorDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_hex_color, null)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density

        val card = dialogView.findViewById<LinearLayout>(R.id.cardHexDialog)
        val title = dialogView.findViewById<TextView>(R.id.tvHexDialogTitle)
        val stepper = dialogView.findViewById<View>(R.id.layoutHexStepper)
        val btnMinus = dialogView.findViewById<android.widget.ImageButton>(R.id.btnHexMinus)
        val etHex = dialogView.findViewById<android.widget.EditText>(R.id.etHexValue)
        val btnPlus = dialogView.findViewById<android.widget.ImageButton>(R.id.btnHexPlus)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnHexCancel)
        val btnOk = dialogView.findViewById<TextView>(R.id.btnHexOk)

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(if (resolved.isDefaultDark) Color.parseColor("#1B1E27") else resolved.cardFill)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }
        stepper.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(Color.TRANSPARENT)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }
        val cancelFill = if (resolved.isDefaultDark) {
            Color.parseColor("#173C49")
        } else {
            ColorUtils.setAlphaComponent(resolved.accent, 36)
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
        etHex.setTextColor(resolved.textPrimary)
        btnCancel.setTextColor(resolved.textPrimary)
        btnOk.setTextColor(if (ColorUtils.calculateLuminance(resolved.accent) > 0.5) Color.BLACK else Color.WHITE)
        val stepperIconTint = ColorUtils.setAlphaComponent(resolved.textPrimary, 128)
        btnMinus.setColorFilter(stepperIconTint)
        btnPlus.setColorFilter(stepperIconTint)

        fun parseHexOrCurrent(): Int {
            val raw = etHex.text.toString().trim().removePrefix("#")
            return if (raw.length == 6) {
                try {
                    Color.parseColor("#$raw")
                } catch (_: IllegalArgumentException) {
                    currentColor()
                }
            } else {
                currentColor()
            }
        }

        fun stepHexShade(delta: Int) {
            val base = parseHexOrCurrent()
            val r = (Color.red(base) + delta).coerceIn(0, 255)
            val g = (Color.green(base) + delta).coerceIn(0, 255)
            val b = (Color.blue(base) + delta).coerceIn(0, 255)
            val next = Color.rgb(r, g, b)
            val hexStr = String.format("%06x", 0xFFFFFF and next)
            etHex.setText(hexStr)
            etHex.setSelection(hexStr.length)
        }

        val initialHex = String.format("%06x", 0xFFFFFF and currentColor())
        etHex.setText(initialHex)
        etHex.setSelection(initialHex.length)

        btnMinus.setOnClickListener { stepHexShade(-1) }
        btnPlus.setOnClickListener { stepHexShade(1) }

        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnOk.setOnClickListener {
            val raw = etHex.text.toString().trim().removePrefix("#")
            if (raw.length == 6 || raw.length == 8) {
                try {
                    val parsed = Color.parseColor("#$raw")
                    applyColor(parsed, syncSliders = true)
                    dialog.dismiss()
                } catch (_: IllegalArgumentException) {
                    etHex.error = "Invalid hex"
                }
            } else {
                etHex.error = "Enter 6 hex digits"
            }
        }

        dialog.show()
        dialog.window?.let { w ->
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
    }

    private fun saveMinContrast(delta: Int) {
        if (activeTab == Tab.ACCENT) {
            accentMinContrast = delta
        } else {
            textMinContrast = delta
        }
        binding.sbMinContrast.progress = (delta - 20).coerceIn(0, 79)
        binding.tvMinContrastValue.text = "${delta}Δ"
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        when (target) {
            ColorTarget.DOCK -> prefs.edit().putInt("key_dock_text_min_contrast", delta).apply()
            ColorTarget.HOME_SCREEN ->
                SurfaceStyleConfig.saveTextMinContrast(this, SurfaceStyleConfig.SurfaceId.HOME_SCREEN, delta)
            ColorTarget.APP_DRAWER -> {
                if (activeTab == Tab.ACCENT) {
                    SurfaceStyleConfig.saveAccentMinContrast(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER, delta)
                } else {
                    SurfaceStyleConfig.saveTextMinContrast(this, SurfaceStyleConfig.SurfaceId.APP_DRAWER, delta)
                }
            }
            ColorTarget.FOLDERS ->
                SurfaceStyleConfig.saveTextMinContrast(this, SurfaceStyleConfig.SurfaceId.FOLDERS, delta)
            ColorTarget.FOLDER_ICON -> Unit
            ColorTarget.SEARCH_BAR -> {
                val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                val cfg = searchBarConfig ?: SearchBarConfig.load(searchPrefs, searchBarMode)
                val updated = if (activeTab == Tab.ACCENT) {
                    accentMinContrast = delta
                    cfg.copy(accentMinContrast = delta.coerceIn(20, 50))
                } else {
                    cfg.copy(textMinContrast = delta.coerceIn(20, 50))
                }
                searchBarConfig = updated
                SearchBarConfig.save(searchPrefs, updated)
            }
            ColorTarget.POPUP_MENU -> {
                getSharedPreferences(PopupMenuSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit().putInt("key_popup_text_min_contrast", delta).apply()
            }
            ColorTarget.FEED_PAGE -> {
                if (activeTab == Tab.ACCENT) {
                    accentMinContrast = delta
                    SurfaceStyleConfig.saveAccentMinContrast(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI, delta)
                } else {
                    textMinContrast = delta
                    SurfaceStyleConfig.saveTextMinContrast(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_AI, delta)
                }
            }
            ColorTarget.LAUNCHER_SETTINGS -> {
                if (activeTab == Tab.ACCENT) {
                    accentMinContrast = delta
                    SurfaceStyleConfig.saveAccentMinContrast(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS, delta)
                } else {
                    textMinContrast = delta
                    SurfaceStyleConfig.saveTextMinContrast(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS, delta)
                }
            }
        }
        if (usesFullContrastPalette()) {
            refreshAccentPalettes()
        } else {
            refreshTextContrastSwatches()
        }
        refreshLowContrastPreviewStrips()
        updatePreview()
    }

    private fun saveLowContrastMode() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val key = when (target) {
            ColorTarget.DOCK -> "key_dock_low_contrast_adjust"
            ColorTarget.HOME_SCREEN -> "key_home_low_contrast_adjust"
            ColorTarget.APP_DRAWER -> "key_drawer_low_contrast_adjust"
            ColorTarget.FOLDERS -> "key_folder_low_contrast_adjust"
            ColorTarget.FOLDER_ICON -> "key_folder_icon_low_contrast_adjust"
            ColorTarget.SEARCH_BAR -> "key_search_bar_low_contrast_adjust"
            ColorTarget.POPUP_MENU -> "key_popup_low_contrast_adjust"
            ColorTarget.FEED_PAGE -> "key_feed_low_contrast_adjust"
            ColorTarget.LAUNCHER_SETTINGS -> "key_ls_low_contrast_adjust"
        }
        prefs.edit().putBoolean(key, adjustLowContrast).apply()
    }

    private fun bindHsvControl(
        seekBar: SeekBar,
        btnMinus: ImageView,
        btnPlus: ImageView,
        maxVal: Int,
        step: Int,
        onValueChanged: (Int) -> Unit
    ) {
        btnMinus.setOnClickListener {
            val next = (seekBar.progress - step).coerceAtLeast(0)
            seekBar.progress = next
            onValueChanged(next)
        }
        btnPlus.setOnClickListener {
            val next = (seekBar.progress + step).coerceAtMost(maxVal)
            seekBar.progress = next
            onValueChanged(next)
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && !updatingSlidersProgrammatically) {
                    onValueChanged(progress)
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    private fun saveTransparency(percent: Int) {
        when (target) {
            ColorTarget.SEARCH_BAR -> {
                val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                val updated = (searchBarConfig ?: SearchBarConfig.load(searchPrefs, searchBarMode))
                    .copy(transparencyPercent = percent)
                searchBarConfig = updated
                SearchBarConfig.save(searchPrefs, updated)
            }
            ColorTarget.APP_DRAWER -> {
                drawerTransparencyPercent = percent.coerceIn(0, 100)
                getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("key_drawer_background_alpha", drawerTransparencyPercent)
                    .apply()
            }
            ColorTarget.FOLDER_ICON -> {
                folderIconTransparencyPercent = percent.coerceIn(0, 100)
                getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("key_folder_icon_bg_alpha", folderIconTransparencyPercent)
                    .apply()
            }
            ColorTarget.POPUP_MENU -> {
                popupTransparencyPercent = percent.coerceIn(0, 100)
                getSharedPreferences(PopupMenuSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putInt(PopupMenuSettingsActivity.KEY_POPUP_TRANSPARENCY, popupTransparencyPercent)
                    .apply()
            }
            ColorTarget.FEED_PAGE -> {
                feedTransparencyPercent = percent.coerceIn(0, 100)
                getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("key_feed_bg_transparency", feedTransparencyPercent)
                    .apply()
            }
            ColorTarget.LAUNCHER_SETTINGS -> {
                launcherSettingsTransparencyPercent = percent.coerceIn(0, 100)
                getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("key_ls_bg_transparency", launcherSettingsTransparencyPercent)
                    .apply()
            }
            else -> {
                dockBgConfig = dockBgConfig.copy(transparencyPercent = percent)
                dockBgConfig.save(this)
            }
        }
        binding.tvTransparencyValue.text = "$percent%"
        updatePreview()
    }

    private fun selectTab(tab: Tab) {
        activeTab = tab
        val isSurface = tab == Tab.SURFACE
        binding.cardColorPicker.visibility = if (isSurface) View.VISIBLE else View.GONE
        binding.cardTextContrast.visibility = if (!isSurface) View.VISIBLE else View.GONE
        binding.layoutLowContrastSection.visibility = if (!isSurface) View.VISIBLE else View.GONE
        binding.cardCustomColor.setPadding(
            binding.cardCustomColor.paddingStart,
            binding.cardCustomColor.paddingTop,
            binding.cardCustomColor.paddingEnd,
            if (isSurface) {
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)
            } else {
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp)
            }
        )

        val currentTransparency = when (target) {
            ColorTarget.SEARCH_BAR -> searchBarConfig?.transparencyPercent ?: 0
            ColorTarget.APP_DRAWER -> drawerTransparencyPercent
            ColorTarget.FOLDER_ICON -> folderIconTransparencyPercent
            ColorTarget.POPUP_MENU -> popupTransparencyPercent
            ColorTarget.FEED_PAGE -> feedTransparencyPercent
            ColorTarget.LAUNCHER_SETTINGS -> launcherSettingsTransparencyPercent
            else -> dockBgConfig.transparencyPercent
        }
        binding.layoutTransparencySection.visibility =
            if (isSurface && (target == ColorTarget.DOCK || target == ColorTarget.SEARCH_BAR || target == ColorTarget.APP_DRAWER || target == ColorTarget.FOLDER_ICON || target == ColorTarget.POPUP_MENU || target == ColorTarget.FEED_PAGE || target == ColorTarget.LAUNCHER_SETTINGS)) {
                View.VISIBLE
            } else {
                View.GONE
            }
        binding.sbTransparency.progress = currentTransparency
        binding.tvTransparencyValue.text = "${currentTransparency}%"

        val activeMinContrast = if (tab == Tab.ACCENT && (target == ColorTarget.SEARCH_BAR || target == ColorTarget.APP_DRAWER || target == ColorTarget.FEED_PAGE || target == ColorTarget.LAUNCHER_SETTINGS)) {
            accentMinContrast
        } else {
            textMinContrast
        }
        binding.sbMinContrast.progress = (activeMinContrast - 20).coerceIn(0, 79)
        binding.tvMinContrastValue.text = "${activeMinContrast}Δ"
        binding.tvLowContrastMode.text = getString(
            if (adjustLowContrast) R.string.color_low_contrast_adjust else R.string.color_low_contrast_ignore
        )

        val showFullPalette = usesFullContrastPalette()
        binding.tvTextContrastNotice.visibility = if (tab == Tab.TEXT && !showFullPalette) View.VISIBLE else View.GONE
        binding.layoutTextContrastSwatches.visibility = if (tab == Tab.TEXT && !showFullPalette) View.VISIBLE else View.GONE
        binding.accentPalettesContainer.visibility = if (showFullPalette) View.VISIBLE else View.GONE

        updateTabVisuals()
        if (isSurface) {
            refreshPalettes()
        } else if (showFullPalette) {
            refreshAccentPalettes()
            refreshLowContrastPreviewStrips()
        } else {
            refreshTextContrastSwatches()
            refreshLowContrastPreviewStrips()
        }
        syncCustomSlidersFromColor(currentColor())
        updatePreview()
    }

    private fun updateTabVisuals() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val activeColor = if (resolved.isLight) resolved.accent else resolved.textPrimary
        val inactiveColor = if (resolved.isDefaultDark) Color.parseColor("#847F95") else resolved.textSecondary
        val activeFill = if (resolved.isDefaultDark) {
            Color.argb(15, 255, 255, 255)
        } else {
            ColorUtils.setAlphaComponent(resolved.accent, 22)
        }

        fun makeActiveTabBg(): LayerDrawable {
            val fill = GradientDrawable().apply { setColor(activeFill) }
            val topLine = GradientDrawable().apply {
                setColor(activeColor)
                setSize(-1, (2f * density).toInt().coerceAtLeast(2))
            }
            return LayerDrawable(arrayOf(fill, topLine)).apply {
                setLayerGravity(1, Gravity.TOP)
            }
        }

        val isSurface = activeTab == Tab.SURFACE
        val isText = activeTab == Tab.TEXT
        val isAccent = activeTab == Tab.ACCENT

        binding.tabSurface.background = if (isSurface) makeActiveTabBg() else null
        binding.ivTabSurface.setColorFilter(if (isSurface) activeColor else inactiveColor)
        binding.tvTabSurface.setTextColor(if (isSurface) activeColor else inactiveColor)

        binding.tabText.background = if (isText) makeActiveTabBg() else null
        binding.ivTabText.setColorFilter(if (isText) activeColor else inactiveColor)
        binding.tvTabText.setTextColor(if (isText) activeColor else inactiveColor)

        binding.tabAccent.background = if (isAccent) makeActiveTabBg() else null
        binding.ivTabAccent.setColorFilter(if (isAccent) activeColor else inactiveColor)
        binding.tvTabAccent.setTextColor(if (isAccent) activeColor else inactiveColor)
    }

    private fun refreshPalettes() {
        val paletteType = SurfaceStyleConfig.getPaletteType(this)
        binding.tvActivePaletteLabel.text = when (paletteType) {
            SurfaceStyleConfig.PaletteType.SYSTEM -> getString(R.string.color_system_palette)
            SurfaceStyleConfig.PaletteType.WALLPAPER -> getString(R.string.color_wallpaper_palette)
            SurfaceStyleConfig.PaletteType.CUSTOM -> getString(R.string.color_custom_palette)
        }
        val activeColors = if (paletteType == SurfaceStyleConfig.PaletteType.SYSTEM) {
            FIGMA_SYSTEM_PALETTE
        } else {
            SurfaceStyleConfig.getActivePaletteColors(this)
        }
        val selected = currentColor()
        populateCircleGrid(binding.gridActivePalette, activeColors, selected)
        populateCircleGrid(binding.gridFixedColors, FIGMA_FIXED_COLORS, selected)
    }

    private fun refreshTextContrastSwatches() {
        val container = binding.layoutTextContrastSwatches
        container.removeAllViews()
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val boxSize = (40 * density).toInt()
        val poppinsMedium = ResourcesCompat.getFont(this, R.font.poppins_medium)
        val selectedNoAlpha = textColor or 0xFF000000.toInt()
        val swatchColors = intArrayOf(
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#000000"),
            Color.parseColor("#D4BBFF"),
            Color.parseColor("#BD98FF"),
            Color.parseColor("#A379F5")
        )
        val labels = arrayOf("50Δ", "50Δ", "40Δ", "30Δ", "20Δ")

        swatchColors.forEachIndexed { idx, color ->
            val isSelected = color == selectedNoAlpha
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { applyColor(color) }
            }

            val boxFrame = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(boxSize, boxSize)
                background = GradientDrawable().apply {
                    cornerRadius = 6f * density
                    setColor(color)
                    setStroke(
                        ((if (isSelected) 1.6f else 1f) * density).toInt(),
                        if (isSelected) resolved.accent else Color.parseColor("#737373")
                    )
                }
            }
            if (isSelected) {
                val check = ImageView(this).apply {
                    layoutParams = FrameLayout.LayoutParams((16 * density).toInt(), (16 * density).toInt(), Gravity.CENTER)
                    setImageResource(R.drawable.ic_check)
                    setColorFilter(if (ColorUtils.calculateLuminance(color) > 0.5) Color.BLACK else Color.WHITE)
                }
                boxFrame.addView(check)
            }

            val tvDelta = TextView(this).apply {
                text = labels[idx]
                textSize = 12f
                typeface = poppinsMedium
                gravity = Gravity.CENTER
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (4 * density).toInt() }
            }

            col.addView(boxFrame)
            col.addView(tvDelta)
            container.addView(col)
        }
    }

    private fun usesFullContrastPalette(): Boolean =
        activeTab == Tab.ACCENT || (activeTab == Tab.TEXT && target == ColorTarget.POPUP_MENU)

    private fun refreshAccentPalettes() {
        val selected = currentColor()
        populateRoundedSquareGrid(
            binding.gridAccentPalette,
            FIGMA_ACCENT_PALETTE,
            FIGMA_ACCENT_PALETTE_LABELS,
            selected
        )
        populateRoundedSquareGrid(
            binding.gridAccentFixedColors,
            FIGMA_ACCENT_FIXED,
            FIGMA_ACCENT_FIXED_LABELS,
            selected
        )
    }

    private fun populateRoundedSquareGrid(
        grid: GridLayout,
        colors: IntArray,
        labels: Array<String>,
        selectedColor: Int
    ) {
        grid.removeAllViews()
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val boxSize = (40 * density).toInt()
        val pad = (4 * density).toInt()
        val poppinsMedium = ResourcesCompat.getFont(this, R.font.poppins_medium)
        val selectedNoAlpha = selectedColor or 0xFF000000.toInt()

        colors.forEachIndexed { idx, rawColor ->
            val color = rawColor or 0xFF000000.toInt()
            val isSelected = color == selectedNoAlpha

            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setPadding(pad, pad, pad, pad)
                setOnClickListener { applyColor(color) }
            }

            val boxFrame = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(boxSize, boxSize)
                background = GradientDrawable().apply {
                    cornerRadius = 6f * density
                    setColor(color)
                    setStroke(
                        ((if (isSelected) 1.6f else 1f) * density).toInt(),
                        if (isSelected) resolved.accent else Color.parseColor("#737373")
                    )
                }
            }
            if (isSelected) {
                val check = ImageView(this).apply {
                    layoutParams = FrameLayout.LayoutParams((16 * density).toInt(), (16 * density).toInt(), Gravity.CENTER)
                    setImageResource(R.drawable.ic_check)
                    setColorFilter(if (ColorUtils.calculateLuminance(color) > 0.5) Color.BLACK else Color.WHITE)
                }
                boxFrame.addView(check)
            }

            val tvDelta = TextView(this).apply {
                text = labels.getOrElse(idx) { "20Δ" }
                textSize = 11f
                typeface = poppinsMedium
                gravity = Gravity.CENTER
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (3 * density).toInt() }
            }

            col.addView(boxFrame)
            col.addView(tvDelta)
            grid.addView(col)
        }
    }

    private fun refreshLowContrastPreviewStrips() {
        val container = binding.layoutLowContrastPreview
        container.removeAllViews()
        val poppinsSemiBold = ResourcesCompat.getFont(this, R.font.poppins_semi_bold)
        val stripBgs = intArrayOf(
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#B9B9B9"),
            Color.parseColor("#777777"),
            Color.parseColor("#3B3B3B"),
            Color.parseColor("#000000")
        )
        val stripLabels = arrayOf("100", "75", "50", "25", "0")
        val innerRadius = (
            resources.getDimension(com.intuit.sdp.R.dimen._12sdp) -
                resources.getDimension(com.intuit.sdp.R.dimen._1sdp)
            ).coerceAtLeast(0f)

        val density = resources.displayMetrics.density
        val baseFgColor = if (activeTab == Tab.ACCENT) accentColor else textColor
        val minDelta = if (activeTab == Tab.ACCENT) accentMinContrast else textMinContrast

        stripBgs.forEachIndexed { idx, bgColor ->
            val previewTextColor = if (adjustLowContrast) {
                SearchBarConfig.resolveContrastColor(baseFgColor, bgColor, minDelta)
            } else {
                baseFgColor
            }
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                when (idx) {
                    0 -> background = GradientDrawable().apply {
                        setColor(bgColor)
                        cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, innerRadius, innerRadius)
                    }
                    stripBgs.lastIndex -> background = GradientDrawable().apply {
                        setColor(bgColor)
                        cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, innerRadius, innerRadius, 0f, 0f)
                    }
                    else -> setBackgroundColor(bgColor)
                }
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            }
            if (activeTab == Tab.ACCENT) {
                val sqSize = (21 * density).toInt()
                val sq = View(this).apply {
                    layoutParams = LinearLayout.LayoutParams(sqSize, sqSize)
                    background = GradientDrawable().apply {
                        cornerRadius = 3.15f * density
                        setColor(previewTextColor)
                        setStroke((0.84f * density).toInt().coerceAtLeast(1), Color.parseColor("#737373"))
                    }
                }
                val tvNum = TextView(this).apply {
                    text = stripLabels[idx]
                    textSize = 13f
                    typeface = poppinsSemiBold
                    gravity = Gravity.CENTER
                    setTextColor(previewTextColor)
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = (2 * density).toInt() }
                }
                cell.addView(sq)
                cell.addView(tvNum)
            } else {
                val tvA = TextView(this).apply {
                    text = "A\n${stripLabels[idx]}"
                    textSize = 14f
                    typeface = poppinsSemiBold
                    gravity = Gravity.CENTER
                    setTextColor(previewTextColor)
                }
                cell.addView(tvA)
            }
            container.addView(cell)
        }
    }

    private fun populateCircleGrid(grid: GridLayout, colors: IntArray, selectedColor: Int) {
        grid.removeAllViews()
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = (4 * density).toInt()
        val circleSize = (38 * density).toInt()
        val selectedNoAlpha = selectedColor or 0xFF000000.toInt()

        for (rawColor in colors) {
            val color = rawColor or 0xFF000000.toInt()
            val isSelected = color == selectedNoAlpha

            val cell = FrameLayout(this).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setPadding(pad, pad, pad, pad)
            }

            val swatch = View(this).apply {
                layoutParams = FrameLayout.LayoutParams(circleSize, circleSize, Gravity.CENTER)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (isSelected) {
                        setStroke((2.5f * density).toInt(), resolved.accent)
                    } else {
                        setStroke((1f * density).toInt(), 0x33FFFFFF)
                    }
                }
            }
            cell.addView(swatch)

            if (isSelected) {
                val check = ImageView(this).apply {
                    layoutParams = FrameLayout.LayoutParams((18 * density).toInt(), (18 * density).toInt(), Gravity.CENTER)
                    setImageResource(R.drawable.ic_check)
                    setColorFilter(if (ColorUtils.calculateLuminance(color) > 0.5) Color.BLACK else Color.WHITE)
                }
                cell.addView(check)
            }

            cell.setOnClickListener { applyColor(color) }
            grid.addView(cell)
        }
    }

    private fun syncCustomSlidersFromColor(color: Int) {
        updatingSlidersProgrammatically = true
        Color.colorToHSV(color, currentHsv)
        val h = currentHsv[0].roundToInt().coerceIn(0, 360)
        val s = (currentHsv[1] * 100f).roundToInt().coerceIn(0, 100)
        val v = (currentHsv[2] * 100f).roundToInt().coerceIn(0, 100)

        binding.sbHue.progress = h
        binding.sbSaturation.progress = s
        binding.sbBrightness.progress = v
        binding.tvHueValue.text = "${h}°"
        binding.tvSaturationValue.text = "$s%"
        binding.tvBrightnessValue.text = "$v%"
        updateCustomSliderTrackColors(color)
        updatingSlidersProgrammatically = false
    }

    private fun updateCustomSliderTrackColors(color: Int) {
        binding.tvCustomColorHex.text = String.format("#%06x", 0xFFFFFF and color)
        val density = resources.displayMetrics.density
        val trackHeight = (6f * density).toInt().coerceAtLeast(2)
        val radius = 3f * density

        fun makeTrack(colors: IntArray): LayerDrawable {
            val grad = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors).apply {
                cornerRadius = radius
                setSize(-1, trackHeight)
            }
            return LayerDrawable(arrayOf(grad)).apply {
                setId(0, android.R.id.background)
                setLayerGravity(0, Gravity.CENTER_VERTICAL)
            }
        }

        val hueColors = intArrayOf(
            Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
        )
        binding.sbHue.progressDrawable = makeTrack(hueColors)

        val satStart = Color.HSVToColor(floatArrayOf(currentHsv[0], 0f, currentHsv[2].coerceAtLeast(0.25f)))
        val satEnd = Color.HSVToColor(floatArrayOf(currentHsv[0], 1f, currentHsv[2].coerceAtLeast(0.25f)))
        binding.sbSaturation.progressDrawable = makeTrack(intArrayOf(satStart, satEnd))

        val valEnd = Color.HSVToColor(floatArrayOf(currentHsv[0], currentHsv[1], 1f))
        binding.sbBrightness.progressDrawable = makeTrack(intArrayOf(Color.BLACK, valEnd))

        binding.sbMinContrast.progressDrawable = makeTrack(
            intArrayOf(Color.parseColor("#B3B3B3"), Color.WHITE)
        )
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val surface = resolved.surface
        val textPrimary = resolved.textPrimary
        val textSecondary = resolved.textSecondary
        val accent = resolved.accent
        val isLight = resolved.isLight

        binding.root.setBackgroundColor(surface)
        binding.headerContainer.setBackgroundColor(surface)
        binding.btnBack.setColorFilter(textPrimary)
        binding.tvHeaderTitle.setTextColor(textPrimary)

        binding.cardColorPicker.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.cardTextContrast.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.cardCustomColor.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.dividerColorCard.setBackgroundColor(resolved.cardStroke)
        binding.dividerTextCard.setBackgroundColor(resolved.cardStroke)
        binding.dividerCustomColor.setBackgroundColor(resolved.cardStroke)

        binding.ivColorCardIcon.setColorFilter(textPrimary)
        binding.tvColorCardTitle.setTextColor(textPrimary)
        binding.tvActivePaletteLabel.setTextColor(textPrimary)
        binding.tvFixedColorsLabel.setTextColor(textPrimary)
        binding.tvTransparencyLabel.setTextColor(textPrimary)
        binding.tvTransparencyValue.setTextColor(textPrimary)

        binding.ivTextCardIcon.setColorFilter(textPrimary)
        binding.tvTextCardTitle.setTextColor(textPrimary)
        binding.tvTextContrastNotice.setTextColor(textSecondary)
        binding.tvMinContrastLabel.setTextColor(textPrimary)
        binding.tvMinContrastValue.setTextColor(textPrimary)

        binding.tvCustomColorTitle.setTextColor(textPrimary)
        binding.tvCustomColorHex.setTextColor(textSecondary)
        binding.tvHueLabel.setTextColor(textPrimary)
        binding.tvHueValue.setTextColor(textPrimary)
        binding.tvSaturationLabel.setTextColor(textPrimary)
        binding.tvSaturationValue.setTextColor(textPrimary)
        binding.tvBrightnessLabel.setTextColor(textPrimary)
        binding.tvBrightnessValue.setTextColor(textPrimary)
        binding.tvLowContrastLabel.setTextColor(textPrimary)
        binding.tvLowContrastMode.setTextColor(textPrimary)
        binding.tvLowContrastMode.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        TextViewCompat.setCompoundDrawableTintList(binding.tvLowContrastMode, ColorStateList.valueOf(textPrimary))

        val stepperTint = ColorUtils.setAlphaComponent(textPrimary, 128)
        listOf(
            binding.btnTransparencyMinus,
            binding.btnTransparencyPlus,
            binding.btnMinContrastMinus,
            binding.btnMinContrastPlus,
            binding.btnHueMinus,
            binding.btnHuePlus,
            binding.btnSaturationMinus,
            binding.btnSaturationPlus,
            binding.btnBrightnessMinus,
            binding.btnBrightnessPlus
        ).forEach { it.setColorFilter(stepperTint) }

        if (!resolved.isDefaultDark || resolved.hasCustomAccent) {
            binding.sbTransparency.progressTintList = ColorStateList.valueOf(accent)
            val thumbTint = ColorStateList.valueOf(if (isLight) accent else Color.WHITE)
            binding.sbTransparency.thumbTintList = thumbTint
        }

        binding.bottomTabBar.setBackgroundColor(if (resolved.isDefaultDark) Color.parseColor("#101624") else surface)
        updateTabVisuals()
    }

    private fun loadFolderIconSampleDrawables() {
        lifecycleScope.launch(Dispatchers.IO) {
            val apps = AppManager.getInstalledApps(this@DockColorActivity)
            val list = apps.take(9).mapNotNull { it.icon }
            val fallback = ContextCompat.getDrawable(this@DockColorActivity, R.mipmap.ic_launcher)
            val drawables = if (list.isNotEmpty()) list else if (fallback != null) List(9) { fallback } else emptyList()
            withContext(Dispatchers.Main) {
                folderIconSampleDrawables = drawables
                updatePreview()
            }
        }
    }

    private fun updatePreview() {
        if (target == ColorTarget.POPUP_MENU) {
            val lfPrefs = getSharedPreferences(PopupMenuSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
            val radiusDp = lfPrefs.getInt(
                PopupMenuSettingsActivity.KEY_POPUP_CORNER_RADIUS,
                PopupMenuSettingsActivity.DEFAULT_CORNER_RADIUS_DP
            )
            val density = resources.displayMetrics.density
            val alpha255 = (((100 - popupTransparencyPercent) * 255) / 100).coerceIn(0, 255)
            val resolved = SettingsCardStyleHelper.resolve(this)
            binding.popupMenuPreviewBubble.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = radiusDp * density
                setColor(ColorUtils.setAlphaComponent(surfaceColor, alpha255))
                setStroke((1 * density).toInt().coerceAtLeast(1), resolved.cardStroke)
            }
            val effectiveText = if (adjustLowContrast) {
                SearchBarConfig.resolveContrastColor(textColor, surfaceColor, textMinContrast)
            } else {
                textColor
            }
            listOf(
                binding.ivPopupPrevClose,
                binding.ivPopupPrevGrid,
                binding.ivPopupPrevInfo,
                binding.ivPopupPrevEdit
            ).forEach { it.setColorFilter(effectiveText) }
            return
        }
        if (target == ColorTarget.FOLDER_ICON) {
            val icons = if (folderIconSampleDrawables.isNotEmpty()) {
                folderIconSampleDrawables
            } else {
                val fallback = ContextCompat.getDrawable(this, R.mipmap.ic_launcher) ?: return
                List(9) { fallback }
            }
            val sizePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._56sdp)
            val drawable = FolderIconRenderer.renderFolderIconFromPrefs(
                context = this,
                childrenDrawables = icons,
                targetSizePx = sizePx
            )
            binding.ivFolderIconPreview.setImageDrawable(drawable)
            return
        }
        if (target == ColorTarget.SEARCH_BAR) {
            val cfg = searchBarConfig ?: return
            val density = resources.displayMetrics.density
            binding.searchBarPreviewPill.background = SearchBarConfig.buildBarBackground(cfg, density)
            binding.searchBarPreviewPill.elevation = if (cfg.hasShadow) 6f * density else 0f

            val logoRes = when (cfg.logoStyle) {
                SearchBarConfig.LOGO_CALENDAR_SEARCH -> R.drawable.ic_bar_logo_calendar_search
                SearchBarConfig.LOGO_MAGNIFIER -> R.drawable.ic_search
                SearchBarConfig.LOGO_GOOGLE_G -> R.drawable.ic_bar_logo_google_g
                else -> R.drawable.ic_bar_logo_nova_dots
            }
            val effectiveAccent = if (adjustLowContrast) {
                cfg.effectiveAccentColor()
            } else {
                cfg.accentColor
            }
            binding.ivSearchPreviewLogo.setImageResource(logoRes)
            binding.ivSearchPreviewLogo.setColorFilter(effectiveAccent)

            binding.tvSearchPreviewHint.text = if (searchBarMode == SearchBarConfig.MODE_NOVA_NOW) "Search apps" else ""
            binding.tvSearchPreviewHint.setTextColor(cfg.effectiveTextColor())

            binding.containerSearchPreviewActions.removeAllViews()
            if (searchBarMode != SearchBarConfig.MODE_NOVA_NOW) {
                val iconSize = (20 * density).toInt()
                val padEnd = (8 * density).toInt()
                for (action in cfg.orderedActions) {
                    if (!cfg.enabledActions.contains(action)) continue
                    if (action == SearchBarConfig.ACTION_DATE) {
                        val tv = TextView(this).apply {
                            text = SearchBarConfig.formatDate(cfg.dateFormat)
                            textSize = 11f
                            setTextColor(cfg.effectiveTextColor())
                            setPadding(padEnd, 0, 4, 0)
                        }
                        binding.containerSearchPreviewActions.addView(tv)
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
                            layoutParams = LinearLayout.LayoutParams(iconSize + padEnd, iconSize).apply {
                                marginStart = (4 * density).toInt()
                            }
                            setImageResource(res)
                            setColorFilter(effectiveAccent)
                        }
                        binding.containerSearchPreviewActions.addView(iv)
                    }
                }
            }
            return
        }
        if (target == ColorTarget.APP_DRAWER) {
            val density = resources.displayMetrics.density
            val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            val alpha255 = (((100 - drawerTransparencyPercent) * 255) / 100).coerceIn(0, 255)
            binding.viewDrawerPreviewOverlay.setBackgroundColor(
                ColorUtils.setAlphaComponent(surfaceColor, alpha255)
            )

            val searchPrefs = getSharedPreferences(SearchSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
            val searchCfg = SearchBarConfig.load(searchPrefs, SearchBarConfig.MODE_DRAWER)
            val searchSurface = if (searchCfg.surfaceColor != 0) searchCfg.surfaceColor else Color.parseColor("#A379F5")
            val searchAccent = if (searchCfg.accentColor != 0) searchCfg.accentColor else Color.WHITE
            binding.llDrawerPreviewSearchBar.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 500f * density
                setColor(searchSurface)
            }
            binding.ivDrawerPreviewSearchLogo.setColorFilter(searchAccent)
            binding.ivDrawerPreviewSearchMic.setColorFilter(searchAccent)
            binding.ivDrawerPreviewSearchSun.setColorFilter(searchAccent)

            val effectiveText = if (adjustLowContrast) {
                SearchBarConfig.resolveContrastColor(textColor, surfaceColor, textMinContrast)
            } else {
                textColor
            }
            val effectiveAccent = if (adjustLowContrast) {
                SearchBarConfig.resolveContrastColor(accentColor, surfaceColor, accentMinContrast)
            } else {
                accentColor
            }

            // Tab bar Classic vs Bubble + menu action icons
            val tabType = prefs.getString("key_drawer_tab_type", "Classic") ?: "Classic"
            val isBubble = tabType.equals("Bubble", ignoreCase = true)
            if (isBubble) {
                val bubbleColor = if (hasCustomDrawerAccent) effectiveAccent else searchSurface
                binding.flDrawerPreviewTabPill.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 500f * density
                    setColor(bubbleColor)
                }
                binding.tvDrawerPreviewTabLabel.setTextColor(
                    if (ColorUtils.calculateLuminance(bubbleColor) > 0.65) Color.BLACK else Color.WHITE
                )
                binding.viewDrawerPreviewTabClassicIndicator.visibility = View.GONE
                binding.viewDrawerPreviewTabClassicDivider.visibility = View.GONE
            } else {
                binding.flDrawerPreviewTabPill.background = null
                binding.tvDrawerPreviewTabLabel.setTextColor(effectiveText)
                binding.viewDrawerPreviewTabClassicIndicator.setBackgroundColor(
                    if (hasCustomDrawerAccent) effectiveAccent else Color.parseColor("#06B6D4")
                )
                binding.viewDrawerPreviewTabClassicDivider.setBackgroundColor(
                    ColorUtils.setAlphaComponent(effectiveText, 0x55)
                )
                binding.viewDrawerPreviewTabClassicIndicator.visibility = View.VISIBLE
                binding.viewDrawerPreviewTabClassicDivider.visibility = View.VISIBLE
            }

            val tabActionSearch = prefs.getBoolean("key_drawer_tab_action_search", true)
            val tabActionPlayStore = prefs.getBoolean("key_drawer_tab_action_play_store", false)
            val tabActionMenu = prefs.getBoolean("key_drawer_tab_action_menu", false)
            binding.ivDrawerTabPreviewSearch.setColorFilter(effectiveText)
            binding.ivDrawerTabPreviewPlayStore.setColorFilter(effectiveText)
            binding.ivDrawerTabPreviewMenu.setColorFilter(effectiveText)
            binding.ivDrawerTabPreviewSearch.visibility = if (tabActionSearch) View.VISIBLE else View.GONE
            binding.ivDrawerTabPreviewPlayStore.visibility = if (tabActionPlayStore) View.VISIBLE else View.GONE
            binding.ivDrawerTabPreviewMenu.visibility = if (tabActionMenu) View.VISIBLE else View.GONE
            binding.llDrawerPreviewTabActions.visibility =
                if (tabActionSearch || tabActionPlayStore || tabActionMenu) View.VISIBLE else View.GONE

            // Reorder Search bar & Tab bar inside drawerPreviewContainer based on Top / Bottom / None
            var searchPlacement = prefs.getString("key_search_bar_placement_drawer", "Top") ?: "Top"
            if (searchPlacement.equals("Hidden", ignoreCase = true)) searchPlacement = "None"
            val tabPlacement = prefs.getString("key_drawer_tab_bar_placement", "None") ?: "None"

            val showSearchTop = searchPlacement.equals("Top", ignoreCase = true)
            val showSearchBottom = searchPlacement.equals("Bottom", ignoreCase = true)
            val showTabTop = tabPlacement.equals("Top", ignoreCase = true)
            val showTabBottom = tabPlacement.equals("Bottom", ignoreCase = true)

            val previewParent = binding.drawerPreviewContainer
            val searchView = binding.llDrawerPreviewSearchBar
            val tabView = binding.llDrawerPreviewTabBar
            val iconsView = binding.rowDrawerPreviewIcons

            searchView.visibility = if (showSearchTop || showSearchBottom) View.VISIBLE else View.GONE
            tabView.visibility = if (showTabTop || showTabBottom) View.VISIBLE else View.GONE

            previewParent.removeAllViews()
            if (showSearchTop) previewParent.addView(searchView)
            if (showTabTop) previewParent.addView(tabView)
            previewParent.addView(iconsView)
            if (showTabBottom) previewParent.addView(tabView)
            if (showSearchBottom) previewParent.addView(searchView)

            val gapPx = (10f * density).toInt()
            (searchView.layoutParams as? LinearLayout.LayoutParams)?.apply {
                topMargin = if (showSearchBottom) gapPx else 0
                bottomMargin = if (showSearchTop && showTabTop) gapPx else 0
                searchView.layoutParams = this
            }
            (tabView.layoutParams as? LinearLayout.LayoutParams)?.apply {
                topMargin = if (showTabBottom) gapPx else 0
                bottomMargin = 0
                tabView.layoutParams = this
            }
            (iconsView.layoutParams as? LinearLayout.LayoutParams)?.apply {
                topMargin = if (showSearchTop || showTabTop) gapPx else 0
                bottomMargin = 0
                iconsView.layoutParams = this
            }

            val labelVisible = prefs.getBoolean("key_drawer_label_visible", true)
            listOf(
                binding.tvDrawerPrev1,
                binding.tvDrawerPrev2,
                binding.tvDrawerPrev3,
                binding.tvDrawerPrev4
            ).forEach { tv ->
                tv.visibility = if (labelVisible) View.VISIBLE else View.GONE
                tv.setTextColor(effectiveText)
            }
            return
        }
        if (target == ColorTarget.DOCK) {
            binding.dockPreviewBar.background = if (dockBgConfig.enabled) {
                DockBackgroundDrawable(dockBgConfig, resources.displayMetrics.density)
            } else {
                null
            }
        } else {
            binding.dockPreviewBar.setBackgroundColor(surfaceColor)
        }
        val effectiveText = if (adjustLowContrast) {
            SearchBarConfig.resolveContrastColor(textColor, surfaceColor, textMinContrast)
        } else {
            textColor
        }
        listOf(
            binding.tvDockPrev1,
            binding.tvDockPrev2,
            binding.tvDockPrev3,
            binding.tvDockPrev4
        ).forEach { it.setTextColor(effectiveText) }
    }

    companion object {
        private const val EXTRA_TARGET = "extra_color_target"
        private const val EXTRA_SEARCH_BAR_MODE = "extra_search_bar_mode"

        fun createIntent(context: Context, target: ColorTarget): Intent {
            return Intent(context, DockColorActivity::class.java).apply {
                putExtra(EXTRA_TARGET, target.key)
            }
        }

        fun createSearchBarIntent(context: Context, mode: String): Intent {
            return Intent(context, DockColorActivity::class.java).apply {
                putExtra(EXTRA_TARGET, ColorTarget.SEARCH_BAR.key)
                putExtra(EXTRA_SEARCH_BAR_MODE, mode)
            }
        }

        fun createFolderIconIntent(context: Context): Intent {
            return createIntent(context, ColorTarget.FOLDER_ICON)
        }

        private val FIGMA_SYSTEM_PALETTE = intArrayOf(
            Color.parseColor("#FFFBFF"), Color.parseColor("#FFEDE6"), Color.parseColor("#FFDCC9"),
            Color.parseColor("#FFB590"), Color.parseColor("#E7986F"), Color.parseColor("#C87E57"),
            Color.parseColor("#AA6641"), Color.parseColor("#8D4F2A"), Color.parseColor("#6F3714"),
            Color.parseColor("#532202"), Color.parseColor("#351101"), Color.parseColor("#250800"),
            Color.parseColor("#FFFBFF"), Color.parseColor("#FFEDE6"), Color.parseColor("#FFDCC9"),
            Color.parseColor("#E7BEAC"), Color.parseColor("#C8A391"), Color.parseColor("#AD8979"),
            Color.parseColor("#91705F"), Color.parseColor("#755848"), Color.parseColor("#5C4032"),
            Color.parseColor("#432C1E"), Color.parseColor("#2A1709"), Color.parseColor("#1F0D03"),
            Color.parseColor("#FFFBFF"), Color.parseColor("#F9F3B7"), Color.parseColor("#EAE4A9"),
            Color.parseColor("#CEC790"), Color.parseColor("#B3AE77"), Color.parseColor("#989260"),
            Color.parseColor("#7D7949"), Color.parseColor("#646031"), Color.parseColor("#4C481B"),
            Color.parseColor("#353209"), Color.parseColor("#49452F"), Color.parseColor("#141100")
        )

        private val FIGMA_FIXED_COLORS = intArrayOf(
            Color.parseColor("#FFFFFF"), Color.parseColor("#F1F1F1"), Color.parseColor("#E2E2E2"),
            Color.parseColor("#C6C6C6"), Color.parseColor("#A0A0A0"), Color.parseColor("#919191"),
            Color.parseColor("#FCFCFC"), Color.parseColor("#FDEDEE"), Color.parseColor("#FFD8E0"),
            Color.parseColor("#FFB3C0"), Color.parseColor("#FF859E"), Color.parseColor("#FE4E7F"),
            Color.parseColor("#FFFBF8"), Color.parseColor("#FFEED0"), Color.parseColor("#FFDF9A"),
            Color.parseColor("#FABD00"), Color.parseColor("#D8A201"), Color.parseColor("#B88800"),
            Color.parseColor("#F4FFEE"), Color.parseColor("#C7FFBE"), Color.parseColor("#94F98F"),
            Color.parseColor("#78DD77"), Color.parseColor("#5CC05E"), Color.parseColor("#41A447"),
            Color.parseColor("#FCFCFE"), Color.parseColor("#E8F1FF"), Color.parseColor("#D0E4FD"),
            Color.parseColor("#9CCAFE"), Color.parseColor("#61B0FD"), Color.parseColor("#1E95F1"),
            Color.parseColor("#FFFBFC"), Color.parseColor("#F8EDFE"), Color.parseColor("#ECDCFF"),
            Color.parseColor("#D4BBFF"), Color.parseColor("#BD98FF"), Color.parseColor("#A379F5"),
            Color.parseColor("#E71B62"), Color.parseColor("#BC004A"), Color.parseColor("#900036"),
            Color.parseColor("#680025"), Color.parseColor("#3F0013"), Color.parseColor("#2B000A"),
            Color.parseColor("#997100"), Color.parseColor("#785900"), Color.parseColor("#5B4400"),
            Color.parseColor("#402E00"), Color.parseColor("#261A00"), Color.parseColor("#180F00"),
            Color.parseColor("#218930"), Color.parseColor("#006E17"), Color.parseColor("#00530F"),
            Color.parseColor("#003807"), Color.parseColor("#002102"), Color.parseColor("#001401"),
            Color.parseColor("#007ACF"), Color.parseColor("#0061A6"), Color.parseColor("#00497E"),
            Color.parseColor("#01325A"), Color.parseColor("#001D35"), Color.parseColor("#001226"),
            Color.parseColor("#885EDA"), Color.parseColor("#6F43BF"), Color.parseColor("#5827A5"),
            Color.parseColor("#3E008F"), Color.parseColor("#24005A"), Color.parseColor("#160040"),
            Color.parseColor("#777777"), Color.parseColor("#5E5E5E"), Color.parseColor("#474747"),
            Color.parseColor("#303030"), Color.parseColor("#1B1B1B"), Color.parseColor("#000000")
        )

        private val FIGMA_ACCENT_PALETTE = intArrayOf(
            Color.parseColor("#FFDCC9"), Color.parseColor("#FFB590"), Color.parseColor("#E6996F"),
            Color.parseColor("#E6996D"), Color.parseColor("#E6996F"),
            Color.parseColor("#532202"), Color.parseColor("#351101")
        )

        private val FIGMA_ACCENT_PALETTE_LABELS = arrayOf(
            "40Δ", "30Δ", "20Δ", "20Δ", "20Δ", "30Δ", "40Δ"
        )

        private val FIGMA_ACCENT_FIXED = intArrayOf(
            Color.parseColor("#FCFCFC"), Color.parseColor("#FDEDEE"), Color.parseColor("#FFD8E0"),
            Color.parseColor("#FFB3C0"), Color.parseColor("#FF859E"),
            Color.parseColor("#FFFBF8"), Color.parseColor("#FFEED0"), Color.parseColor("#FFDF9A"),
            Color.parseColor("#FABD00"), Color.parseColor("#D8A201"),
            Color.parseColor("#F4FFEE"), Color.parseColor("#C7FFBE"), Color.parseColor("#94F98F"),
            Color.parseColor("#78DD77"), Color.parseColor("#5CC05E"),
            Color.parseColor("#FCFCFE"), Color.parseColor("#E8F1FF"), Color.parseColor("#D0E4FD"),
            Color.parseColor("#9CCAFE"), Color.parseColor("#61B0FD"),
            Color.parseColor("#FFFBFC"), Color.parseColor("#F8EDFE"), Color.parseColor("#ECDCFF"),
            Color.parseColor("#D4BBFF"), Color.parseColor("#BD98FF")
        )

        private val FIGMA_ACCENT_FIXED_LABELS = arrayOf(
            "49Δ", "45Δ", "40Δ", "30Δ", "20Δ",
            "49Δ", "45Δ", "40Δ", "30Δ", "20Δ",
            "49Δ", "45Δ", "40Δ", "30Δ", "20Δ",
            "49Δ", "45Δ", "40Δ", "30Δ", "20Δ",
            "49Δ", "45Δ", "40Δ", "30Δ", "20Δ"
        )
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
