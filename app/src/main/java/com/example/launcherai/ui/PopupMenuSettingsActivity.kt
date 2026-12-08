package com.example.launcherai.ui

import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.CheckBox
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityPopupMenuSettingsBinding

/**
 * Dedicated sub-screen for configuring the App Icon Popup Menu matching Figma design.
 * - Live preview bubble on wallpaper backdrop with dynamic corner radius, color, and shortcut grouping
 * - Color picker dialog, Disable animations, Visually group shortcuts, Corner radius slider (0-28dp)
 * - Action Matrix with Home vs Drawer checkboxes (Uninstall, Play store, Close app, Relaunch, Save APK, Hide)
 */
class PopupMenuSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPopupMenuSettingsBinding
    private lateinit var prefs: SharedPreferences

    companion object {
        const val PREFS_NAME = "look_feel_prefs"
        const val KEY_POPUP_CARD_BG = "key_popup_card_bg"
        const val KEY_POPUP_COLOR = "key_popup_color"
        const val KEY_POPUP_TEXT_COLOR = "key_popup_text_color"
        const val KEY_POPUP_TRANSPARENCY = "key_popup_transparency"
        const val KEY_POPUP_DISABLE_ANIMATIONS = "key_popup_disable_animations"
        const val KEY_POPUP_GROUP_SHORTCUTS = "key_popup_group_shortcuts"
        const val KEY_POPUP_CORNER_RADIUS = "key_popup_corner_radius"
        const val KEY_POPUP_ACTIONS_HOME = "key_popup_actions_home"
        const val KEY_POPUP_ACTIONS_DRAWER = "key_popup_actions_drawer"

        const val DEFAULT_CORNER_RADIUS_DP = 14
        val DEFAULT_POPUP_COLOR = Color.parseColor("#1B1E27")

        val DEFAULT_ACTIONS_HOME = setOf(
            "Edit",
            "Remove",
            "App info",
            "Share",
            "Widgets"
        )

        val DEFAULT_ACTIONS_DRAWER = setOf(
            "Uninstall",
            "Play Store",
            "Force stop",
            "Relaunch",
            "Save APK",
            "Hide"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        binding = ActivityPopupMenuSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val resolved = SettingsCardStyleHelper.resolve(this)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = resolved.isLight,
            transparentBars = false,
            hideNavigationBar = true
        )
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        setupWallpaperBackdrop()
        setupHeader()
        applyTheme()
        setupStylingControls()
        setupActionMatrix()
        updateLivePreview()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        updateLivePreview()
    }

    private fun setupWallpaperBackdrop() {
        try {
            val wp = WallpaperManager.getInstance(this).drawable
            if (wp != null) {
                binding.previewBackdrop.background = wp
            }
        } catch (_: Exception) {
        }
    }

    private fun setupHeader() {
        binding.btnBack.setOnClickListener { finish() }
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.textPrimary)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        listOf(
            binding.rowPopupColor,
            binding.rowPopupDisableAnimations,
            binding.rowGroupShortcuts,
            binding.cardCornerRadius,
            binding.cardActionMatrix
        ).forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        listOf(
            binding.tvPopupColorTitle,
            binding.tvDisableAnimationsTitle,
            binding.tvGroupShortcutsTitle,
            binding.tvCornerRadiusTitle,
            binding.tvCornerRadiusValue,
            binding.tvColHome,
            binding.tvColDrawer,
            binding.tvActionUninstall,
            binding.tvActionPlayStore,
            binding.tvActionCloseApp,
            binding.tvActionRelaunch,
            binding.tvActionSaveApk,
            binding.tvActionHide
        ).forEach { it.setTextColor(resolved.textPrimary) }

        listOf(
            binding.ivPopupColorIcon,
            binding.ivPopupColorChevron,
            binding.ivCornerRadiusIcon,
            binding.btnRadiusDec,
            binding.btnRadiusInc,
            binding.ivActionUninstall,
            binding.ivActionPlayStore,
            binding.ivActionCloseApp,
            binding.ivActionRelaunch,
            binding.ivActionSaveApk,
            binding.ivActionHide
        ).forEach { it.setColorFilter(resolved.textPrimary) }

        listOf(
            binding.swPopupDisableAnimations,
            binding.swGroupShortcuts
        ).forEach { sw ->
            sw.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        }

        binding.sbCornerRadius.progressTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
        binding.matrixDivider.setBackgroundColor(resolved.cardStroke)

        listOf(
            binding.cbUninstallHome,
            binding.cbUninstallDrawer,
            binding.cbPlayStoreHome,
            binding.cbPlayStoreDrawer,
            binding.cbForceStopHome,
            binding.cbForceStopDrawer,
            binding.cbRelaunchHome,
            binding.cbRelaunchDrawer,
            binding.cbSaveApkHome,
            binding.cbSaveApkDrawer,
            binding.cbHideDrawer
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }
    }

    // =========================================================================
    // SECTION 1: STYLING CONTROLS
    // =========================================================================
    private fun setupStylingControls() {
        binding.rowPopupColor.setOnClickListener {
            startActivity(DockColorActivity.createIntent(this, DockColorActivity.ColorTarget.POPUP_MENU))
        }

        // Disable animations Toggle
        binding.swPopupDisableAnimations.isChecked =
            prefs.getBoolean(KEY_POPUP_DISABLE_ANIMATIONS, false)
        binding.swPopupDisableAnimations.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_POPUP_DISABLE_ANIMATIONS, isChecked).apply()
        }
        binding.rowPopupDisableAnimations.setOnClickListener {
            binding.swPopupDisableAnimations.toggle()
        }

        // Visually Group Shortcuts Toggle
        binding.swGroupShortcuts.isChecked = prefs.getBoolean(KEY_POPUP_GROUP_SHORTCUTS, false)
        binding.swGroupShortcuts.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_POPUP_GROUP_SHORTCUTS, isChecked).apply()
            updateLivePreview()
        }
        binding.rowGroupShortcuts.setOnClickListener {
            binding.swGroupShortcuts.toggle()
        }

        // Corner Radius Slider (0 to 28dp, default 14dp)
        val curRadius = prefs.getInt(KEY_POPUP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP).coerceIn(0, 28)
        binding.sbCornerRadius.progress = curRadius
        binding.tvCornerRadiusValue.text = "${curRadius}dp"

        binding.sbCornerRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvCornerRadiusValue.text = "${progress}dp"
                if (fromUser) {
                    prefs.edit().putInt(KEY_POPUP_CORNER_RADIUS, progress).apply()
                    updateLivePreview()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnRadiusDec.setOnClickListener {
            val cur = prefs.getInt(KEY_POPUP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
            if (cur > 0) {
                val next = cur - 1
                prefs.edit().putInt(KEY_POPUP_CORNER_RADIUS, next).apply()
                binding.sbCornerRadius.progress = next
                binding.tvCornerRadiusValue.text = "${next}dp"
                updateLivePreview()
            }
        }

        binding.btnRadiusInc.setOnClickListener {
            val cur = prefs.getInt(KEY_POPUP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
            if (cur < 28) {
                val next = cur + 1
                prefs.edit().putInt(KEY_POPUP_CORNER_RADIUS, next).apply()
                binding.sbCornerRadius.progress = next
                binding.tvCornerRadiusValue.text = "${next}dp"
                updateLivePreview()
            }
        }
    }

    // =========================================================================
    // SECTION 2: ACTION MATRIX
    // =========================================================================
    private fun setupActionMatrix() {
        val homeActions = prefs.getStringSet(KEY_POPUP_ACTIONS_HOME, DEFAULT_ACTIONS_HOME)?.toMutableSet()
            ?: DEFAULT_ACTIONS_HOME.toMutableSet()
        val drawerActions = prefs.getStringSet(KEY_POPUP_ACTIONS_DRAWER, DEFAULT_ACTIONS_DRAWER)?.toMutableSet()
            ?: DEFAULT_ACTIONS_DRAWER.toMutableSet()

        fun bindAction(
            actionName: String,
            cbHome: CheckBox?,
            cbDrawer: CheckBox
        ) {
            if (cbHome != null) {
                cbHome.isChecked = actionName in homeActions
                cbHome.setOnCheckedChangeListener { _, isChecked ->
                    val current = prefs.getStringSet(KEY_POPUP_ACTIONS_HOME, DEFAULT_ACTIONS_HOME)?.toMutableSet()
                        ?: DEFAULT_ACTIONS_HOME.toMutableSet()
                    if (isChecked) current.add(actionName) else current.remove(actionName)
                    prefs.edit().putStringSet(KEY_POPUP_ACTIONS_HOME, current).apply()
                    updateLivePreview()
                }
            }

            cbDrawer.isChecked = actionName in drawerActions
            cbDrawer.setOnCheckedChangeListener { _, isChecked ->
                val current = prefs.getStringSet(KEY_POPUP_ACTIONS_DRAWER, DEFAULT_ACTIONS_DRAWER)?.toMutableSet()
                    ?: DEFAULT_ACTIONS_DRAWER.toMutableSet()
                if (isChecked) current.add(actionName) else current.remove(actionName)
                prefs.edit().putStringSet(KEY_POPUP_ACTIONS_DRAWER, current).apply()
            }
        }

        bindAction("Uninstall", binding.cbUninstallHome, binding.cbUninstallDrawer)
        bindAction("Play Store", binding.cbPlayStoreHome, binding.cbPlayStoreDrawer)
        bindAction("Force stop", binding.cbForceStopHome, binding.cbForceStopDrawer)
        bindAction("Relaunch", binding.cbRelaunchHome, binding.cbRelaunchDrawer)
        bindAction("Save APK", binding.cbSaveApkHome, binding.cbSaveApkDrawer)
        bindAction("Hide", null, binding.cbHideDrawer)
    }

    // =========================================================================
    // SECTION 3: LIVE PREVIEW UPDATE
    // =========================================================================
    private fun updateLivePreview() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val radiusDp = prefs.getInt(KEY_POPUP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
        val density = resources.displayMetrics.density
        val radiusPx = radiusDp * density

        val popupColor = prefs.getInt(KEY_POPUP_COLOR, DEFAULT_POPUP_COLOR)
        val textColor = prefs.getInt(KEY_POPUP_TEXT_COLOR, Color.WHITE)
        val transparency = prefs.getInt(KEY_POPUP_TRANSPARENCY, 0).coerceIn(0, 100)
        val alpha255 = (((100 - transparency) * 255) / 100).coerceIn(0, 255)
        val groupShortcuts = prefs.getBoolean(KEY_POPUP_GROUP_SHORTCUTS, false)

        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(ColorUtils.setAlphaComponent(popupColor, alpha255))
            setStroke((1 * density).toInt().coerceAtLeast(1), resolved.cardStroke)
        }
        binding.layoutPreviewPopupBubble.background = bgDrawable

        listOf(
            binding.ivPreviewActionRemove,
            binding.ivPreviewActionWidgets,
            binding.ivPreviewActionInfo,
            binding.ivPreviewActionEdit
        ).forEach { it.setColorFilter(textColor) }

        if (groupShortcuts) {
            val shortcutBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 8 * density
                setColor(Color.parseColor("#18FFFFFF"))
            }
            binding.layoutPreviewShortcuts.background = shortcutBg
            val padH = (8 * density).toInt()
            val padV = (8 * density).toInt()
            binding.layoutPreviewShortcuts.setPadding(padH, padV, padH, padV)
        } else {
            binding.layoutPreviewShortcuts.background = null
            binding.layoutPreviewShortcuts.setPadding(0, 0, 0, 0)
        }
    }
}
