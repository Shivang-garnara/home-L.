package com.example.launcherai.ui

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.CheckBox
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityPopupMenuSettingsBinding

/**
 * Popup Menu Settings screen matching Nova Launcher Look & Feel -> Popup Menu design.
 * Features:
 * - Wallpaper background preview with dynamic floating popup menu bubble
 * - Custom card options: Color, Disable animations, Visually group shortcuts, Corner radius
 * - Complete Action Matrix (Home vs Drawer checkboxes) with custom cyan rounded checkboxes
 */
class PopupMenuSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPopupMenuSettingsBinding
    private lateinit var prefs: SharedPreferences

    companion object {
        const val PREFS_NAME = "look_feel_prefs"
        const val KEY_POPUP_CARD_BG = "key_popup_card_bg"
        const val KEY_POPUP_CARD_BG_COLOR = "key_popup_card_bg_color"
        const val KEY_POPUP_GROUP_SHORTCUTS = "key_popup_group_shortcuts"
        const val KEY_POPUP_CORNER_RADIUS = "key_popup_corner_radius"
        const val KEY_POPUP_ACTIONS_HOME = "key_popup_actions_home"
        const val KEY_POPUP_ACTIONS_DRAWER = "key_popup_actions_drawer"
        const val KEY_DISABLE_ANIMATIONS = "key_disable_animations"

        const val DEFAULT_CORNER_RADIUS_DP = 14

        val DEFAULT_ACTIONS_HOME = setOf(
            "Uninstall",
            "Play Store",
            "Close app",
            "Relaunch",
            "Save APK",
            "Hide"
        )

        val DEFAULT_ACTIONS_DRAWER = setOf(
            "Uninstall",
            "Play Store",
            "Close app",
            "Relaunch",
            "Save APK",
            "Hide"
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(this, isLightTheme = false, transparentBars = false, hideNavigationBar = true)
        binding = ActivityPopupMenuSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        SystemBarHelper.applyEdgeToEdgeInsets(binding.root, binding.appBar)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        setupHeader()
        setupControls()
        setupActionMatrix()
        updateLivePreview()
    }

    private fun setupHeader() {
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun setupControls() {
        // Color Picker Row
        binding.rowColor.setOnClickListener {
            val currentColor = prefs.getInt(
                KEY_POPUP_CARD_BG_COLOR,
                ContextCompat.getColor(this, R.color.setup_card_bg)
            )
            val picker = NovaColorPickerBottomSheet.newInstance(
                title = "Popup Menu Color",
                initialColor = currentColor,
                defaultColor = ContextCompat.getColor(this, R.color.setup_card_bg)
            ) { selectedColor ->
                prefs.edit().putInt(KEY_POPUP_CARD_BG_COLOR, selectedColor).apply()
                updateLivePreview()
            }
            picker.show(supportFragmentManager, NovaColorPickerBottomSheet.TAG)
        }

        // Disable Animations Toggle
        val workspacePrefs = getSharedPreferences(LookFeelSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        binding.swDisableAnimations.isChecked = workspacePrefs.getBoolean(KEY_DISABLE_ANIMATIONS, false)
        binding.swDisableAnimations.setOnCheckedChangeListener { _, isChecked ->
            workspacePrefs.edit().putBoolean(KEY_DISABLE_ANIMATIONS, isChecked).apply()
            prefs.edit().putBoolean(KEY_DISABLE_ANIMATIONS, isChecked).apply()
        }
        binding.rowDisableAnimations.setOnClickListener {
            binding.swDisableAnimations.toggle()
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
        val curRadius = prefs.getInt(KEY_POPUP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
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

    private fun setupActionMatrix() {
        val homeActions = prefs.getStringSet(KEY_POPUP_ACTIONS_HOME, DEFAULT_ACTIONS_HOME)?.toMutableSet()
            ?: DEFAULT_ACTIONS_HOME.toMutableSet()
        val drawerActions = prefs.getStringSet(KEY_POPUP_ACTIONS_DRAWER, DEFAULT_ACTIONS_DRAWER)?.toMutableSet()
            ?: DEFAULT_ACTIONS_DRAWER.toMutableSet()

        fun bindAction(
            actionName: String,
            cbHome: CheckBox,
            cbDrawer: CheckBox
        ) {
            cbHome.isChecked = actionName in homeActions
            cbDrawer.isChecked = actionName in drawerActions

            cbHome.setOnCheckedChangeListener { _, isChecked ->
                val current = prefs.getStringSet(KEY_POPUP_ACTIONS_HOME, DEFAULT_ACTIONS_HOME)?.toMutableSet()
                    ?: DEFAULT_ACTIONS_HOME.toMutableSet()
                if (isChecked) current.add(actionName) else current.remove(actionName)
                prefs.edit().putStringSet(KEY_POPUP_ACTIONS_HOME, current).apply()
            }

            cbDrawer.setOnCheckedChangeListener { _, isChecked ->
                val current = prefs.getStringSet(KEY_POPUP_ACTIONS_DRAWER, DEFAULT_ACTIONS_DRAWER)?.toMutableSet()
                    ?: DEFAULT_ACTIONS_DRAWER.toMutableSet()
                if (isChecked) current.add(actionName) else current.remove(actionName)
                prefs.edit().putStringSet(KEY_POPUP_ACTIONS_DRAWER, current).apply()
            }
        }

        bindAction("Uninstall", binding.cbUninstallHome, binding.cbUninstallDrawer)
        bindAction("Play Store", binding.cbPlayStoreHome, binding.cbPlayStoreDrawer)
        bindAction("Close app", binding.cbCloseAppHome, binding.cbCloseAppDrawer)
        bindAction("Relaunch", binding.cbRelaunchHome, binding.cbRelaunchDrawer)
        bindAction("Save APK", binding.cbSaveApkHome, binding.cbSaveApkDrawer)
        bindAction("Hide", binding.cbHideHome, binding.cbHideDrawer)
    }

    private fun updateLivePreview() {
        val radiusDp = prefs.getInt(KEY_POPUP_CORNER_RADIUS, DEFAULT_CORNER_RADIUS_DP)
        val density = resources.displayMetrics.density
        val radiusPx = radiusDp * density

        val defaultCardBg = ContextCompat.getColor(this, R.color.setup_card_bg)
        val cardColor = prefs.getInt(KEY_POPUP_CARD_BG_COLOR, defaultCardBg)
        val strokeColor = ContextCompat.getColor(this, R.color.setup_card_stroke)

        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(cardColor)
            setStroke((1 * density).toInt(), strokeColor)
        }
        binding.layoutPreviewPopupBubble.background = bgDrawable

        val groupShortcuts = prefs.getBoolean(KEY_POPUP_GROUP_SHORTCUTS, false)
        if (groupShortcuts) {
            val shortcutBg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 6 * density
                setColor(Color.parseColor("#1AFFFFFF"))
            }
            binding.layoutPreviewShortcuts.background = shortcutBg
            binding.layoutPreviewShortcuts.setPadding(
                (6 * density).toInt(),
                (6 * density).toInt(),
                (6 * density).toInt(),
                (6 * density).toInt()
            )
        } else {
            binding.layoutPreviewShortcuts.background = null
            binding.layoutPreviewShortcuts.setPadding(0, 0, 0, 0)
        }
    }
}
