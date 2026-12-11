package com.example.launcherai.ui

import android.app.Dialog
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
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import com.example.launcherai.data.appdata.ResolvedStyle
import android.view.LayoutInflater
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.databinding.ActivityLookFeelSettingsBinding
import com.example.launcherai.icons.IconPackManager

class LookFeelSettingsActivity : BaseActivity<ActivityLookFeelSettingsBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityLookFeelSettingsBinding {
        return ActivityLookFeelSettingsBinding.inflate(inflater)
    }

    private lateinit var prefs: SharedPreferences
    private var activePopup: PopupWindow? = null
    private var activeDialog: Dialog? = null

    companion object {
        const val PREFS_NAME = "workspace_prefs"

        const val KEY_SELECTED_ICON_PACK = "key_selected_icon_pack"
        const val KEY_ICON_SHAPE = "key_icon_shape"
        const val KEY_ICON_SIZE_PERCENT = "key_icon_size_percent"
        const val KEY_RESHAPE_LEGACY_ICONS = "key_reshape_legacy_icons"
        const val KEY_ICON_SHADOW = "key_icon_shadow"
        const val KEY_ADAPTIVE_ICON_ANIMATIONS = "key_adaptive_icon_animations"
        const val KEY_ANDROID_71_ICONS = "key_android_71_icons"

        const val KEY_SCREEN_ROTATION_ENABLED = "key_screen_rotation_enabled"
        const val KEY_SCREEN_ORIENTATION_MODE = "key_screen_orientation_mode"
        const val KEY_APP_ANIMATION = "key_app_animation"
        const val KEY_DISABLE_ANIMATIONS = "key_disable_animations"

        const val KEY_POPUP_ITEMS = "key_popup_items"
        const val KEY_DROP_TARGETS = "key_drop_targets"
        const val KEY_SHOW_UNDO_BAR = "key_show_undo_bar"

        const val KEY_SHOW_NOTIFICATION_BAR = "key_show_notification_bar"
        const val KEY_TRANSPARENT_NOTIFICATION_BAR = "key_transparent_notification_bar"
        const val KEY_TRANSPARENT_NAVIGATION_BAR = "key_transparent_navigation_bar"
        const val KEY_DARK_STATUS_ICONS = "key_dark_status_icons"

        const val DEFAULT_SHAPE = "Round"
        const val DEFAULT_ICON_SIZE_PERCENT = 125
        const val MIN_ICON_SIZE = 80
        const val MAX_ICON_SIZE = 150

        val DEFAULT_POPUP_ITEMS = setOf("App info", "Edit", "Remove", "Uninstall")
    }

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        binding.btnBack.setOnClickListener {
            InterManager.updateCount()
            finish() }

        loadBanner()
        applyTheme()
        setupIconStyle()
        setupScreenAndTransitions()
        setupPopupMenuAndDesktop()
        setupNotificationBar()
        updateSubtitles()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        updateSubtitles()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        activeDialog?.dismiss()
        activeDialog = null
        super.onDestroy()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.accent)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        val cards = listOf(
            binding.rowIconStyle,
            binding.rowScreenRotation,
            binding.rowAppAnimation,
            binding.rowPopupMenu,
            binding.rowDropTargets,
            binding.rowUndoBar,
            binding.rowDisableAnimations,
            binding.rowShowNotificationBar,
            binding.rowTransparentNotificationBar,
            binding.rowTransparentNavigationBar,
            binding.rowDarkIcons
        )
        cards.forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        // Titles
        listOf(
            binding.tvIconStyleTitle,
            binding.tvScreenRotationTitle,
            binding.tvAppAnimationTitle,
            binding.tvPopupMenuTitle,
            binding.tvDropTargetsTitle,
            binding.tvUndoBarTitle,
            binding.tvDisableAnimationsTitle,
            binding.tvNotificationBarSectionTitle,
            binding.tvShowNotificationBarTitle,
            binding.tvTransparentNotificationTitle,
            binding.tvTransparentNavigationTitle,
            binding.tvDarkIconsTitle
        ).forEach { it.setTextColor(resolved.textPrimary) }

        // Subtitles / descriptions
        listOf(
            binding.tvIconStyleSubtitle,
            binding.tvScreenRotationSubtitle,
            binding.tvAppAnimationSubtitle,
            binding.tvDropTargetsDesc,
            binding.tvUndoBarDesc,
            binding.tvShowNotificationBarDesc,
            binding.tvTransparentNotificationDesc,
            binding.tvTransparentNavigationDesc,
            binding.tvDarkIconsDesc
        ).forEach { it.setTextColor(resolved.textSecondary) }

        binding.btnScreenRotationMenu.setColorFilter(resolved.accent)

        // Switches
        listOf(
            binding.swScreenRotation,
            binding.swDropTargets,
            binding.swUndoBar,
            binding.swDisableAnimations,
            binding.swShowNotificationBar
        ).forEach { sw ->
            sw.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
        }

        // Checkboxes
        listOf(
            binding.cbTransparentNotificationBar,
            binding.cbTransparentNavigationBar
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        // Dropdown pill
        binding.tvScreenOrientationDropdown.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvScreenOrientationDropdown.setTextColor(resolved.textPrimary)
        binding.tvDarkIconsSubtitle.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvDarkIconsSubtitle.setTextColor(resolved.textPrimary)
    }

    // =========================================================================
    // SECTION 1: ICON STYLE
    // =========================================================================
    private fun setupIconStyle() {
        binding.rowIconStyle.setOnClickListener {
            openActivityWithInter(Intent(this, IconStyleActivity::class.java))
        }
    }

    private fun showIconStyleDialog() {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp)
        val rowPadH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp)
        val rowPadV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._10sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._9sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        val tvTitle = TextView(this).apply {
            text = getString(R.string.look_feel_icon_style_title)
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            setPadding(0, 0, 0, gap)
        }
        container.addView(tvTitle)

        // Icon theme row
        val selectedPkg = prefs.getString(KEY_SELECTED_ICON_PACK, "") ?: ""
        val iconPacks = IconPackManager.getInstalledIconPacks(this)
        val themeName = iconPacks.find { it.packageName == selectedPkg }?.label ?: "System"

        val rowTheme = createDialogOptionRow(resolved, "Icon theme", themeName, rowPadH, rowPadV, gap) {
            activeDialog?.dismiss()
            showIconThemeDialog()
        }
        container.addView(rowTheme)

        // Icon shape row
        val currentShape = prefs.getString(KEY_ICON_SHAPE, DEFAULT_SHAPE) ?: DEFAULT_SHAPE
        val rowShape = createDialogOptionRow(resolved, "Icon shape", currentShape, rowPadH, rowPadV, gap) {
            activeDialog?.dismiss()
            showIconShapeDialog()
        }
        container.addView(rowShape)

        // Icon size SeekBar row
        val sizeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
            background = SettingsCardStyleHelper.createCardBackground(this@LookFeelSettingsActivity, resolved)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        }
        val sizeHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tvSizeLabel = TextView(this).apply {
            text = "Icon size"
            textSize = 14f
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val curSize = prefs.getInt(KEY_ICON_SIZE_PERCENT, DEFAULT_ICON_SIZE_PERCENT)
        val tvSizeVal = TextView(this).apply {
            text = "$curSize%"
            textSize = 13f
            setTextColor(resolved.textSecondary)
        }
        sizeHeader.addView(tvSizeLabel)
        sizeHeader.addView(tvSizeVal)
        sizeCard.addView(sizeHeader)

        val sbSize = SeekBar(this).apply {
            max = MAX_ICON_SIZE - MIN_ICON_SIZE
            progress = (curSize - MIN_ICON_SIZE).coerceIn(0, MAX_ICON_SIZE - MIN_ICON_SIZE)
            progressDrawable = ContextCompat.getDrawable(this@LookFeelSettingsActivity, R.drawable.seekbar_track_cyan)
            thumb = ContextCompat.getDrawable(this@LookFeelSettingsActivity, R.drawable.seekbar_thumb_cyan)
            splitTrack = false
            progressTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
            setPadding(0, (8 * density).toInt(), 0, 0)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val size = MIN_ICON_SIZE + progress
                    tvSizeVal.text = "$size%"
                    if (fromUser) {
                        prefs.edit().putInt(KEY_ICON_SIZE_PERCENT, size).apply()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        sizeCard.addView(sbSize)
        container.addView(sizeCard)

        // Reshape legacy icons switch
        val rowReshape = createDialogSwitchRow(
            resolved,
            "Reshape legacy icons",
            prefs.getBoolean(KEY_RESHAPE_LEGACY_ICONS, true),
            rowPadH,
            rowPadV,
            gap
        ) { checked ->
            prefs.edit().putBoolean(KEY_RESHAPE_LEGACY_ICONS, checked).apply()
        }
        container.addView(rowReshape)

        // Icon shadow switch
        val rowShadow = createDialogSwitchRow(
            resolved,
            "Icon shadow",
            prefs.getBoolean(KEY_ICON_SHADOW, true),
            rowPadH,
            rowPadV,
            gap
        ) { checked ->
            prefs.edit().putBoolean(KEY_ICON_SHADOW, checked).apply()
        }
        container.addView(rowShadow)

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
            ).apply {
                gravity = Gravity.END
                topMargin = (4 * density).toInt()
            }
        }
        container.addView(btnOk)

        val dialog = buildThemedDialog(container)
        btnOk.setOnClickListener { dialog.dismiss() }
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showIconThemeDialog() {
        val iconPacks = IconPackManager.getInstalledIconPacks(this)
        val selectedPkg = prefs.getString(KEY_SELECTED_ICON_PACK, "") ?: ""
        val currentLabel = iconPacks.find { it.packageName == selectedPkg }?.label
            ?: iconPacks.firstOrNull()?.label.orEmpty()
        val labels = iconPacks.map { it.label }.toTypedArray()

        showSingleChoiceDialog("Icon theme", labels, currentLabel) { chosenLabel ->
            val chosen = iconPacks.find { it.label == chosenLabel } ?: return@showSingleChoiceDialog
            prefs.edit().putString(KEY_SELECTED_ICON_PACK, chosen.packageName).apply()
            updateSubtitles()
            Toast.makeText(this, "Icon theme: ${chosen.label}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showMoreShapesDialog() {
        val moreDialog = MoreShapesDialogFragment.newInstance()
        moreDialog.onShapeSelectedListener = { chosen ->
            prefs.edit().putString(KEY_ICON_SHAPE, chosen).apply()
            updateSubtitles()
        }
        moreDialog.show(supportFragmentManager, MoreShapesDialogFragment.TAG)
    }

    private fun showIconShapeDialog() {
        val shapes = arrayOf("Round", "Squircle", "Rounded square", "Flower", "Teardrop", "More shapes...")
        val currentShape = prefs.getString(KEY_ICON_SHAPE, DEFAULT_SHAPE) ?: DEFAULT_SHAPE
        showSingleChoiceDialog("Icon shape", shapes, currentShape) { chosen ->
            if (chosen == "More shapes...") {
                showMoreShapesDialog()
            } else {
                prefs.edit().putString(KEY_ICON_SHAPE, chosen).apply()
                updateSubtitles()
            }
        }
    }

    // =========================================================================
    // SECTION 2: SCREEN & TRANSITIONS
    // =========================================================================
    private fun isForcedOrientationMode(mode: String?): Boolean {
        return mode.equals("Force portrait", ignoreCase = true) ||
            mode.equals("Force landscape", ignoreCase = true)
    }

    private fun setupScreenAndTransitions() {
        val isRotationEnabled = prefs.getBoolean(KEY_SCREEN_ROTATION_ENABLED, false)
        binding.swScreenRotation.isChecked = isRotationEnabled
        binding.swScreenRotation.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit()
                .putBoolean(KEY_SCREEN_ROTATION_ENABLED, isChecked)
                .putString(KEY_SCREEN_ORIENTATION_MODE, if (isChecked) "Auto rotate (Sensor)" else "Default")
                .apply()
            updateSubtitles()
        }

        binding.rowScreenRotation.setOnClickListener {
            val currentMode = prefs.getString(KEY_SCREEN_ORIENTATION_MODE, "Default")
            if (isForcedOrientationMode(currentMode)) {
                showFullScreenOrientationMenu(binding.tvScreenOrientationDropdown)
            } else {
                binding.swScreenRotation.toggle()
            }
        }

        binding.tvScreenOrientationDropdown.setOnClickListener {
            showFullScreenOrientationMenu(binding.tvScreenOrientationDropdown)
        }

        binding.btnScreenRotationMenu.setOnClickListener {
            val options = arrayOf(
                getString(R.string.look_feel_orientation_force_portrait),
                getString(R.string.look_feel_orientation_force_landscape)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.btnScreenRotationMenu, options) { chosen ->
                val isLandscape = chosen.equals(getString(R.string.look_feel_orientation_force_landscape), ignoreCase = true)
                prefs.edit()
                    .putString(KEY_SCREEN_ORIENTATION_MODE, if (isLandscape) "Force landscape" else "Force portrait")
                    .putBoolean(KEY_SCREEN_ROTATION_ENABLED, isLandscape)
                    .apply()
                updateSubtitles()
            }
        }

        binding.rowAppAnimation.setOnClickListener {
            showAppAnimationDialog()
        }

        binding.swDisableAnimations.isChecked = prefs.getBoolean(KEY_DISABLE_ANIMATIONS, false)
        binding.swDisableAnimations.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_DISABLE_ANIMATIONS, isChecked).apply()
            updateSubtitles()
        }
        binding.rowDisableAnimations.setOnClickListener { binding.swDisableAnimations.toggle() }
    }

    private fun openActivityWithInter(intent: Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    // =========================================================================
    // SECTION 3: POPUP MENU & DESKTOP BEHAVIOR
    // =========================================================================
    private fun setupPopupMenuAndDesktop() {
        binding.rowPopupMenu.setOnClickListener {
            openActivityWithInter(Intent(this, PopupMenuSettingsActivity::class.java))
        }

        binding.swDropTargets.isChecked = prefs.getBoolean(KEY_DROP_TARGETS, true)
        binding.swDropTargets.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_DROP_TARGETS, isChecked).apply()
        }
        binding.rowDropTargets.setOnClickListener { binding.swDropTargets.toggle() }

        binding.swUndoBar.isChecked = prefs.getBoolean(KEY_SHOW_UNDO_BAR, true)
        binding.swUndoBar.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_UNDO_BAR, isChecked).apply()
        }
        binding.rowUndoBar.setOnClickListener { binding.swUndoBar.toggle() }
    }

    // =========================================================================
    // SECTION 4: NOTIFICATION BAR & SYSTEM BARS
    // =========================================================================
    private fun setupNotificationBar() {
        binding.swShowNotificationBar.isChecked = prefs.getBoolean(KEY_SHOW_NOTIFICATION_BAR, true)
        binding.swShowNotificationBar.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_NOTIFICATION_BAR, isChecked).apply()
        }
        binding.rowShowNotificationBar.setOnClickListener { binding.swShowNotificationBar.toggle() }

        binding.cbTransparentNotificationBar.isChecked = prefs.getBoolean(KEY_TRANSPARENT_NOTIFICATION_BAR, true)
        binding.cbTransparentNotificationBar.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_TRANSPARENT_NOTIFICATION_BAR, isChecked).apply()
        }
        binding.rowTransparentNotificationBar.setOnClickListener { binding.cbTransparentNotificationBar.toggle() }

        binding.cbTransparentNavigationBar.isChecked = prefs.getBoolean(KEY_TRANSPARENT_NAVIGATION_BAR, true)
        binding.cbTransparentNavigationBar.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_TRANSPARENT_NAVIGATION_BAR, isChecked).apply()
        }
        binding.rowTransparentNavigationBar.setOnClickListener { binding.cbTransparentNavigationBar.toggle() }

        binding.rowDarkIcons.setOnClickListener {
            val options = arrayOf(
                getString(R.string.look_feel_dark_icons_off),
                getString(R.string.look_feel_dark_icons_on),
                getString(R.string.look_feel_dark_icons_auto)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.tvDarkIconsSubtitle, options) { chosen ->
                val stored = when (chosen) {
                    getString(R.string.look_feel_dark_icons_on) -> "Dark icons"
                    getString(R.string.look_feel_dark_icons_auto) -> "Auto"
                    else -> "Light icons"
                }
                prefs.edit().putString(KEY_DARK_STATUS_ICONS, stored).apply()
                updateSubtitles()
            }
        }
    }

    private fun showAppAnimationDialog() {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val dialogView = layoutInflater.inflate(R.layout.dialog_app_animation, null)
        val card = dialogView.findViewById<LinearLayout>(R.id.cardAppAnimationDialog)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvAppAnimationDialogTitle)
        val container = dialogView.findViewById<LinearLayout>(R.id.containerAppAnimationOptions)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnAppAnimationCancel)
        val btnOk = dialogView.findViewById<TextView>(R.id.btnAppAnimationOk)

        card.background = createOpaqueDialogBackground(resolved)
        tvTitle.setTextColor(resolved.textPrimary)

        val btnRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
        val btnStrokePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp)
        val accentFill = resolved.accent
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(ColorUtils.setAlphaComponent(accentFill, 32))
            setStroke(btnStrokePx, accentFill)
        }
        btnCancel.setTextColor(resolved.textPrimary)

        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(accentFill)
        }
        btnOk.setTextColor(ContextCompat.getColor(this, R.color.white))

        val options = listOf(
            "System" to getString(R.string.look_feel_anim_system),
            "Adaptive icon" to getString(R.string.look_feel_anim_adaptive_icon),
            "Circle" to getString(R.string.look_feel_anim_circle),
            "Reveal" to getString(R.string.look_feel_anim_reveal),
            "Slide up" to getString(R.string.look_feel_anim_slide_up),
            "Zoom" to getString(R.string.look_feel_anim_zoom),
            "Blink" to getString(R.string.look_feel_anim_blink),
            "Slide left" to getString(R.string.look_feel_anim_slide_left)
        )

        val storedRaw = prefs.getString(KEY_APP_ANIMATION, "System") ?: "System"
        var selectedKey = if (storedRaw.equals("System default", ignoreCase = true)) "System" else storedRaw
        if (options.none { it.first.equals(selectedKey, ignoreCase = true) }) {
            selectedKey = "System"
        }

        val density = resources.displayMetrics.density
        val rowPadV = (7 * density).toInt()
        val radioSize = (20 * density).toInt()
        val poppinsMedium = androidx.core.content.res.ResourcesCompat.getFont(this, R.font.poppins_medium)
        val radioViews = mutableListOf<Pair<String, ImageView>>()

        fun updateRadioStates() {
            radioViews.forEach { (key, iv) ->
                val isSelected = key.equals(selectedKey, ignoreCase = true)
                iv.setImageResource(
                    if (isSelected) R.drawable.ic_radio_selected_cyan else R.drawable.ic_radio_unselected
                )
                if (isSelected) {
                    iv.setColorFilter(resolved.accent)
                } else {
                    iv.clearColorFilter()
                }
            }
        }

        options.forEach { (key, label) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, rowPadV, 0, rowPadV)
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            val tvLabel = TextView(this).apply {
                text = label
                textSize = 15f
                typeface = poppinsMedium
                includeFontPadding = false
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val ivRadio = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(radioSize, radioSize)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            row.addView(tvLabel)
            row.addView(ivRadio)
            row.setOnClickListener {
                selectedKey = key
                updateRadioStates()
            }
            radioViews.add(key to ivRadio)
            container.addView(row)
        }
        updateRadioStates()

        val dialog = buildThemedDialog(dialogView)
        btnCancel.setOnClickListener { dialog.dismiss() }
        btnOk.setOnClickListener {
            prefs.edit().putString(KEY_APP_ANIMATION, selectedKey).apply()
            updateSubtitles()
            dialog.dismiss()
        }
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showFullScreenOrientationMenu(anchor: View) {
        val options = arrayOf(
            getString(R.string.look_feel_orientation_default),
            getString(R.string.look_feel_orientation_auto_rotate),
            getString(R.string.look_feel_orientation_force_portrait_menu),
            getString(R.string.look_feel_orientation_force_landscape)
        )
        activePopup?.dismiss()
        activePopup = SetupDropdownPopup.show(this, anchor, options) { chosen ->
            when {
                chosen.equals(getString(R.string.look_feel_orientation_default), ignoreCase = true) -> {
                    prefs.edit()
                        .putString(KEY_SCREEN_ORIENTATION_MODE, "Default")
                        .putBoolean(KEY_SCREEN_ROTATION_ENABLED, false)
                        .apply()
                }
                chosen.equals(getString(R.string.look_feel_orientation_auto_rotate), ignoreCase = true) -> {
                    prefs.edit()
                        .putString(KEY_SCREEN_ORIENTATION_MODE, "Auto rotate (Sensor)")
                        .putBoolean(KEY_SCREEN_ROTATION_ENABLED, true)
                        .apply()
                }
                chosen.equals(getString(R.string.look_feel_orientation_force_portrait_menu), ignoreCase = true) -> {
                    prefs.edit()
                        .putString(KEY_SCREEN_ORIENTATION_MODE, "Force portrait")
                        .putBoolean(KEY_SCREEN_ROTATION_ENABLED, false)
                        .apply()
                }
                chosen.equals(getString(R.string.look_feel_orientation_force_landscape), ignoreCase = true) -> {
                    prefs.edit()
                        .putString(KEY_SCREEN_ORIENTATION_MODE, "Force landscape")
                        .putBoolean(KEY_SCREEN_ROTATION_ENABLED, true)
                        .apply()
                }
            }
            updateSubtitles()
        }
    }

    // =========================================================================
    // UI REFRESH & THEMED DIALOG HELPERS
    // =========================================================================
    private fun updateSubtitles() {
        val currentMode = prefs.getString(KEY_SCREEN_ORIENTATION_MODE, "Default") ?: "Default"
        val isForced = isForcedOrientationMode(currentMode)
        if (isForced) {
            binding.tvScreenRotationTitle.text = getString(R.string.look_feel_screen_orientation_title)
            binding.tvScreenRotationSubtitle.visibility = View.GONE
            binding.btnScreenRotationMenu.visibility = View.GONE
            binding.swScreenRotation.visibility = View.GONE
            binding.tvScreenOrientationDropdown.visibility = View.VISIBLE
            binding.tvScreenOrientationDropdown.text =
                if (currentMode.equals("Force landscape", ignoreCase = true)) {
                    getString(R.string.look_feel_orientation_force_landscape)
                } else {
                    getString(R.string.look_feel_orientation_force_portrait)
                }
        } else {
            binding.tvScreenRotationTitle.text = getString(R.string.look_feel_rotation_title)
            binding.tvScreenRotationSubtitle.visibility = View.VISIBLE
            binding.btnScreenRotationMenu.visibility = View.VISIBLE
            binding.swScreenRotation.visibility = View.VISIBLE
            binding.tvScreenOrientationDropdown.visibility = View.GONE
            val isRotationEnabled = prefs.getBoolean(KEY_SCREEN_ROTATION_ENABLED, false)
            if (binding.swScreenRotation.isChecked != isRotationEnabled) {
                binding.swScreenRotation.isChecked = isRotationEnabled
            }
        }

        val isAnimDisabled = prefs.getBoolean(KEY_DISABLE_ANIMATIONS, false)
        binding.rowAppAnimation.alpha = if (isAnimDisabled) 0.5f else 1.0f
        binding.rowAppAnimation.isEnabled = !isAnimDisabled

        val storedDarkIcons = prefs.getString(KEY_DARK_STATUS_ICONS, "Light icons") ?: "Light icons"
        binding.tvDarkIconsSubtitle.text = when {
            storedDarkIcons.equals("Dark icons", ignoreCase = true) ||
                storedDarkIcons.equals("On", ignoreCase = true) -> getString(R.string.look_feel_dark_icons_on)
            storedDarkIcons.equals("Auto", ignoreCase = true) -> getString(R.string.look_feel_dark_icons_auto)
            else -> getString(R.string.look_feel_dark_icons_off)
        }
    }

    private fun createDialogOptionRow(
        resolved: ResolvedStyle,
        label: String,
        value: String,
        padH: Int,
        padV: Int,
        bottomMarginPx: Int,
        onClick: () -> Unit
    ): LinearLayout {
        val density = resources.displayMetrics.density
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = SettingsCardStyleHelper.createCardBackground(this@LookFeelSettingsActivity, resolved)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = bottomMarginPx }

            addView(TextView(this@LookFeelSettingsActivity).apply {
                text = label
                textSize = 14f
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            addView(TextView(this@LookFeelSettingsActivity).apply {
                text = value
                textSize = 12f
                setTextColor(resolved.textPrimary)
                background = SettingsCardStyleHelper.createDropdownPillBackground(this@LookFeelSettingsActivity, resolved)
                setPadding((10 * density).toInt(), (5 * density).toInt(), (10 * density).toInt(), (5 * density).toInt())
            })
            setOnClickListener { onClick() }
        }
    }

    private fun createDialogSwitchRow(
        resolved: ResolvedStyle,
        label: String,
        initialChecked: Boolean,
        padH: Int,
        padV: Int,
        bottomMarginPx: Int,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = SettingsCardStyleHelper.createCardBackground(this@LookFeelSettingsActivity, resolved)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = bottomMarginPx }

            addView(TextView(this@LookFeelSettingsActivity).apply {
                text = label
                textSize = 14f
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            val sw = Switch(this@LookFeelSettingsActivity).apply {
                isChecked = initialChecked
                trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this@LookFeelSettingsActivity, resolved.accent)
                thumbDrawable = ContextCompat.getDrawable(this@LookFeelSettingsActivity, R.drawable.bg_switch_thumb_cyan)
                setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
            }
            addView(sw)
            setOnClickListener { sw.toggle() }
        }
    }

    private fun showSingleChoiceDialog(
        title: String,
        options: Array<String>,
        current: String,
        onSelected: (String) -> Unit
    ) {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp)
        val rowPadH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)
        val rowPadV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._11sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._9sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        val tvTitle = TextView(this).apply {
            text = title
            textSize = 17f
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
                setPadding(rowPadH, rowPadV, rowPadH, rowPadV)
                background = SettingsCardStyleHelper.createCardBackground(this@LookFeelSettingsActivity, resolved)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = gap }
            }
            val tvOption = TextView(this).apply {
                text = option
                textSize = 14f
                setTextColor(if (isSelected) resolved.accent else resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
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
                dialogRef?.dismiss()
                onSelected(option)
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
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun buildThemedDialog(contentView: View): Dialog {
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
            }
            setContentView(contentView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                activeDialog = null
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

    private fun loadBanner() {
        AdPresenter.loadBannerAll(this, binding.banner)
    }
    override fun onBackPressed() {
        super.onBackPressed()
        InterManager.updateCount()
        finish()
    }
}
