package com.example.launcherai.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityDockColorBinding
import kotlin.math.roundToInt

class DockColorActivity : AppCompatActivity() {

    private enum class Tab { SURFACE, TEXT }

    private lateinit var binding: ActivityDockColorBinding
    private var activeTab: Tab = Tab.SURFACE
    private var dockBgConfig: DockBackgroundConfig = DockBackgroundConfig()
    private var dockLabelColor: Int = Color.WHITE
    private var updatingSlidersProgrammatically = false
    private val currentHsv = floatArrayOf(0f, 0f, 1f)

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(this, isLightTheme = false, transparentBars = false, hideNavigationBar = true)
        binding = ActivityDockColorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        loadState()
        setupListeners()
        applyTheme()
        selectTab(Tab.SURFACE)
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
    }

    private fun loadState() {
        dockBgConfig = DockBackgroundConfig.load(this)
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        dockLabelColor = prefs.getInt("key_dock_label_color", Color.WHITE)
    }

    private fun currentColor(): Int =
        if (activeTab == Tab.SURFACE) dockBgConfig.color else dockLabelColor

    private fun applyColor(color: Int, syncSliders: Boolean = true) {
        val opaque = color or 0xFF000000.toInt()
        if (activeTab == Tab.SURFACE) {
            dockBgConfig = dockBgConfig.copy(color = opaque)
            dockBgConfig.save(this)
        } else {
            dockLabelColor = opaque
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit().putInt("key_dock_label_color", opaque).apply()
        }
        updatePreview()
        refreshPalettes()
        if (syncSliders) {
            syncCustomSlidersFromColor(opaque)
        } else {
            updateCustomSliderTrackColors(opaque)
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }
        binding.tabSurface.setOnClickListener { selectTab(Tab.SURFACE) }
        binding.tabText.setOnClickListener { selectTab(Tab.TEXT) }

        binding.btnTransparencyMinus.setOnClickListener {
            val next = (dockBgConfig.transparencyPercent - 5).coerceAtLeast(0)
            binding.sbTransparency.progress = next
            saveTransparency(next)
        }
        binding.btnTransparencyPlus.setOnClickListener {
            val next = (dockBgConfig.transparencyPercent + 5).coerceAtMost(100)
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
        dockBgConfig = dockBgConfig.copy(transparencyPercent = percent)
        dockBgConfig.save(this)
        binding.tvTransparencyValue.text = "$percent%"
        updatePreview()
    }

    private fun selectTab(tab: Tab) {
        activeTab = tab
        binding.layoutTransparencySection.visibility = if (tab == Tab.SURFACE) View.VISIBLE else View.GONE
        binding.sbTransparency.progress = dockBgConfig.transparencyPercent
        binding.tvTransparencyValue.text = "${dockBgConfig.transparencyPercent}%"

        updateTabVisuals()
        refreshPalettes()
        syncCustomSlidersFromColor(currentColor())
        updatePreview()
    }

    private fun updateTabVisuals() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val activeColor = if (resolved.isLight) resolved.accent else resolved.textPrimary
        val inactiveColor = resolved.textSecondary
        val activeTabBg = if (resolved.isDefaultDark) {
            Color.parseColor("#1B1E27")
        } else {
            resolved.cardFill
        }

        val isSurface = activeTab == Tab.SURFACE
        binding.tabSurface.setBackgroundColor(if (isSurface) activeTabBg else Color.TRANSPARENT)
        binding.ivTabSurface.setColorFilter(if (isSurface) activeColor else inactiveColor)
        binding.tvTabSurface.setTextColor(if (isSurface) activeColor else inactiveColor)

        binding.tabText.setBackgroundColor(if (!isSurface) activeTabBg else Color.TRANSPARENT)
        binding.ivTabText.setColorFilter(if (!isSurface) activeColor else inactiveColor)
        binding.tvTabText.setTextColor(if (!isSurface) activeColor else inactiveColor)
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
        val radius = 3f * density

        val hueColors = intArrayOf(
            Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
        )
        binding.sbHue.progressDrawable = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, hueColors).apply {
            cornerRadius = radius
        }

        val pureHue = Color.HSVToColor(floatArrayOf(currentHsv[0], 1f, 1f))
        binding.sbSaturation.progressDrawable = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.DKGRAY, pureHue)
        ).apply {
            cornerRadius = radius
        }

        binding.sbBrightness.progressDrawable = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.BLACK, pureHue)
        ).apply {
            cornerRadius = radius
        }
    }

    private fun applyTheme() {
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
        binding.tvHeaderTitle.setTextColor(textPrimary)

        binding.cardColorPicker.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.cardCustomColor.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.dividerColorCard.setBackgroundColor(resolved.cardStroke)
        binding.dividerCustomColor.setBackgroundColor(resolved.cardStroke)

        binding.ivColorCardIcon.setColorFilter(textPrimary)
        binding.tvColorCardTitle.setTextColor(textPrimary)
        binding.tvActivePaletteLabel.setTextColor(textPrimary)
        binding.tvFixedColorsLabel.setTextColor(textPrimary)
        binding.tvTransparencyLabel.setTextColor(textPrimary)
        binding.tvTransparencyValue.setTextColor(textPrimary)

        binding.tvCustomColorTitle.setTextColor(textPrimary)
        binding.tvCustomColorHex.setTextColor(textSecondary)
        binding.tvHueLabel.setTextColor(textPrimary)
        binding.tvHueValue.setTextColor(textPrimary)
        binding.tvSaturationLabel.setTextColor(textPrimary)
        binding.tvSaturationValue.setTextColor(textPrimary)
        binding.tvBrightnessLabel.setTextColor(textPrimary)
        binding.tvBrightnessValue.setTextColor(textPrimary)

        val stepperTint = ColorUtils.setAlphaComponent(textPrimary, 128)
        listOf(
            binding.btnTransparencyMinus,
            binding.btnTransparencyPlus,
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

    private fun updatePreview() {
        binding.dockPreviewBar.background = if (dockBgConfig.enabled) {
            DockBackgroundDrawable(dockBgConfig, resources.displayMetrics.density)
        } else {
            null
        }
        listOf(
            binding.tvDockPrev1,
            binding.tvDockPrev2,
            binding.tvDockPrev3,
            binding.tvDockPrev4
        ).forEach { it.setTextColor(dockLabelColor) }
    }

    companion object {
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
    }
}
