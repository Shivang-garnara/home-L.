package com.example.launcherai.ui

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.view.LayoutInflater
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.TextViewCompat
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.LauncherApplication
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.DockBackgroundConfig
import com.example.launcherai.data.repository.GridChangeResult
import com.example.launcherai.databinding.ActivityDockSettingsBinding
import kotlinx.coroutines.launch

class DockSettingsActivity : BaseActivity<ActivityDockSettingsBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityDockSettingsBinding {
        return ActivityDockSettingsBinding.inflate(inflater)
    }

    private var dockEnabled: Boolean = true
    private var matchDesktopSize: Boolean = true
    private var desktopIconSizePercent: Int = 100
    private var dockIconSizePercent: Int = 100
    private var dockShowLabels: Boolean = false
    private var dockLabelFont: String = "Normal"
    private var dockLabelShadow: Boolean = true
    private var dockLabelSingleLine: Boolean = true
    private var dockLabelColor: Int = Color.WHITE
    private var dockPaddingAuto: Boolean = true
    private var paddingHorizontalStep: Int = 0
    private var paddingVerticalStep: Int = 2
    private var dockIconsCount: Int = 5
    private var dockPagesCount: Int = 1
    private var dockInfiniteScroll: Boolean = true
    private var displayAsOverlay: Boolean = false
    private var autoCloseOverlay: Boolean = false
    private var rememberPosition: Boolean = false
    private var dockBgConfig: DockBackgroundConfig = DockBackgroundConfig()
    private var activePopup: PopupWindow? = null

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )

        loadBanner()
        loadPreferences()
        setupViews()
        setupListeners()
        applyDockSettingsStyle()
        updatePreview()
    }

    override fun onResume() {
        super.onResume()
        loadPreferences()
        setupViews()
        applyDockSettingsStyle()
        updatePreview()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun loadPreferences() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        dockEnabled = prefs.getBoolean("key_dock_enabled", true)
        matchDesktopSize = prefs.getBoolean("key_dock_match_desktop_size", true)
        desktopIconSizePercent = prefs.getInt("key_icon_size_percent", 100)
        dockIconSizePercent = prefs.getInt("key_dock_icon_size_percent", 100).coerceIn(70, 200)
        dockShowLabels = prefs.getBoolean("key_dock_show_labels", false)
        dockLabelFont = prefs.getString("key_dock_label_font", "Normal") ?: "Normal"
        dockLabelShadow = prefs.getBoolean("key_dock_label_shadow", true)
        dockLabelSingleLine = prefs.getBoolean("key_dock_label_single_line", true)
        dockLabelColor = prefs.getInt("key_dock_label_color", Color.WHITE)
        dockPaddingAuto = prefs.getBoolean("key_dock_padding_auto", true)
        paddingHorizontalStep = prefs.getInt("key_dock_padding_horizontal", 0)
        paddingVerticalStep = prefs.getInt("key_dock_padding_vertical", 2)
        dockPagesCount = prefs.getInt("key_dock_pages_count", 1).coerceIn(1, 5)
        dockInfiniteScroll = prefs.getBoolean("key_dock_infinite_scroll", true)
        displayAsOverlay = prefs.getBoolean("key_dock_overlay", false)
        autoCloseOverlay = prefs.getBoolean("key_dock_overlay_auto_close", false)
        rememberPosition = prefs.getBoolean("key_dock_remember_position", false)
        dockBgConfig = DockBackgroundConfig.load(this)

        val repository = (application as LauncherApplication).repository
        dockIconsCount = repository.getDockCapacity()
    }

    private fun setupViews() {
        binding.swDockEnabled.isChecked = dockEnabled
        binding.layoutDockOptions.visibility = if (dockEnabled) View.VISIBLE else View.GONE

        binding.swMatchDesktopSize.isChecked = matchDesktopSize
        binding.layoutDockIconSlider.alpha = if (matchDesktopSize) 0.45f else 1.0f
        binding.sbDockIconSize.isEnabled = !matchDesktopSize
        binding.btnDockIconMinus.isEnabled = !matchDesktopSize
        binding.btnDockIconPlus.isEnabled = !matchDesktopSize

        binding.tvDockIconSizeValue.text = "$dockIconSizePercent%"
        binding.sbDockIconSize.progress = (dockIconSizePercent - 70).coerceIn(0, 130)

        binding.swDockLabels.isChecked = dockShowLabels
        binding.layoutDockLabelSubOptions.visibility = if (dockShowLabels) View.VISIBLE else View.GONE
        binding.tvDockLabelFontValue.text = dockLabelFont
        binding.cbDockShadow.isChecked = dockLabelShadow
        binding.cbDockSingleLine.isChecked = dockLabelSingleLine

        updatePaddingSubtitle()
        binding.swDockBackground.isChecked = dockBgConfig.enabled
        binding.tvDockIconsCountValue.text = dockIconsCount.toString()
        binding.tvDockPagesValue.text = dockPagesCount.toString()
        binding.swDockInfiniteScroll.isChecked = dockInfiniteScroll

        binding.swDisplayAsOverlay.isChecked = displayAsOverlay
        binding.cbAutoCloseOverlay.isChecked = autoCloseOverlay
        binding.cbAutoCloseOverlay.isEnabled = displayAsOverlay
        binding.rowAutoCloseOverlay.alpha = if (displayAsOverlay) 1.0f else 0.5f
        binding.cbRememberPosition.isChecked = rememberPosition
    }

    private fun setupListeners() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        binding.btnBack.setOnClickListener {
            InterManager.updateCount()
            finish() }

        binding.swDockEnabled.setOnCheckedChangeListener { _, isChecked ->
            dockEnabled = isChecked
            binding.layoutDockOptions.visibility = if (isChecked) View.VISIBLE else View.GONE
            prefs.edit().putBoolean("key_dock_enabled", isChecked).apply()
            updatePreview()
        }
        binding.rowEnableDock.setOnClickListener { binding.swDockEnabled.toggle() }

        binding.swMatchDesktopSize.setOnCheckedChangeListener { _, isChecked ->
            matchDesktopSize = isChecked
            binding.layoutDockIconSlider.alpha = if (isChecked) 0.45f else 1.0f
            binding.sbDockIconSize.isEnabled = !isChecked
            binding.btnDockIconMinus.isEnabled = !isChecked
            binding.btnDockIconPlus.isEnabled = !isChecked
            prefs.edit().putBoolean("key_dock_match_desktop_size", isChecked).apply()
            updatePreview()
        }
        binding.rowMatchDesktop.setOnClickListener { binding.swMatchDesktopSize.toggle() }

        binding.btnDockIconMinus.setOnClickListener {
            if (!matchDesktopSize && dockIconSizePercent > 70) {
                dockIconSizePercent = (dockIconSizePercent - 5).coerceAtLeast(70)
                binding.sbDockIconSize.progress = dockIconSizePercent - 70
                saveDockIconSize()
            }
        }
        binding.btnDockIconPlus.setOnClickListener {
            if (!matchDesktopSize && dockIconSizePercent < 200) {
                dockIconSizePercent = (dockIconSizePercent + 5).coerceAtMost(200)
                binding.sbDockIconSize.progress = dockIconSizePercent - 70
                saveDockIconSize()
            }
        }
        binding.sbDockIconSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                dockIconSizePercent = (progress + 70).coerceIn(70, 200)
                binding.tvDockIconSizeValue.text = "$dockIconSizePercent%"
                updatePreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                saveDockIconSize()
            }
        })

        binding.swDockLabels.setOnCheckedChangeListener { _, isChecked ->
            dockShowLabels = isChecked
            binding.layoutDockLabelSubOptions.visibility = if (isChecked) View.VISIBLE else View.GONE
            prefs.edit().putBoolean("key_dock_show_labels", isChecked).apply()
            updatePreview()
        }
        binding.rowDockLabels.setOnClickListener { binding.swDockLabels.toggle() }

        binding.rowDockLabelFont.setOnClickListener { showLabelFontPopup() }
        binding.tvDockLabelFontValue.setOnClickListener { showLabelFontPopup() }

        binding.cbDockShadow.setOnCheckedChangeListener { _, isChecked ->
            dockLabelShadow = isChecked
            prefs.edit().putBoolean("key_dock_label_shadow", isChecked).apply()
            updatePreview()
        }
        binding.rowDockShadow.setOnClickListener { binding.cbDockShadow.toggle() }

        binding.cbDockSingleLine.setOnCheckedChangeListener { _, isChecked ->
            dockLabelSingleLine = isChecked
            prefs.edit().putBoolean("key_dock_label_single_line", isChecked).apply()
            updatePreview()
        }
        binding.rowDockSingleLine.setOnClickListener { binding.cbDockSingleLine.toggle() }

        binding.rowDockPadding.setOnClickListener {
            val dialog = DockPaddingDialogFragment.newInstance()
            dialog.setOnDockPaddingSavedListener { auto, horizStep, vertStep ->
                dockPaddingAuto = auto
                paddingHorizontalStep = horizStep
                paddingVerticalStep = vertStep
                updatePaddingSubtitle()
            }
            dialog.show(supportFragmentManager, DockPaddingDialogFragment.TAG)
        }

        binding.swDockBackground.setOnCheckedChangeListener { _, isChecked ->
            dockBgConfig = dockBgConfig.copy(enabled = isChecked)
            dockBgConfig.save(this)
            updatePreview()
        }
        binding.rowDockBackground.setOnClickListener {
            openActivityWithInter(Intent(this, DockBackgroundSettingsActivity::class.java))
        }

        binding.rowDockLabelColor.setOnClickListener {
            openActivityWithInter(DockColorActivity.createIntent(this, DockColorActivity.ColorTarget.DOCK))
        }

        binding.rowDockIconsCount.setOnClickListener { showDockIconsPopup() }
        binding.rowDockPages.setOnClickListener { showDockPagesPopup() }

        binding.swDockInfiniteScroll.setOnCheckedChangeListener { _, isChecked ->
            dockInfiniteScroll = isChecked
            prefs.edit().putBoolean("key_dock_infinite_scroll", isChecked).apply()
        }
        binding.rowDockInfiniteScroll.setOnClickListener { binding.swDockInfiniteScroll.toggle() }

        binding.swDisplayAsOverlay.setOnCheckedChangeListener { _, isChecked ->
            displayAsOverlay = isChecked
            binding.cbAutoCloseOverlay.isEnabled = isChecked
            binding.rowAutoCloseOverlay.alpha = if (isChecked) 1.0f else 0.5f
            prefs.edit().putBoolean("key_dock_overlay", isChecked).apply()
        }
        binding.rowDisplayAsOverlay.setOnClickListener { binding.swDisplayAsOverlay.toggle() }

        binding.cbAutoCloseOverlay.setOnCheckedChangeListener { _, isChecked ->
            autoCloseOverlay = isChecked
            prefs.edit().putBoolean("key_dock_overlay_auto_close", isChecked).apply()
        }
        binding.rowAutoCloseOverlay.setOnClickListener {
            if (displayAsOverlay) binding.cbAutoCloseOverlay.toggle()
        }

        binding.cbRememberPosition.setOnCheckedChangeListener { _, isChecked ->
            rememberPosition = isChecked
            prefs.edit().putBoolean("key_dock_remember_position", isChecked).apply()
        }
        binding.rowRememberPosition.setOnClickListener { binding.cbRememberPosition.toggle() }
    }

    private fun saveDockIconSize() {
        val prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("key_dock_icon_size_percent", dockIconSizePercent).apply()
        updatePreview()
    }

    private fun updatePaddingSubtitle() {
        fun stepLabel(step: Int): String = when (step) {
            1 -> getString(R.string.size_small)
            2 -> getString(R.string.size_medium)
            3 -> getString(R.string.size_large)
            else -> getString(R.string.none)
        }
        val horizText = if (dockPaddingAuto) getString(R.string.dock_padding_auto) else stepLabel(paddingHorizontalStep)
        val vertText = stepLabel(paddingVerticalStep)
        binding.tvDockPaddingValue.text = "$horizText x $vertText"
    }

    private fun showLabelFontPopup() {
        val fontKeys = arrayOf("Normal", "Medium", "Condensed", "Light")
        val fontDisplayLabels = arrayOf(
            getString(R.string.font_normal),
            getString(R.string.font_medium),
            getString(R.string.font_condensed),
            getString(R.string.font_light)
        )
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, binding.tvDockLabelFontValue, fontDisplayLabels) { chosenDisplay ->
            val index = fontDisplayLabels.indexOf(chosenDisplay)
            val chosenKey = if (index >= 0) fontKeys[index] else "Normal"
            dockLabelFont = chosenKey
            binding.tvDockLabelFontValue.text = chosenDisplay
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit().putString("key_dock_label_font", chosenKey).apply()
            updatePreview()
        }
    }

    private fun showDockIconsPopup() {
        val dialog = DockIconsDialogFragment.newInstance(dockIconsCount)
        dialog.setOnDockIconsSelectedListener { selectedCount ->
            lifecycleScope.launch {
                val repository = (application as LauncherApplication).repository
                val result = repository.setDockCapacity(selectedCount)
                if (result is GridChangeResult.Success) {
                    dockIconsCount = selectedCount
                    binding.tvDockIconsCountValue.text = "$dockIconsCount"
                    getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                        .edit().putInt("key_dock_capacity", selectedCount).apply()
                    renderDockIconBlocks(SettingsCardStyleHelper.resolve(this@DockSettingsActivity).accent)
                    updatePreview()
                } else if (result is GridChangeResult.Failure) {
                    Toast.makeText(this@DockSettingsActivity, result.reason, Toast.LENGTH_LONG).show()
                }
            }
        }
        dialog.show(supportFragmentManager, DockIconsDialogFragment.TAG)
    }

    private fun showDockPagesPopup() {
        val dialog = DockIconsDialogFragment.newDockPagesInstance(dockPagesCount)
        dialog.setOnDockIconsSelectedListener { selectedPages ->
            dockPagesCount = selectedPages
            binding.tvDockPagesValue.text = dockPagesCount.toString()
            getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
                .edit().putInt("key_dock_pages_count", dockPagesCount).apply()
        }
        dialog.show(supportFragmentManager, DockIconsDialogFragment.TAG_PAGES)
    }

    private fun openActivityWithInter(intent: Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    private fun applyDockSettingsStyle() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val surface = resolved.surface
        val textPrimary = resolved.textPrimary
        val textSecondary = resolved.textSecondary
        val accent = resolved.accent

        binding.root.setBackgroundColor(surface)
        binding.headerContainer.setBackgroundColor(surface)
        binding.btnBack.setColorFilter(textPrimary)
        binding.tvHeaderTitle.setTextColor(textPrimary)

        binding.tvSectionLayout.setTextColor(textPrimary)
        binding.tvSectionAdvanced.setTextColor(textPrimary)

        listOf(
            binding.swDockEnabled,
            binding.swDockLabels,
            binding.swDockBackground,
            binding.swDockInfiniteScroll,
            binding.swDisplayAsOverlay
        ).forEach { sw ->
            sw.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, accent)
        }

        listOf(
            binding.swMatchDesktopSize,
            binding.cbDockShadow,
            binding.cbDockSingleLine,
            binding.cbAutoCloseOverlay,
            binding.cbRememberPosition
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        binding.tvDockLabelFontValue.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        TextViewCompat.setCompoundDrawableTintList(binding.tvDockLabelFontValue, ColorStateList.valueOf(textPrimary))

        listOf(
            binding.rowEnableDock,
            binding.cardDockIconSize,
            binding.cardDockLabel,
            binding.rowDockPadding,
            binding.rowDockBackground,
            binding.rowDockLabelColor,
            binding.rowDockIconsCount,
            binding.rowDockPages,
            binding.rowDockInfiniteScroll,
            binding.cardDockOverlay,
            binding.rowRememberPosition
        ).forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
            applyCardContentTheme(card, textPrimary, textSecondary, accent)
        }

        renderDockIconBlocks(accent)
    }

    private fun applyCardContentTheme(
        group: ViewGroup,
        textPrimary: Int,
        textSecondary: Int,
        accent: Int
    ) {
        val secondaryThresholdPx = resources.getDimension(com.intuit.ssp.R.dimen._10ssp) + 1f
        for (i in 0 until group.childCount) {
            when (val child = group.getChildAt(i)) {
                is TextView -> {
                    when (child.id) {
                        binding.tvDockLabelFontValue.id,
                        binding.tvDockIconSizeValue.id,
                        binding.tvDockPagesValue.id -> child.setTextColor(textPrimary)
                        binding.tvDockPaddingValue.id,
                        binding.tvDockIconsCountValue.id -> child.setTextColor(textSecondary)
                        else -> child.setTextColor(
                            if (child.textSize <= secondaryThresholdPx) textSecondary else textPrimary
                        )
                    }
                }
                is ImageView -> {
                    if (child.id == binding.btnDockIconMinus.id || child.id == binding.btnDockIconPlus.id) {
                        child.setColorFilter(androidx.core.graphics.ColorUtils.setAlphaComponent(textPrimary, 128))
                    } else {
                        child.setColorFilter(textPrimary)
                    }
                }
                is SeekBar -> {
                    val resolved = SettingsCardStyleHelper.resolve(this)
                    if (!resolved.isDefaultDark || resolved.hasCustomAccent) {
                        child.progressTintList = ColorStateList.valueOf(accent)
                        child.thumbTintList = ColorStateList.valueOf(if (resolved.isLight) accent else Color.WHITE)
                    } else {
                        child.progressTintList = null
                        child.thumbTintList = null
                    }
                }
                is ViewGroup -> applyCardContentTheme(child, textPrimary, textSecondary, accent)
            }
        }
    }

    private fun renderDockIconBlocks(accent: Int) {
        binding.layoutDockIconsBlocks.removeAllViews()
        val density = resources.displayMetrics.density
        val blockSize = (10f * density).toInt()
        val gap = (3f * density).toInt()
        val radius = 2f * density
        for (i in 0 until dockIconsCount.coerceIn(1, 12)) {
            val block = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(blockSize, blockSize).apply {
                    if (i > 0) marginStart = gap
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radius
                    setColor(accent)
                }
            }
            binding.layoutDockIconsBlocks.addView(block)
        }
    }

    private fun updatePreview() {
        binding.cardDockPreviewContainer.alpha = if (dockEnabled) 1.0f else 0.45f

        if (dockBgConfig.enabled) {
            binding.dockPreviewBar.background = DockBackgroundDrawable(dockBgConfig, resources.displayMetrics.density)
        } else {
            binding.dockPreviewBar.background = null
        }

        val effectivePercent = if (matchDesktopSize) desktopIconSizePercent else dockIconSizePercent
        val density = resources.displayMetrics.density
        val iconPx = (40f * density * (effectivePercent / 100f)).toInt().coerceIn((24 * density).toInt(), (56 * density).toInt())

        val previewItems = listOf(
            binding.dockPrevItem1,
            binding.dockPrevItem2,
            binding.dockPrevItem3,
            binding.dockPrevItem4,
            binding.dockPrevItem5
        )
        previewItems.forEachIndexed { idx, item ->
            item.visibility = if (idx < dockIconsCount.coerceAtMost(5)) View.VISIBLE else View.GONE
        }

        val previewIcons = listOf(
            binding.ivDockPrev1,
            binding.ivDockPrev2,
            binding.ivDockPrev3,
            binding.ivDockPrev4,
            binding.ivDockPrev5
        )
        binding.ivDockPrev1.setImageResource(R.drawable.bg_preview_app_name_placeholder)
        binding.tvDockPrev1.text = getString(R.string.drawer_preview_app_name_single)

        binding.ivDockPrev2.setImageResource(R.drawable.ic_messages)
        binding.tvDockPrev2.text = getString(R.string.preview_app_messages)

        binding.ivDockPrev3.setImageResource(R.drawable.ic_safari)
        binding.tvDockPrev3.text = getString(R.string.drawer_preview_safari)

        binding.ivDockPrev4.setImageResource(R.drawable.ic_preview_music)
        binding.tvDockPrev4.text = getString(R.string.drawer_preview_music)

        binding.ivDockPrev5.setImageResource(R.drawable.ic_camera)
        binding.tvDockPrev5.text = getString(R.string.preview_app_camera)

        previewIcons.forEach { iv ->
            iv.layoutParams = iv.layoutParams.apply {
                width = iconPx
                height = iconPx
            }
        }

        val typeface = when (dockLabelFont) {
            "Medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
            "Condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            "Light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
            else -> Typeface.DEFAULT
        }

        val previewLabels = listOf(
            binding.tvDockPrev1,
            binding.tvDockPrev2,
            binding.tvDockPrev3,
            binding.tvDockPrev4,
            binding.tvDockPrev5
        )
        previewLabels.forEach { tv ->
            tv.visibility = if (dockShowLabels) View.VISIBLE else View.GONE
            tv.typeface = typeface
            tv.setTextColor(dockLabelColor)
            if (dockLabelShadow) {
                tv.setShadowLayer(4f, 0f, 2f, 0x88000000.toInt())
            } else {
                tv.setShadowLayer(0f, 0f, 0f, 0)
            }
            tv.maxLines = if (dockLabelSingleLine) 1 else 2
            tv.isSingleLine = dockLabelSingleLine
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
