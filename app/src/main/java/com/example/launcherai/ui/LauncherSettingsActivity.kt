package com.example.launcherai.ui

import android.app.role.RoleManager
import com.example.launcherai.utils.setSafeOnClickListener
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import android.view.LayoutInflater
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.databinding.ActivityLauncherSettingsBinding


class LauncherSettingsActivity : BaseActivity<ActivityLauncherSettingsBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivityLauncherSettingsBinding {
        return ActivityLauncherSettingsBinding.inflate(inflater)
    }

    private val settingsRows = mutableListOf<Pair<View, String>>()

    override fun initView(savedInstanceState: Bundle?) {
        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        initViews()
        showNativeHome()
        layoutGridCards()
        setupTopTabBar()
        setupSearchFiltering()
        setupRowListeners()
        setupBackHandler()
        setupStyleTab()
        applyLauncherSettingsStyle()
    }

    override fun onResume() {
        super.onResume()
        checkDefaultLauncherStatus()
        applyLauncherSettingsStyle()
        refreshStyleTabUi()
        if (intent.getBooleanExtra("scroll_down", false)) {
            binding.scrollViewSettingsMain.post {
                binding.scrollViewSettingsMain.scrollTo(0, 750)
            }
        }
    }
    private fun showNativeHome() {
        AdPresenter.showNativeAll(
            this,
            binding.layoutAdNative,
            "native_air_index",
            R.layout.layout_native_ad_medium
        )
    }
    private fun initViews() {
        val rows = listOf(
            Pair(binding.rowHomeScreen, "home screen grid icon layout dock padding"),
            Pair(binding.rowAppDrawer, "app drawer layout style opening gesture"),
            Pair(binding.rowFolders, "my folders window styles background colors icon layout"),
            Pair(binding.rowSearch, "quick search launcherai search window bar"),
            Pair(binding.rowLookFeel, "look & feel icon preferences popup menu notification bar"),
            Pair(binding.rowGesturesInputs, "gestures & inputs home button swipe double tap pinch screen lock"),
            Pair(binding.rowFeedPage, "feed page control customize edge home screen"),
            Pair(binding.rowSelectDefaultLauncher, "activate launcher select default launcher home app"),
            Pair(binding.rowLanguage, "language locale"),
            Pair(binding.rowRateUs, "rate us on play store"),
            Pair(binding.rowUserReviews, "user reviews feedback rate"),
            Pair(binding.rowShareLauncher, "share launcher"),
            Pair(binding.rowPrivacyPolicy, "privacy policy")
        )

        rows.forEach { (view, keywords) ->
            settingsRows.add(Pair(view, keywords.lowercase()))
        }

        binding.bannerNotDefault.setSafeOnClickListener {
            requestDefaultLauncher()
        }

        binding.btnBackFromUnavailable.setSafeOnClickListener {
            binding.layoutFeatureUnavailable.visibility = View.GONE
        }
    }

    private fun layoutGridCards() {
        val screenWidth = resources.displayMetrics.widthPixels
        val outerPadding = binding.scrollViewSettingsMain.paddingStart + binding.scrollViewSettingsMain.paddingEnd
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._11sdp)
        val availableWidth = (screenWidth - outerPadding - gap * 2).coerceAtLeast(3)
        val cardWidth = availableWidth / 3
        val cardHeight = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._90sdp)

        applyGridCardDimensions(cardWidth, cardHeight, gap)
    }

    private fun applyGridCardDimensions(cardWidth: Int, cardHeight: Int, gap: Int) {
        var visibleIndex = 0
        for (i in 0 until binding.gridSettingsCards.childCount) {
            val child = binding.gridSettingsCards.getChildAt(i)
            if (child.visibility == View.GONE) continue
            val col = visibleIndex % 3
            val lp = (child.layoutParams as? GridLayout.LayoutParams)
                ?: GridLayout.LayoutParams()
            lp.width = cardWidth
            lp.height = cardHeight
            lp.rightMargin = if (col < 2) gap else 0
            lp.bottomMargin = gap
            child.layoutParams = lp
            visibleIndex++
        }
    }

    private fun setupStyleTab() {
        binding.btnStylePalette.setSafeOnClickListener { anchor ->
            val density = resources.displayMetrics.density
            val pad = (16 * density).toInt()
            val widthPx = (201 * density).toInt()
            val iconSize = (24 * density).toInt()
            val gap = (10 * density).toInt()
            val strokePx = (1 * density).toInt().coerceAtLeast(1)

            val root = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(pad, pad, pad, pad)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.parseColor("#1B1E27"))
                    cornerRadius = 12 * density
                    setStroke(strokePx, Color.parseColor("#2B2D36"))
                }
            }

            val popupWindow = android.widget.PopupWindow(
                root,
                widthPx,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
            ).apply {
                elevation = 12 * density
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                isOutsideTouchable = true
            }

            val types = SurfaceStyleConfig.PaletteType.entries
            types.forEachIndexed { idx, chosen ->
                if (idx > 0) {
                    val divider = View(this).apply {
                        setBackgroundColor(Color.parseColor("#353A48"))
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (1.5f * density).toInt().coerceAtLeast(1)
                        ).apply {
                            topMargin = gap
                            bottomMargin = gap
                        }
                    }
                    root.addView(divider)
                }

                val row = android.widget.LinearLayout(this).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        (28 * density).toInt()
                    )
                    isClickable = true
                    isFocusable = true
                    setSafeOnClickListener {
                        popupWindow.dismiss()
                        SurfaceStyleConfig.setPaletteType(this@LauncherSettingsActivity, chosen)
                        if (chosen == SurfaceStyleConfig.PaletteType.CUSTOM) {
                            NovaColorPickerBottomSheet.newInstance(
                                title = "Custom palette",
                                initialColor = SurfaceStyleConfig.getCustomSeedColor(this@LauncherSettingsActivity),
                                defaultColor = SurfaceStyleConfig.getCustomSeedColor(this@LauncherSettingsActivity)
                            ) { seedColor ->
                                SurfaceStyleConfig.setCustomSeedColor(this@LauncherSettingsActivity, seedColor)
                                applyLauncherSettingsStyle()
                                refreshStyleTabUi()
                            }.show(supportFragmentManager, NovaColorPickerBottomSheet.TAG)
                        } else {
                            if (chosen == SurfaceStyleConfig.PaletteType.SYSTEM) {
                                SurfaceStyleConfig.resetSurfaceStyle(this@LauncherSettingsActivity, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS)
                                SurfaceStyleConfig.setNightMode(this@LauncherSettingsActivity, SurfaceStyleConfig.NightMode.DARK)
                                LauncherThemeManager.applyThemeMode(SurfaceStyleConfig.NightMode.DARK.key)
                            }
                            applyLauncherSettingsStyle()
                            refreshStyleTabUi()
                        }
                    }
                }

                val tv = android.widget.TextView(this).apply {
                    text = chosen.label
                    textSize = 16f
                    typeface = ResourcesCompat.getFont(this@LauncherSettingsActivity, R.font.poppins_medium)
                    setTextColor(Color.WHITE)
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = (8 * density).toInt()
                    }
                }

                val iv = android.widget.ImageView(this).apply {
                    setImageResource(R.drawable.ic_ls_look_feel)
                    setColorFilter(
                        Color.parseColor(
                            if (chosen == SurfaceStyleConfig.PaletteType.CUSTOM) "#E87D7F" else "#9499A8"
                        )
                    )
                    layoutParams = android.widget.LinearLayout.LayoutParams(iconSize, iconSize)
                }

                row.addView(tv)
                row.addView(iv)
                root.addView(row)
            }

            popupWindow.setOnDismissListener {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                binding.root.alpha = 1f
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val blurPx = 4f * density
                binding.root.setRenderEffect(
                    android.graphics.RenderEffect.createBlurEffect(
                        blurPx,
                        blurPx,
                        android.graphics.Shader.TileMode.CLAMP
                    )
                )
            }
            binding.root.alpha = 0.55f

            popupWindow.showAsDropDown(anchor, anchor.width - widthPx, (6 * density).toInt())
        }

        binding.btnStyleMode.setSafeOnClickListener { anchor ->
            val density = resources.displayMetrics.density
            val pad = (16 * density).toInt()
            val widthPx = (168 * density).toInt()
            val gap = (10 * density).toInt()
            val strokePx = (1 * density).toInt().coerceAtLeast(1)

            val root = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                setPadding(pad, pad, pad, pad)
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.parseColor("#1B1E27"))
                    cornerRadius = 12 * density
                    setStroke(strokePx, Color.parseColor("#2B2D36"))
                }
            }

            val popupWindow = android.widget.PopupWindow(
                root,
                widthPx,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                true
            ).apply {
                elevation = 12 * density
                setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
                isOutsideTouchable = true
            }

            val modes = SurfaceStyleConfig.NightMode.entries
            modes.forEachIndexed { idx, chosen ->
                if (idx > 0) {
                    val divider = View(this).apply {
                        setBackgroundColor(Color.parseColor("#353A48"))
                        layoutParams = android.widget.LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            (1.5f * density).toInt().coerceAtLeast(1)
                        ).apply {
                            topMargin = gap
                            bottomMargin = gap
                        }
                    }
                    root.addView(divider)
                }

                val tv = android.widget.TextView(this).apply {
                    text = chosen.label
                    textSize = 16f
                    typeface = ResourcesCompat.getFont(this@LauncherSettingsActivity, R.font.poppins_medium)
                    setTextColor(Color.WHITE)
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    layoutParams = android.widget.LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        (28 * density).toInt()
                    )
                    isClickable = true
                    isFocusable = true
                    setSafeOnClickListener {
                        popupWindow.dismiss()
                        if (chosen == SurfaceStyleConfig.NightMode.SCHEDULE) {
                            showSchedulePickerDialog()
                        } else {
                            SurfaceStyleConfig.setNightMode(this@LauncherSettingsActivity, chosen)
                            LauncherThemeManager.applyThemeMode(chosen.key)
                            applyLauncherSettingsStyle()
                            refreshStyleTabUi()
                        }
                    }
                }
                root.addView(tv)
            }

            popupWindow.setOnDismissListener {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                binding.root.alpha = 1f
            }

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val blurPx = 4f * density
                binding.root.setRenderEffect(
                    android.graphics.RenderEffect.createBlurEffect(
                        blurPx,
                        blurPx,
                        android.graphics.Shader.TileMode.CLAMP
                    )
                )
            }
            binding.root.alpha = 0.55f

            popupWindow.showAsDropDown(anchor, anchor.width - widthPx, (6 * density).toInt())
        }

        refreshStyleTabUi()
    }

    private fun formatTime12h(hour24: Int, minute: Int): String {
        val amPm = if (hour24 < 12) "AM" else "PM"
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format("%d:%02d %s", h12, minute, amPm)
    }

    private fun showSchedulePickerDialog() {
        val times = SurfaceStyleConfig.getScheduleTimes(this)
        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogStyleScheduleBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)
        val density = resources.displayMetrics.density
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

        fun setupTimePickers(
            npHour: android.widget.NumberPicker,
            npMin: android.widget.NumberPicker,
            npAmPm: android.widget.NumberPicker,
            initHour24: Int,
            initMin: Int
        ) {
            npHour.minValue = 1
            npHour.maxValue = 12
            npHour.setFormatter { String.format("%02d", it) }
            npHour.value = when {
                initHour24 == 0 -> 12
                initHour24 > 12 -> initHour24 - 12
                else -> initHour24
            }

            npMin.minValue = 0
            npMin.maxValue = 59
            npMin.setFormatter { String.format("%02d", it) }
            npMin.value = initMin

            npAmPm.minValue = 0
            npAmPm.maxValue = 1
            npAmPm.displayedValues = arrayOf("AM", "PM")
            npAmPm.value = if (initHour24 < 12) 0 else 1
        }

        fun to24Hour(npHour: android.widget.NumberPicker, npAmPm: android.widget.NumberPicker): Int {
            val h12 = npHour.value
            val isPm = npAmPm.value == 1
            return when {
                !isPm && h12 == 12 -> 0
                isPm && h12 != 12 -> h12 + 12
                else -> h12
            }
        }

        // Sunrise = Light mode starts at (times[2], times[3]); Sunset = Dark mode starts at (times[0], times[1])
        setupTimePickers(dialogBinding.npSunriseHour, dialogBinding.npSunriseMinute, dialogBinding.npSunriseAmPm, times[2], times[3])
        setupTimePickers(dialogBinding.npSunsetHour, dialogBinding.npSunsetMinute, dialogBinding.npSunsetAmPm, times[0], times[1])

        dialogBinding.btnCancel.setSafeOnClickListener { dialog.dismiss() }
        dialogBinding.btnOk.setSafeOnClickListener {
            val endH = to24Hour(dialogBinding.npSunriseHour, dialogBinding.npSunriseAmPm)
            val endM = dialogBinding.npSunriseMinute.value
            val startH = to24Hour(dialogBinding.npSunsetHour, dialogBinding.npSunsetAmPm)
            val startM = dialogBinding.npSunsetMinute.value
            SurfaceStyleConfig.setScheduleTimes(this, startH, startM, endH, endM)
            SurfaceStyleConfig.setNightMode(this, SurfaceStyleConfig.NightMode.SCHEDULE)
            dialog.dismiss()
            LauncherThemeManager.applyThemeMode(SurfaceStyleConfig.NightMode.SCHEDULE.key)
            recreate()
        }
        dialog.show()
    }

    private fun applyLauncherSettingsStyle() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val surface = resolved.surface
        val textPrimary = resolved.textPrimary
        val textSecondary = resolved.textSecondary
        val accent = resolved.accent
        val isLight = resolved.isLight

        binding.root.setBackgroundColor(surface)
        binding.headerContainer.setBackgroundColor(surface)
        binding.tvSettingsTitle.setTextColor(textPrimary)

        // Top segmented tab bar & search pill
        binding.topTabBar.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.topTabDivider.setBackgroundColor(resolved.cardStroke)
        binding.containerSearchPill.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.etSettingsSearch.setTextColor(textPrimary)
        binding.etSettingsSearch.setHintTextColor(textSecondary)
        binding.ivSettingsSearchIcon.setColorFilter(textSecondary)
        binding.btnClearSearch.setColorFilter(textSecondary)

        // 3-column grid cards
        val iconTint = if (isLight || resolved.hasCustomAccent) accent else textPrimary
        for (i in 0 until binding.gridSettingsCards.childCount) {
            val card = binding.gridSettingsCards.getChildAt(i) as? LinearLayout ?: continue
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
            val iconBox = card.getChildAt(0) as? FrameLayout
            iconBox?.background = SettingsCardStyleHelper.createIconBoxBackground(this, resolved)
            val iconView = iconBox?.getChildAt(0) as? ImageView
            iconView?.setColorFilter(iconTint)
            val labelView = card.getChildAt(1) as? TextView
            labelView?.setTextColor(textPrimary)
        }

        binding.tvSettingsEmptySearch.setTextColor(textSecondary)

        // Banner text colors
        val bannerTextGroup = binding.bannerNotDefault.getChildAt(1) as? LinearLayout
        (bannerTextGroup?.getChildAt(0) as? TextView)?.setTextColor(textPrimary)
        (bannerTextGroup?.getChildAt(1) as? TextView)?.setTextColor(textSecondary)

        // Style tab & unavailable overlay
        binding.layoutStyleTabContent.setBackgroundColor(surface)
        binding.tvStylePaletteLabel.setTextColor(textPrimary)
        binding.tvStyleModeLabel.setTextColor(textPrimary)
        binding.tvStylePaletteValue.setTextColor(textPrimary)
        binding.tvStyleModeValue.setTextColor(textPrimary)
        binding.styleTabDivider.setBackgroundColor(ColorUtils.setAlphaComponent(textPrimary, if (isLight) 38 else 51))

        binding.btnStylePalette.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.btnStyleMode.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        (binding.btnStyleMode.getChildAt(1) as? ImageView)?.setColorFilter(textPrimary)

        binding.layoutFeatureUnavailable.setBackgroundColor(surface)
        binding.tvUnavailableTitle.setTextColor(textPrimary)
        binding.ivUnavailableIcon.setColorFilter(accent)
        (binding.layoutFeatureUnavailable.getChildAt(2) as? TextView)?.setTextColor(textSecondary)
        binding.btnBackFromUnavailable.setTextColor(accent)

        updateTabUI()
        refreshStyleTabUi()
    }

    private fun updateTabUI() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val textPrimary = resolved.textPrimary
        val accent = resolved.accent
        val isLight = resolved.isLight
        val activeColor = if (isLight || resolved.hasCustomAccent) accent else textPrimary
        val inactiveColor = ColorUtils.setAlphaComponent(textPrimary, 140)
        val semiBold = ResourcesCompat.getFont(this, R.font.poppins_semi_bold)
        val medium = ResourcesCompat.getFont(this, R.font.poppins_medium)

        val isStyleVisible = binding.layoutStyleTabContent.visibility == View.VISIBLE
        if (isStyleVisible) {
            binding.indicatorStyleTab.visibility = View.VISIBLE
            binding.indicatorStyleTab.setBackgroundColor(activeColor)
            binding.indicatorSettingsTab.visibility = View.INVISIBLE
            binding.ivTabStyleIcon.setColorFilter(activeColor)
            binding.tvTabStyleLabel.setTextColor(activeColor)
            binding.tvTabStyleLabel.typeface = semiBold
            binding.ivTabSettingsIcon.setColorFilter(inactiveColor)
            binding.tvTabSettingsLabel.setTextColor(inactiveColor)
            binding.tvTabSettingsLabel.typeface = medium
            binding.containerSearchPill.visibility = View.VISIBLE
        } else {
            binding.indicatorSettingsTab.visibility = View.VISIBLE
            binding.indicatorSettingsTab.setBackgroundColor(activeColor)
            binding.indicatorStyleTab.visibility = View.INVISIBLE
            binding.ivTabSettingsIcon.setColorFilter(activeColor)
            binding.tvTabSettingsLabel.setTextColor(activeColor)
            binding.tvTabSettingsLabel.typeface = semiBold
            binding.ivTabStyleIcon.setColorFilter(inactiveColor)
            binding.tvTabStyleLabel.setTextColor(inactiveColor)
            binding.tvTabStyleLabel.typeface = medium
            binding.containerSearchPill.visibility = View.VISIBLE
        }
    }

    private fun refreshStyleTabUi() {
        val labelTextColor = SettingsCardStyleHelper.resolve(this).textPrimary
        val resolved = SettingsCardStyleHelper.resolve(this)
        val nightMode = SurfaceStyleConfig.getNightMode(this)
        binding.tvStylePaletteValue.text = SurfaceStyleConfig.getPaletteType(this).label
        binding.tvStyleModeValue.text = nightMode.label
        binding.cardStylePalette.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.cardStyleMode.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        binding.tvStylePaletteLabel.setTextColor(resolved.textPrimary)
        binding.tvStylePaletteValue.setTextColor(resolved.textPrimary)
        binding.tvStyleModeLabel.setTextColor(resolved.textPrimary)
        binding.tvStyleModeValue.setTextColor(resolved.textPrimary)
        binding.tvLocationEnhancementTitle.setTextColor(resolved.textPrimary)
        binding.tvLocationEnhancementDesc.setTextColor(resolved.textSecondary)
        binding.layoutModeAutoLocation.visibility =
            if (nightMode == SurfaceStyleConfig.NightMode.AUTO) View.VISIBLE else View.GONE
        binding.layoutModeSchedule.visibility =
            if (nightMode == SurfaceStyleConfig.NightMode.SCHEDULE) View.VISIBLE else View.GONE
        val scheduleTimes = SurfaceStyleConfig.getScheduleTimes(this)
        binding.tvScheduleTitle.setTextColor(resolved.textPrimary)
        binding.tvScheduleDay.setTextColor(resolved.textSecondary)
        binding.tvScheduleNight.setTextColor(resolved.textSecondary)
        binding.tvScheduleDay.text = "Day:  ${formatTime12h(scheduleTimes[2], scheduleTimes[3])}"
        binding.tvScheduleNight.text = "Night:  ${formatTime12h(scheduleTimes[0], scheduleTimes[1])}"
        binding.rowScheduleSummary.setSafeOnClickListener { showSchedulePickerDialog() }

        val prefs = getSharedPreferences("workspace_prefs", android.content.Context.MODE_PRIVATE)
        binding.switchLocationEnhancement.setOnCheckedChangeListener(null)
        binding.switchLocationEnhancement.isChecked = prefs.getBoolean("key_style_location_enhancement", false)
        binding.switchLocationEnhancement.thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
        binding.switchLocationEnhancement.trackTintList = android.content.res.ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.parseColor("#06B6D4"), Color.parseColor("#7C7C7C"))
        )
        binding.switchLocationEnhancement.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("key_style_location_enhancement", isChecked).apply()
        }
        binding.rowLocationEnhancement.setSafeOnClickListener {
            binding.switchLocationEnhancement.toggle()
        }

        val container = binding.containerSurfaceStyles
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val rowHeight = (52 * density).toInt()
        val iconSize = (24 * density).toInt()
        val chevronSize = (14 * density).toInt()
        val gap = (14 * density).toInt()
        val padH = (16 * density).toInt()
        val iconGap = (12 * density).toInt()
        val strokePx = (1 * density).toInt().coerceAtLeast(1)

        for (surfaceId in SurfaceStyleConfig.SurfaceId.entries) {
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(padH, 0, padH, 0)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    rowHeight
                ).apply {
                    bottomMargin = gap
                }
                background = SettingsCardStyleHelper.createCardBackground(this@LauncherSettingsActivity, resolved)
                isClickable = true
                isFocusable = true
                setSafeOnClickListener {
                    val intent = when (surfaceId) {
                        SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS ->
                            DockColorActivity.createIntent(this@LauncherSettingsActivity, DockColorActivity.ColorTarget.LAUNCHER_SETTINGS)
                        SurfaceStyleConfig.SurfaceId.HOME_SCREEN ->
                            DockColorActivity.createIntent(this@LauncherSettingsActivity, DockColorActivity.ColorTarget.HOME_SCREEN)
                        SurfaceStyleConfig.SurfaceId.APP_DRAWER ->
                            DockColorActivity.createIntent(this@LauncherSettingsActivity, DockColorActivity.ColorTarget.APP_DRAWER)
                        SurfaceStyleConfig.SurfaceId.FOLDERS ->
                            DockColorActivity.createIntent(this@LauncherSettingsActivity, DockColorActivity.ColorTarget.FOLDERS)
                        SurfaceStyleConfig.SurfaceId.POPUP_MENU ->
                            DockColorActivity.createIntent(this@LauncherSettingsActivity, DockColorActivity.ColorTarget.POPUP_MENU)
                        SurfaceStyleConfig.SurfaceId.LAUNCHER_AI ->
                            DockColorActivity.createIntent(this@LauncherSettingsActivity, DockColorActivity.ColorTarget.FEED_PAGE)
                        SurfaceStyleConfig.SurfaceId.DESKTOP_SEARCH_BAR ->
                            DockColorActivity.createSearchBarIntent(this@LauncherSettingsActivity, SearchBarConfig.MODE_DESKTOP)
                        SurfaceStyleConfig.SurfaceId.DRAWER_SEARCH_BAR ->
                            DockColorActivity.createSearchBarIntent(this@LauncherSettingsActivity, SearchBarConfig.MODE_DRAWER)
                        SurfaceStyleConfig.SurfaceId.SETTINGS_SEARCH_BAR ->
                            DockColorActivity.createSearchBarIntent(this@LauncherSettingsActivity, SearchBarConfig.MODE_NOVA_NOW)
                        else ->
                            SurfaceStyleActivity.createIntent(this@LauncherSettingsActivity, surfaceId)
                    }
                    openActivityWithInter(intent)
                }
            }

            val ivIcon = android.widget.ImageView(this).apply {
                setImageResource(R.drawable.ic_style_color)
                setColorFilter(resolved.textPrimary)
                layoutParams = android.widget.LinearLayout.LayoutParams(iconSize, iconSize).apply {
                    marginEnd = iconGap
                }
            }

            val tvLabel = android.widget.TextView(this).apply {
                text = surfaceId.getTitle(this@LauncherSettingsActivity)
                textSize = 16f
                typeface = ResourcesCompat.getFont(this@LauncherSettingsActivity, R.font.poppins_medium)
                setTextColor(resolved.textPrimary)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val ivChevron = android.widget.ImageView(this).apply {
                setImageResource(R.drawable.ic_chevron_right)
                setColorFilter(resolved.textPrimary)
                layoutParams = android.widget.LinearLayout.LayoutParams(chevronSize, chevronSize)
            }

            row.addView(ivIcon)
            row.addView(tvLabel)
            row.addView(ivChevron)
            container.addView(row)
        }
    }

    private fun checkDefaultLauncherStatus() {
        val isDefault = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        } else {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolveInfo = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName == packageName
        }

        binding.bannerNotDefault.visibility = if (SettingsFilterUtils.shouldShowDefaultBanner(isDefault)) View.VISIBLE else View.GONE
    }

    private fun requestDefaultLauncher() {
        var launched = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                    @Suppress("DEPRECATION")
                    startActivityForResult(intent, REQUEST_CODE_SET_DEFAULT)
                    launched = true
                }
            } catch (_: Exception) {
                launched = false
            }
        }
        if (!launched) {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (_: Exception) {
                    Toast.makeText(this, "Open Android Settings > Apps > Default Apps to select LauncherAI", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupTopTabBar() {
        binding.tabSettings.setSafeOnClickListener {
            switchToSettingsTab()
        }

        binding.tabStyle.setSafeOnClickListener {
            switchToStyleTab()
        }
    }

    private fun switchToSettingsTab() {
        binding.layoutStyleTabContent.visibility = View.GONE
        binding.layoutFeatureUnavailable.visibility = View.GONE
        binding.scrollViewSettingsMain.visibility = View.VISIBLE
        updateTabUI()
    }

    private fun switchToStyleTab() {
        binding.scrollViewSettingsMain.visibility = View.GONE
        binding.layoutFeatureUnavailable.visibility = View.GONE
        binding.layoutStyleTabContent.visibility = View.VISIBLE
        updateTabUI()
    }

    private fun setupSearchFiltering() {
        binding.etSettingsSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase() ?: ""
                binding.btnClearSearch.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                for (i in 0 until binding.containerSurfaceStyles.childCount) {
                    val child = binding.containerSurfaceStyles.getChildAt(i) as? android.view.ViewGroup ?: continue
                    val tv = (0 until child.childCount).firstNotNullOfOrNull { idx ->
                        child.getChildAt(idx) as? android.widget.TextView
                    }
                    val title = tv?.text?.toString()?.lowercase() ?: ""
                    child.visibility = if (query.isEmpty() || title.contains(query)) View.VISIBLE else View.GONE
                }
                filterSettingsRows(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnClearSearch.setSafeOnClickListener {
            binding.etSettingsSearch.setText("")
        }
    }

    private fun filterSettingsRows(query: String) {
        var visibleCount = 0
        settingsRows.forEach { (view, keywords) ->
            if (SettingsFilterUtils.matchesQuery(query, keywords)) {
                view.visibility = View.VISIBLE
                visibleCount++
            } else {
                view.visibility = View.GONE
            }
        }

        layoutGridCards()
        if (query.isNotEmpty()) {
            binding.bannerNotDefault.visibility = View.GONE
        } else {
            checkDefaultLauncherStatus()
        }
        binding.tvSettingsEmptySearch.visibility = if (visibleCount == 0 && query.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun openActivityWithInter(intent: Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    private fun setupRowListeners() {
        binding.rowHomeScreen.setSafeOnClickListener {
            openActivityWithInter(Intent(this, HomeScreenSettingsActivity::class.java))
        }

        binding.rowAppDrawer.setSafeOnClickListener {
            openActivityWithInter(Intent(this, AppDrawerSettingsActivity::class.java))
        }

        binding.rowFolders.setSafeOnClickListener {
            openActivityWithInter(Intent(this, FolderSettingsActivity::class.java))
        }

        binding.rowSearch.setSafeOnClickListener {
            openActivityWithInter(Intent(this, SearchSettingsActivity::class.java))
        }

        binding.rowLookFeel.setSafeOnClickListener {
            openActivityWithInter(Intent(this, LookFeelSettingsActivity::class.java))
        }

        binding.rowGesturesInputs.setSafeOnClickListener {
            openActivityWithInter(Intent(this, GesturesSettingsActivity::class.java))
        }

        binding.rowFeedPage.setSafeOnClickListener {
            openActivityWithInter(Intent(this, FeedPageSettingsActivity::class.java))
        }

        binding.rowSelectDefaultLauncher.setSafeOnClickListener {
            showSetDefaultLauncherDialog()
        }

        binding.rowLanguage.setSafeOnClickListener {
            InterManager.updateCount()
            startActivity(Intent(this, SelectLanguageActivity::class.java))
        }

        binding.rowRateUs.setSafeOnClickListener {
            showRateUsDialog()
        }

        binding.rowUserReviews.setSafeOnClickListener {
            sendRatingFeedbackEmail()
        }

        binding.rowShareLauncher.setSafeOnClickListener {
            val appName = getString(R.string.app_name)
            val playStoreUrl = "https://play.google.com/store/apps/details?id=$packageName"
            val shareText = "$appName\n${getString(R.string.ls_share_message)}\n\n$playStoreUrl"

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, appName)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.ls_share_launcher)))
        }

        binding.rowPrivacyPolicy.setSafeOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(PRIVACY_POLICY)))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showRateUsDialog() {
        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogRateUsBinding.inflate(layoutInflater)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        (dialogBinding.root as? com.google.android.material.card.MaterialCardView)?.apply {
            setCardBackgroundColor(resolved.cardFill)
            strokeColor = resolved.cardStroke
        }
        val inner = (dialogBinding.root as? android.view.ViewGroup)?.getChildAt(0) as? android.view.ViewGroup
        if (inner != null) {
            SettingsCardStyleHelper.applyDialogTheme(inner, this)
            inner.background = null
            val contentCol = (0 until inner.childCount)
                .map { inner.getChildAt(it) }
                .firstOrNull { it is android.widget.LinearLayout } as? android.widget.LinearLayout
            if (contentCol != null) {
                (contentCol.getChildAt(0) as? android.widget.ImageView)?.setColorFilter(resolved.accent)
                (contentCol.getChildAt(1) as? android.widget.TextView)?.apply {
                    backgroundTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
                    setTextColor(
                        if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65)
                            android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    )
                }
            }
        }
        dialogBinding.btnClose.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(resolved.surface)
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
        }
        dialogBinding.btnClose.imageTintList = null
        dialogBinding.btnClose.setColorFilter(resolved.accent)
        dialogBinding.btnRateUsNow.backgroundTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
        dialogBinding.btnRateUsNow.setTextColor(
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

        val stars = listOf(
            dialogBinding.ivStar1,
            dialogBinding.ivStar2,
            dialogBinding.ivStar3,
            dialogBinding.ivStar4,
            dialogBinding.ivStar5
        )
        var rating = 2
        fun updateStars() {
            stars.forEachIndexed { index, iv ->
                iv.setImageResource(
                    if (index < rating) R.drawable.ic_star_selected else R.drawable.ic_star_unselected
                )
            }
        }
        stars.forEachIndexed { index, iv ->
            iv.setSafeOnClickListener {
                rating = index + 1
                updateStars()
            }
        }
        updateStars()

        dialogBinding.btnClose.setSafeOnClickListener { dialog.dismiss() }
        dialogBinding.btnRateUsNow.setSafeOnClickListener {
            dialog.dismiss()
            if (!isInternetAvailable()) {
                showNoInternetDialog {
                    if (isInternetAvailable()) {
                        openPlayStoreRating()
                    }
                }
                return@setSafeOnClickListener
            }
            openPlayStoreRating()
        }
        dialog.show()
    }

    private fun sendRatingFeedbackEmail() {
        val applicationName = getString(R.string.app_name)
        val feedbackEmail = getString(R.string.feedback_email)
        val feedbackEmailSubject = "Feedback for $applicationName"
        val feedbackEmailBody = "App: $applicationName\nDevice: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\nOS: ${android.os.Build.VERSION.RELEASE}\nFeedback:\n\n"

        val feedbackMailtoUriString = "mailto:$feedbackEmail" +
                "?subject=" + android.net.Uri.encode(feedbackEmailSubject) +
                "&body=" + android.net.Uri.encode(feedbackEmailBody)

        val feedbackEmailIntent = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse(feedbackMailtoUriString)).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(feedbackEmail))
            putExtra(Intent.EXTRA_SUBJECT, feedbackEmailSubject)
            putExtra(Intent.EXTRA_TEXT, feedbackEmailBody)
        }

        try {
            startActivity(feedbackEmailIntent)
        } catch (_: android.content.ActivityNotFoundException) {
            val fallbackEmailIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(feedbackEmail))
                putExtra(Intent.EXTRA_SUBJECT, feedbackEmailSubject)
                putExtra(Intent.EXTRA_TEXT, feedbackEmailBody)
            }
            try {
                startActivity(Intent.createChooser(fallbackEmailIntent, "Send Email"))
            } catch (fallbackEmailException: Exception) {
                fallbackEmailException.printStackTrace()
            }
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
    }

    private fun openPlayStoreRating() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("market://details?id=$packageName")))
        } catch (_: Exception) {
            try {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                    )
                )
            } catch (_: Exception) {
            }
        }
    }

    private fun isInternetAvailable(): Boolean {
        val cm = getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun showNoInternetDialog(onRetry: () -> Unit) {
        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogNoInternetBinding.inflate(layoutInflater)
        dialog.setContentView(dialogBinding.root)
        val density = resources.displayMetrics.density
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
        dialogBinding.btnTryAgain.setSafeOnClickListener {
            dialog.dismiss()
            onRetry()
        }
        dialog.show()
    }

    private fun showSetDefaultLauncherDialog() {
        val dialog = android.app.Dialog(this)
        val dialogBinding = com.example.launcherai.databinding.DialogLauncherSettingsDefaultBinding.inflate(layoutInflater)
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        (dialogBinding.root as? com.google.android.material.card.MaterialCardView)?.apply {
            setCardBackgroundColor(resolved.cardFill)
            strokeColor = resolved.cardStroke
        }
        val inner = (dialogBinding.root as? android.view.ViewGroup)?.getChildAt(0) as? android.view.ViewGroup
        if (inner != null) {
            SettingsCardStyleHelper.applyDialogTheme(inner, this)
            inner.background = null
            for (i in 0 until inner.childCount) {
                val child = inner.getChildAt(i)
                if (child is android.widget.LinearLayout && child.background != null) {
                    child.background = android.graphics.drawable.GradientDrawable().apply {
                        shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                        cornerRadius = 12f * density
                        setColor(resolved.surface)
                        setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
                    }
                    val isActiveRow = child.getChildAt(1) is android.widget.TextView
                    val iconSquare = child.getChildAt(0)
                    if (isActiveRow && iconSquare is android.widget.ImageView) {
                        iconSquare.background = android.graphics.drawable.GradientDrawable().apply {
                            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                            cornerRadius = 8f * density
                            setColor(resolved.cardFill)
                            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
                        }
                        iconSquare.imageTintList = null
                        iconSquare.setColorFilter(resolved.accent)
                    } else if (iconSquare != null && iconSquare !is android.widget.ImageView) {
                        iconSquare.background = android.graphics.drawable.GradientDrawable().apply {
                            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                            cornerRadius = 8f * density
                            setColor(if (isActiveRow) resolved.accent else resolved.cardStroke)
                        }
                    }
                    val barsContainer = child.getChildAt(1) as? android.widget.LinearLayout
                    if (barsContainer != null) {
                        for (j in 0 until barsContainer.childCount) {
                            barsContainer.getChildAt(j)?.background = android.graphics.drawable.GradientDrawable().apply {
                                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                                cornerRadius = 5f * density
                                setColor(resolved.cardStroke)
                            }
                        }
                    }
                }
            }
        }
        dialogBinding.btnClose.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(resolved.surface)
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
        }
        dialogBinding.btnClose.setColorFilter(resolved.accent)
        dialogBinding.btnSetAsDefault.backgroundTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
        dialogBinding.btnSetAsDefault.setTextColor(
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

        val sizePx = (20 * density).toInt()
        val strokePx = (1.5f * density).toInt().coerceAtLeast(1)
        fun makeRadio(checked: Boolean): android.graphics.drawable.Drawable {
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

        dialogBinding.ivRadioTop.setImageDrawable(makeRadio(false))
        dialogBinding.ivRadioApp.setImageDrawable(makeRadio(true))
        dialogBinding.ivRadioBottom.setImageDrawable(makeRadio(false))

        dialogBinding.btnClose.setSafeOnClickListener { dialog.dismiss() }
        dialogBinding.btnSetAsDefault.setSafeOnClickListener {
            dialog.dismiss()
            openDefaultLauncherPicker()
        }
        dialog.show()
    }

    private fun openDefaultLauncherPicker() {
        try {
            val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
            requestDefaultLauncher()
        }
    }

    private fun showUnavailableScreen(title: String, iconResId: Int) {
        binding.tvUnavailableTitle.text = title
        binding.ivUnavailableIcon.setImageResource(iconResId)
        binding.layoutFeatureUnavailable.visibility = View.VISIBLE
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.layoutFeatureUnavailable.visibility == View.VISIBLE) {
                    binding.layoutFeatureUnavailable.visibility = View.GONE
                } else if (binding.layoutStyleTabContent.visibility == View.VISIBLE) {
                    switchToSettingsTab()
                } else {
                    finish()
                }
            }
        })
    }

    companion object {
        private const val REQUEST_CODE_SET_DEFAULT = 1001
        const val PRIVACY_POLICY = "https://sites.google.com/qtonz.com/lumanexprivacypolicy/home"
    }
}
