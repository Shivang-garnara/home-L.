package com.example.launcherai.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.TextViewCompat
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityDockBackgroundSettingsBinding

class DockBackgroundSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDockBackgroundSettingsBinding
    private lateinit var config: DockBackgroundConfig
    private lateinit var previewDrawable: DockBackgroundDrawable
    private var activePopup: PopupWindow? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(this, isLightTheme = false, transparentBars = false, hideNavigationBar = true)
        binding = ActivityDockBackgroundSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        config = DockBackgroundConfig.load(this)
        previewDrawable = DockBackgroundDrawable(config, resources.displayMetrics.density)
        binding.dockBgPreviewBar.background = previewDrawable

        setupViews()
        setupListeners()
        applyDockBgSettingsStyle()
        updatePreview()
    }

    override fun onResume() {
        super.onResume()
        applyDockBgSettingsStyle()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun setupViews() {
        binding.swDockBgEnabled.isChecked = config.enabled
        binding.layoutDockBgOptions.visibility = if (config.enabled) View.VISIBLE else View.GONE

        binding.swContentPadding.isChecked = config.horizontalPaddingDp > 0
        binding.swDrawBehindNavbarBg.isChecked = config.drawBehindNavbar
        binding.layoutBottomCorners.visibility = if (config.drawBehindNavbar) View.GONE else View.VISIBLE

        binding.sbTopLeftRadius.progress = config.topLeft.radiusPercent
        binding.sbTopRightRadius.progress = config.topRight.radiusPercent
        binding.sbBottomLeftRadius.progress = config.bottomLeft.radiusPercent
        binding.sbBottomRightRadius.progress = config.bottomRight.radiusPercent
        updateCornerLabels()
    }

    private fun updateCornerLabels() {
        binding.tvTopLeftShape.text = config.topLeft.shape.label
        binding.tvTopLeftPercent.text = "${config.topLeft.radiusPercent}%"
        binding.tvTopRightShape.text = config.topRight.shape.label
        binding.tvTopRightPercent.text = "${config.topRight.radiusPercent}%"
        binding.tvBottomLeftShape.text = config.bottomLeft.shape.label
        binding.tvBottomLeftPercent.text = "${config.bottomLeft.radiusPercent}%"
        binding.tvBottomRightShape.text = config.bottomRight.shape.label
        binding.tvBottomRightPercent.text = "${config.bottomRight.radiusPercent}%"
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener { finish() }

        binding.swDockBgEnabled.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(enabled = isChecked)
            binding.layoutDockBgOptions.visibility = if (isChecked) View.VISIBLE else View.GONE
            saveAndRefreshPreview()
        }
        binding.rowEnableDockBg.setOnClickListener { binding.swDockBgEnabled.toggle() }

        binding.swContentPadding.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(horizontalPaddingDp = if (isChecked) 8 else 0)
            saveAndRefreshPreview()
        }
        binding.rowContentPadding.setOnClickListener { binding.swContentPadding.toggle() }

        binding.swDrawBehindNavbarBg.setOnCheckedChangeListener { _, isChecked ->
            config = config.copy(drawBehindNavbar = isChecked)
            binding.layoutBottomCorners.visibility = if (isChecked) View.GONE else View.VISIBLE
            saveAndRefreshPreview()
        }
        binding.rowDrawBehindNavbarBg.setOnClickListener { binding.swDrawBehindNavbarBg.toggle() }

        bindCornerControls(
            shapeButton = binding.tvTopLeftShape,
            seekBar = binding.sbTopLeftRadius,
            btnMinus = binding.btnTopLeftMinus,
            btnPlus = binding.btnTopLeftPlus,
            getter = { config.topLeft },
            setter = { spec -> config = config.copy(topLeft = spec) }
        )
        bindCornerControls(
            shapeButton = binding.tvTopRightShape,
            seekBar = binding.sbTopRightRadius,
            btnMinus = binding.btnTopRightMinus,
            btnPlus = binding.btnTopRightPlus,
            getter = { config.topRight },
            setter = { spec -> config = config.copy(topRight = spec) }
        )
        bindCornerControls(
            shapeButton = binding.tvBottomLeftShape,
            seekBar = binding.sbBottomLeftRadius,
            btnMinus = binding.btnBottomLeftMinus,
            btnPlus = binding.btnBottomLeftPlus,
            getter = { config.bottomLeft },
            setter = { spec -> config = config.copy(bottomLeft = spec) }
        )
        bindCornerControls(
            shapeButton = binding.tvBottomRightShape,
            seekBar = binding.sbBottomRightRadius,
            btnMinus = binding.btnBottomRightMinus,
            btnPlus = binding.btnBottomRightPlus,
            getter = { config.bottomRight },
            setter = { spec -> config = config.copy(bottomRight = spec) }
        )
    }

    private fun bindCornerControls(
        shapeButton: TextView,
        seekBar: SeekBar,
        btnMinus: ImageView,
        btnPlus: ImageView,
        getter: () -> DockCornerSpec,
        setter: (DockCornerSpec) -> Unit
    ) {
        shapeButton.setOnClickListener {
            val shapes = DockCornerShape.entries.toTypedArray()
            val labels = shapes.map { it.label }.toTypedArray()
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, shapeButton, labels) { chosen ->
                val selected = shapes.firstOrNull { it.label == chosen } ?: return@show
                setter(getter().copy(shape = selected))
                updateCornerLabels()
                saveAndRefreshPreview()
            }
        }

        btnMinus.setOnClickListener {
            val next = (getter().radiusPercent - 5).coerceAtLeast(0)
            seekBar.progress = next
            setter(getter().copy(radiusPercent = next))
            updateCornerLabels()
            saveAndRefreshPreview()
        }

        btnPlus.setOnClickListener {
            val next = (getter().radiusPercent + 5).coerceAtMost(100)
            seekBar.progress = next
            setter(getter().copy(radiusPercent = next))
            updateCornerLabels()
            saveAndRefreshPreview()
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                setter(getter().copy(radiusPercent = progress))
                updateCornerLabels()
                updatePreview()
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                config.save(this@DockBackgroundSettingsActivity)
            }
        })
    }

    private fun applyDockBgSettingsStyle() {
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

        binding.swDockBgEnabled.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, accent)
        binding.dividerDockBg.setBackgroundColor(resolved.cardStroke)

        listOf(
            binding.swDrawBehindNavbarBg,
            binding.swContentPadding
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        val chevronTint = ColorStateList.valueOf(textPrimary)
        listOf(
            binding.tvTopLeftShape,
            binding.tvTopRightShape,
            binding.tvBottomLeftShape,
            binding.tvBottomRightShape
        ).forEach { pill ->
            pill.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
            TextViewCompat.setCompoundDrawableTintList(pill, chevronTint)
        }

        binding.cardDockBgMain.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        applyCardContentTheme(binding.cardDockBgMain, resolved, textPrimary, textSecondary, accent)
    }

    private fun applyCardContentTheme(
        group: ViewGroup,
        resolved: SettingsCardStyleHelper.ResolvedStyle,
        textPrimary: Int,
        textSecondary: Int,
        accent: Int
    ) {
        val secondaryThresholdPx = resources.getDimension(com.intuit.ssp.R.dimen._10ssp) + 1f
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is TextView -> {
                    when (child.id) {
                        binding.tvTopLeftShape.id,
                        binding.tvTopRightShape.id,
                        binding.tvBottomLeftShape.id,
                        binding.tvBottomRightShape.id,
                        binding.tvTopLeftPercent.id,
                        binding.tvTopRightPercent.id,
                        binding.tvBottomLeftPercent.id,
                        binding.tvBottomRightPercent.id -> child.setTextColor(textPrimary)
                        else -> child.setTextColor(
                            if (child.textSize <= secondaryThresholdPx) textSecondary else textPrimary
                        )
                    }
                }
                is ImageView -> {
                    val isStepper = child.id == binding.btnTopLeftMinus.id ||
                        child.id == binding.btnTopLeftPlus.id ||
                        child.id == binding.btnTopRightMinus.id ||
                        child.id == binding.btnTopRightPlus.id ||
                        child.id == binding.btnBottomLeftMinus.id ||
                        child.id == binding.btnBottomLeftPlus.id ||
                        child.id == binding.btnBottomRightMinus.id ||
                        child.id == binding.btnBottomRightPlus.id
                    if (isStepper) {
                        child.setColorFilter(androidx.core.graphics.ColorUtils.setAlphaComponent(textPrimary, 128))
                    } else {
                        child.setColorFilter(textPrimary)
                    }
                }
                is SeekBar -> {
                    if (!resolved.isDefaultDark || resolved.hasCustomAccent) {
                        child.progressTintList = ColorStateList.valueOf(accent)
                        child.thumbTintList = ColorStateList.valueOf(if (resolved.isLight) accent else Color.WHITE)
                    } else {
                        child.progressTintList = null
                        child.thumbTintList = null
                    }
                }
                is ViewGroup -> applyCardContentTheme(child, resolved, textPrimary, textSecondary, accent)
            }
        }
    }

    private fun saveAndRefreshPreview() {
        config.save(this)
        updatePreview()
    }

    private fun updatePreview() {
        previewDrawable.config = config
        previewDrawable.invalidateSelf()
        binding.dockBgPreviewBar.invalidate()
    }
}
