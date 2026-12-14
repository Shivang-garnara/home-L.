package com.example.launcherai.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.PopupWindow
import android.widget.SeekBar
import android.view.LayoutInflater
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.databinding.ActivityFeedPageSettingsBinding

class FeedPageSettingsActivity : BaseActivity<ActivityFeedPageSettingsBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityFeedPageSettingsBinding {
        return ActivityFeedPageSettingsBinding.inflate(inflater)
    }

    private var activePopup: PopupWindow? = null

    private val prefs by lazy {
        getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
    }

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer
        )


        loadBanner()
        binding.btnBack.setOnClickListener {
            InterManager.updateCount()
            finish() }
        applyTheme()

        // Show before first page
        val showBefore = prefs.getBoolean(KEY_FEED_SHOW_BEFORE_FIRST, true)
        binding.switchShowBeforeFirstPage.isChecked = showBefore
        binding.rowShowBeforeFirstPage.setOnClickListener {
            binding.switchShowBeforeFirstPage.toggle()
        }
        binding.switchShowBeforeFirstPage.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_SHOW_BEFORE_FIRST, isChecked).apply()
        }

        // Colors -> DockColorActivity (FEED_PAGE)
        binding.rowFeedColors.setOnClickListener {
            openActivityWithInter(
                DockColorActivity.createIntent(this, DockColorActivity.ColorTarget.FEED_PAGE)
            )
        }

        // Frequently used apps
        binding.switchFrequentApps.isChecked = prefs.getBoolean(KEY_FEED_FREQUENT_APPS, true)
        binding.rowFrequentApps.setOnClickListener { binding.switchFrequentApps.toggle() }
        binding.btnFrequentAppsGear.setOnClickListener { showFrequentAppsGridDialog() }
        binding.switchFrequentApps.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_FREQUENT_APPS, isChecked).apply()
        }

        // Frequently used shortcuts
        val freqShortcuts = prefs.getBoolean(KEY_FEED_FREQUENT_SHORTCUTS, true)
        binding.switchFrequentShortcuts.isChecked = freqShortcuts
        binding.layoutSuggestedRows.alpha = if (freqShortcuts) 1.0f else 0.5f
        binding.rowFrequentShortcuts.setOnClickListener { binding.switchFrequentShortcuts.toggle() }
        binding.switchFrequentShortcuts.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_FREQUENT_SHORTCUTS, isChecked).apply()
            binding.layoutSuggestedRows.alpha = if (isChecked) 1.0f else 0.5f
        }

        // Suggested shortcuts rows (1..4)
        val rows = prefs.getInt(KEY_FEED_SHORTCUT_ROWS, 1).coerceIn(1, 4)
        binding.seekSuggestedRows.progress = rows - 1
        binding.tvSuggestedRowsValue.text = "$rows ${getString(R.string.rows)}"
        binding.btnRowsMinus.setOnClickListener {
            val cur = prefs.getInt(KEY_FEED_SHORTCUT_ROWS, 1).coerceIn(1, 4)
            updateSuggestedRows((cur - 1).coerceIn(1, 4))
        }
        binding.btnRowsPlus.setOnClickListener {
            val cur = prefs.getInt(KEY_FEED_SHORTCUT_ROWS, 1).coerceIn(1, 4)
            updateSuggestedRows((cur + 1).coerceIn(1, 4))
        }
        binding.seekSuggestedRows.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) updateSuggestedRows((progress + 1).coerceIn(1, 4))
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Show Keyboard
        binding.switchShowKeyboard.isChecked = prefs.getBoolean(KEY_FEED_SHOW_KEYBOARD, false)
        binding.rowShowKeyboard.setOnClickListener { binding.switchShowKeyboard.toggle() }
        binding.switchShowKeyboard.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_SHOW_KEYBOARD, isChecked).apply()
        }

        // Search bar
        binding.rowFeedSearchBar.setOnClickListener {
            openActivityWithInter(
                Intent(this, SearchBarSettingsActivity::class.java).apply {
                    putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_NOVA_NOW)
                }
            )
        }

        // Additional feed
        binding.tvAdditionalFeedValue.setOnClickListener { anchor ->
            val providers = listOf(
                "None" to getString(R.string.hs_placement_none),
                "Google" to getString(R.string.google)
            )
            val displayOptions = providers.map { it.second }.toTypedArray()
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, anchor, displayOptions) { chosen ->
                val key = providers.firstOrNull { it.second == chosen }?.first ?: "Google"
                prefs.edit().putString(KEY_FEED_ADDITIONAL_PROVIDER, key).apply()
                binding.tvAdditionalFeedValue.text = chosen
            }
        }

        // Transition animation
        binding.rowTransitionAnimation.setOnClickListener {
            showTransitionAnimationDialog()
        }

        // Theme
        binding.tvFeedThemeValue.setOnClickListener { anchor ->
            val themes = listOf(
                "Follow Launcher mode" to getString(R.string.follow_launcher_mode),
                "Light" to getString(R.string.night_mode_light),
                "Dark" to getString(R.string.night_mode_dark)
            )
            val displayOptions = themes.map { it.second }.toTypedArray()
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, anchor, displayOptions) { chosen ->
                val key = themes.firstOrNull { it.second == chosen }?.first ?: "Follow Launcher mode"
                prefs.edit().putString(KEY_FEED_THEME, key).apply()
                binding.tvFeedThemeValue.text = chosen
            }
        }

        // Google Now Companion click
        binding.rowGoogleNowCompanion.setOnClickListener {
            if (isGoogleCompanionInstalled()) {
                val launchIntent = packageManager.getLaunchIntentForPackage(GOOGLE_PACKAGE_NAME)
                if (launchIntent != null) {
                    startActivity(launchIntent)
                } else {
                    openGoogleCompanionDownload()
                }
            } else {
                openGoogleCompanionDownload()
            }
        }

        binding.switchEdgeSwipe.isChecked = prefs.getBoolean(KEY_FEED_EDGE_SWIPE, true)
        binding.rowEdgeSwipe.setOnClickListener { binding.switchEdgeSwipe.toggle() }
        binding.switchEdgeSwipe.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_FEED_EDGE_SWIPE, isChecked).apply()
        }
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        refreshSummaries()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        super.onDestroy()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.accent)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        listOf(
            binding.cardFeedIntro,
            binding.rowShowBeforeFirstPage,
            binding.rowFeedColors,
            binding.rowFrequentApps,
            binding.cardFrequentShortcuts,
            binding.rowShowKeyboard,
            binding.rowFeedSearchBar,
            binding.rowAdditionalFeed,
            binding.rowTransitionAnimation,
            binding.rowFeedTheme,
            binding.rowGoogleNowCompanion,
            binding.rowEdgeSwipe
        ).forEach { it.background = SettingsCardStyleHelper.createCardBackground(this, resolved) }

        listOf(
            binding.tvFeedIntroTitle,
            binding.tvSectionSettings,
            binding.tvShowBeforeTitle,
            binding.tvFeedColorsTitle,
            binding.tvSectionLayout,
            binding.tvFrequentAppsTitle,
            binding.tvFrequentShortcutsTitle,
            binding.tvSuggestedRowsTitle,
            binding.tvSuggestedRowsValue,
            binding.tvShowKeyboardTitle,
            binding.tvFeedSearchBarTitle,
            binding.tvSectionAdditionalFeed,
            binding.tvAdditionalFeedTitle,
            binding.tvTransitionAnimationTitle,
            binding.tvFeedThemeTitle,
            binding.tvGoogleNowCompanionTitle,
            binding.tvSectionAdvanced,
            binding.tvEdgeSwipeTitle
        ).forEach { it.setTextColor(resolved.textPrimary) }

        listOf(
            binding.tvFeedIntroDesc,
            binding.tvShowBeforeDesc,
            binding.tvFrequentAppsDesc,
            binding.tvFrequentShortcutsDesc,
            binding.tvShowKeyboardDesc,
            binding.tvFeedSearchBarDesc,
            binding.tvAdditionalFeedDesc,
            binding.tvTransitionAnimationValue,
            binding.tvGoogleNowCompanionStatus,
            binding.tvEdgeSwipeDesc
        ).forEach { it.setTextColor(resolved.textSecondary) }

        listOf(
            binding.ivFeedColorIcon,
            binding.ivFeedColorChevron,
            binding.btnFrequentAppsGear,
            binding.btnRowsMinus,
            binding.btnRowsPlus
        ).forEach { it.setColorFilter(resolved.accent) }

        listOf(
            binding.switchShowBeforeFirstPage,
            binding.switchFrequentApps,
            binding.switchFrequentShortcuts,
            binding.switchShowKeyboard,
            binding.switchEdgeSwipe
        ).forEach { it.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent) }

        binding.seekSuggestedRows.progressTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
        binding.tvAdditionalFeedValue.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvAdditionalFeedValue.setTextColor(resolved.textPrimary)
        binding.tvFeedThemeValue.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvFeedThemeValue.setTextColor(resolved.textPrimary)
    }

    private fun formatAdditionalProvider(key: String?): String {
        return when (key) {
            "None" -> getString(R.string.hs_placement_none)
            "Google" -> getString(R.string.google)
            else -> getString(R.string.google)
        }
    }

    private fun formatFeedTheme(key: String?): String {
        return when (key) {
            "Follow Launcher mode" -> getString(R.string.follow_launcher_mode)
            "Light" -> getString(R.string.night_mode_light)
            "Dark" -> getString(R.string.night_mode_dark)
            else -> getString(R.string.follow_launcher_mode)
        }
    }

    private fun formatFeedTransition(key: String?): String {
        return when (key) {
            "Page" -> getString(R.string.page)
            "Overlay" -> getString(R.string.overlay)
            else -> getString(R.string.page)
        }
    }

    private fun updateSuggestedRows(rows: Int) {
        prefs.edit().putInt(KEY_FEED_SHORTCUT_ROWS, rows).apply()
        binding.seekSuggestedRows.progress = rows - 1
        binding.tvSuggestedRowsValue.text = "$rows ${getString(R.string.rows)}"
    }

    private fun isGoogleCompanionInstalled(): Boolean {
        return try {
            packageManager.getPackageInfo(GOOGLE_PACKAGE_NAME, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun openGoogleCompanionDownload() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$GOOGLE_PACKAGE_NAME")))
        } catch (_: Exception) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://play.google.com/store/apps/details?id=$GOOGLE_PACKAGE_NAME")))
            } catch (_: Exception) {
                showToast(getString(R.string.google_feed_unavailable_toast))
            }
        }
    }

    private fun refreshSummaries() {
        val provider = prefs.getString(KEY_FEED_ADDITIONAL_PROVIDER, "Google") ?: "Google"
        val transition = prefs.getString(KEY_FEED_TRANSITION, "Page") ?: "Page"
        val theme = prefs.getString(KEY_FEED_THEME, "Follow Launcher mode") ?: "Follow Launcher mode"

        binding.tvAdditionalFeedValue.text = formatAdditionalProvider(provider)
        binding.tvTransitionAnimationValue.text = formatFeedTransition(transition)
        binding.tvFeedThemeValue.text = formatFeedTheme(theme)

        val isInstalled = isGoogleCompanionInstalled()
        binding.tvGoogleNowCompanionStatus.text = if (isInstalled) {
            getString(R.string.app_installed)
        } else {
            getString(R.string.app_not_installed)
        }
    }

    private fun showFrequentAppsGridDialog() {
        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogFeedFrequentAppsBinding.inflate(layoutInflater)
        SettingsCardStyleHelper.applyDialogTheme(dialogBinding.root, this)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        listOf(
            dialogBinding.btnRowsMinus,
            dialogBinding.btnRowsPlus,
            dialogBinding.btnColsMinus,
            dialogBinding.btnColsPlus
        ).forEach { it.setColorFilter(resolved.accent) }
        dialogBinding.btnCancel.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 28 else 42))
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
        }
        dialogBinding.btnOk.backgroundTintList = null
        dialogBinding.btnOk.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        dialogBinding.btnOk.setTextColor(
            if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65)
                android.graphics.Color.BLACK else android.graphics.Color.WHITE
        )
        dialog.setContentView(dialogBinding.root)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        val dialogWidth = resources.displayMetrics.widthPixels - (32 * density).toInt()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                dialogWidth,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.5f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply {
                    blurBehindRadius = (8 * density).toInt()
                }
            }
        }

        var rows = prefs.getInt(KEY_FEED_FREQUENT_APPS_ROWS, 1).coerceIn(1, 4)
        var cols = prefs.getInt(KEY_FEED_FREQUENT_APPS_COLS, 4).coerceIn(1, 6)

        fun renderGrid() {
            dialogBinding.tvRowsCount.text = rows.toString()
            dialogBinding.tvColsCount.text = cols.toString()
            dialogBinding.btnRowsPlus.alpha = if (rows < 4) 1f else 0.4f
            dialogBinding.btnRowsMinus.alpha = if (rows > 1) 1f else 0.4f
            dialogBinding.btnColsPlus.alpha = if (cols < 6) 1f else 0.4f
            dialogBinding.btnColsMinus.alpha = if (cols > 1) 1f else 0.4f

            val container = dialogBinding.gridPreviewContainer
            container.removeAllViews()

            val cellSize = when {
                cols >= 6 -> (30 * density).toInt()
                cols == 5 -> (36 * density).toInt()
                else -> (44 * density).toInt()
            }
            val gap = (10 * density).toInt()
            val radius = 9 * density

            for (r in 0 until rows) {
                val rowLayout = android.widget.LinearLayout(this).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        if (r > 0) topMargin = gap
                    }
                }
                for (c in 0 until cols) {
                    val cell = android.view.View(this).apply {
                        background = android.graphics.drawable.GradientDrawable().apply {
                            setColor(resolved.accent)
                            cornerRadius = radius
                        }
                        layoutParams = android.widget.LinearLayout.LayoutParams(cellSize, cellSize).apply {
                            if (c > 0) marginStart = gap
                        }
                    }
                    rowLayout.addView(cell)
                }
                container.addView(rowLayout)
            }
        }

        dialogBinding.btnRowsPlus.setOnClickListener {
            if (rows < 4) {
                rows++
                renderGrid()
            }
        }
        dialogBinding.btnRowsMinus.setOnClickListener {
            if (rows > 1) {
                rows--
                renderGrid()
            }
        }
        dialogBinding.btnColsPlus.setOnClickListener {
            if (cols < 6) {
                cols++
                renderGrid()
            }
        }
        dialogBinding.btnColsMinus.setOnClickListener {
            if (cols > 1) {
                cols--
                renderGrid()
            }
        }
        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnOk.setOnClickListener {
            prefs.edit()
                .putInt(KEY_FEED_FREQUENT_APPS_ROWS, rows)
                .putInt(KEY_FEED_FREQUENT_APPS_COLS, cols)
                .apply()
            dialog.dismiss()
        }

        renderGrid()
        dialog.show()
    }

    private fun showTransitionAnimationDialog() {
        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogFeedTransitionAnimationBinding.inflate(layoutInflater)
        SettingsCardStyleHelper.applyDialogTheme(dialogBinding.root, this)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        dialogBinding.btnCancel.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(androidx.core.graphics.ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 28 else 42))
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
        }
        dialogBinding.btnOk.backgroundTintList = null
        dialogBinding.btnOk.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        dialogBinding.btnOk.setTextColor(
            if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65)
                android.graphics.Color.BLACK else android.graphics.Color.WHITE
        )
        dialog.setContentView(dialogBinding.root)
        val dialogWidth = resources.displayMetrics.widthPixels - (32 * density).toInt()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setLayout(
                dialogWidth,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.5f)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                attributes = attributes.apply {
                    blurBehindRadius = (8 * density).toInt()
                }
            }
        }

        var selected = prefs.getString(KEY_FEED_TRANSITION, "Page") ?: "Page"
        val sizePx = (22 * density).toInt()
        val strokePx = (1.5f * density).toInt().coerceAtLeast(1)

        fun makeRadioDrawable(checked: Boolean): android.graphics.drawable.Drawable {
            val cyan = resolved.accent
            val gray = resolved.textSecondary
            val outer = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setSize(sizePx, sizePx)
                setColor(android.graphics.Color.TRANSPARENT)
                setStroke(strokePx, if (checked) cyan else gray)
            }
            if (!checked) return outer
            val inset = (5 * density).toInt()
            val inner = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(cyan)
            }
            return android.graphics.drawable.LayerDrawable(arrayOf(outer, inner)).apply {
                setLayerInset(1, inset, inset, inset, inset)
            }
        }

        fun updateRadios() {
            val isPage = selected == "Page"
            dialogBinding.ivRadioPage.setImageDrawable(makeRadioDrawable(isPage))
            dialogBinding.ivRadioOverlay.setImageDrawable(makeRadioDrawable(!isPage))
        }

        dialogBinding.rowOptionPage.setOnClickListener {
            selected = "Page"
            updateRadios()
        }
        dialogBinding.rowOptionOverlay.setOnClickListener {
            selected = "Overlay"
            updateRadios()
        }
        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }
        dialogBinding.btnOk.setOnClickListener {
            prefs.edit().putString(KEY_FEED_TRANSITION, selected).apply()
            binding.tvTransitionAnimationValue.text = formatFeedTransition(selected)
            dialog.dismiss()
        }

        updateRadios()
        dialog.show()
    }

    private fun openActivityWithInter(intent: Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    companion object {
        private const val GOOGLE_PACKAGE_NAME = "com.google.android.googlequicksearchbox"
        const val KEY_FEED_SHOW_BEFORE_FIRST = "key_feed_show_before_first_page"
        const val KEY_FEED_FREQUENT_APPS = "key_feed_frequent_apps"
        const val KEY_FEED_FREQUENT_APPS_ROWS = "key_feed_frequent_apps_rows"
        const val KEY_FEED_FREQUENT_APPS_COLS = "key_feed_frequent_apps_cols"
        const val KEY_FEED_FREQUENT_SHORTCUTS = "key_feed_frequent_shortcuts"
        const val KEY_FEED_SHORTCUT_ROWS = "key_feed_shortcut_rows"
        const val KEY_FEED_SHOW_KEYBOARD = "key_feed_show_keyboard"
        const val KEY_FEED_ADDITIONAL_PROVIDER = "key_feed_additional_provider"
        const val KEY_FEED_TRANSITION = "key_feed_transition_animation"
        const val KEY_FEED_THEME = "key_feed_theme"
        const val KEY_FEED_EDGE_SWIPE = "key_feed_edge_swipe"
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
