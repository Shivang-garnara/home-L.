package com.example.launcherai.ui

import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityLauncherSettingsBinding

/**
 * LauncherAI Settings main hub matching the Figma Launcher Settings 3-column grid design.
 */
class LauncherSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLauncherSettingsBinding
    private val settingsRows = mutableListOf<Pair<View, String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(this, isLightTheme = false, transparentBars = false, hideNavigationBar = true)
        binding = ActivityLauncherSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        initViews()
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
            Pair(binding.rowAddExpenses, "add expenses support"),
            Pair(binding.rowUserReviews, "user reviews feedback rate"),
            Pair(binding.rowShareLauncher, "share launcher"),
            Pair(binding.rowPrivacyPolicy, "privacy policy")
        )

        rows.forEach { (view, keywords) ->
            settingsRows.add(Pair(view, keywords.lowercase()))
        }

        binding.bannerNotDefault.setOnClickListener {
            requestDefaultLauncher()
        }

        binding.btnBackFromUnavailable.setOnClickListener {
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
        binding.btnStylePalette.setOnClickListener { anchor ->
            val popup = android.widget.PopupMenu(this, anchor)
            val types = SurfaceStyleConfig.PaletteType.entries
            types.forEachIndexed { idx, type ->
                popup.menu.add(0, idx, idx, type.label)
            }
            popup.setOnMenuItemClickListener { item ->
                val chosen = types[item.itemId]
                SurfaceStyleConfig.setPaletteType(this, chosen)
                if (chosen == SurfaceStyleConfig.PaletteType.CUSTOM) {
                    NovaColorPickerBottomSheet.newInstance(
                        title = "Custom palette",
                        initialColor = SurfaceStyleConfig.getCustomSeedColor(this),
                        defaultColor = SurfaceStyleConfig.getCustomSeedColor(this)
                    ) { seedColor ->
                        SurfaceStyleConfig.setCustomSeedColor(this, seedColor)
                        applyLauncherSettingsStyle()
                        refreshStyleTabUi()
                    }.show(supportFragmentManager, NovaColorPickerBottomSheet.TAG)
                } else {
                    if (chosen == SurfaceStyleConfig.PaletteType.SYSTEM) {
                        SurfaceStyleConfig.resetSurfaceStyle(this, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS)
                        SurfaceStyleConfig.setNightMode(this, SurfaceStyleConfig.NightMode.DARK)
                        LauncherThemeManager.applyThemeMode(SurfaceStyleConfig.NightMode.DARK.key)
                    }
                    applyLauncherSettingsStyle()
                    refreshStyleTabUi()
                }
                true
            }
            popup.show()
        }

        binding.btnStyleMode.setOnClickListener { anchor ->
            val popup = android.widget.PopupMenu(this, anchor)
            val modes = SurfaceStyleConfig.NightMode.entries
            modes.forEachIndexed { idx, mode ->
                popup.menu.add(0, idx, idx, mode.label)
            }
            popup.setOnMenuItemClickListener { item ->
                val chosen = modes[item.itemId]
                SurfaceStyleConfig.setNightMode(this, chosen)
                LauncherThemeManager.applyThemeMode(chosen.key)
                if (chosen == SurfaceStyleConfig.NightMode.SCHEDULE) {
                    showSchedulePickerDialog()
                } else {
                    applyLauncherSettingsStyle()
                    refreshStyleTabUi()
                }
                true
            }
            popup.show()
        }

        refreshStyleTabUi()
    }

    private fun showSchedulePickerDialog() {
        val times = SurfaceStyleConfig.getScheduleTimes(this)
        android.app.TimePickerDialog(this, { _, startH, startM ->
            android.app.TimePickerDialog(this, { _, endH, endM ->
                SurfaceStyleConfig.setScheduleTimes(this, startH, startM, endH, endM)
                applyLauncherSettingsStyle()
                refreshStyleTabUi()
                Toast.makeText(
                    this,
                    String.format("Dark schedule: %02d:%02d - %02d:%02d", startH, startM, endH, endM),
                    Toast.LENGTH_SHORT
                ).show()
            }, times[2], times[3], true).apply {
                setTitle("Light mode starts at")
            }.show()
        }, times[0], times[1], true).apply {
            setTitle("Dark mode starts at")
        }.show()
    }

    private fun applyLauncherSettingsStyle() {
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
            binding.containerSearchPill.visibility = View.GONE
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
        binding.tvStylePaletteValue.text = SurfaceStyleConfig.getPaletteType(this).label
        binding.tvStyleModeValue.text = SurfaceStyleConfig.getNightMode(this).label

        val container = binding.containerSurfaceStyles
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val rowHeight = (56 * density).toInt()
        val badgeSize = (40 * density).toInt()

        for (surfaceId in SurfaceStyleConfig.SurfaceId.entries) {
            val style = SurfaceStyleConfig.loadSurfaceStyle(this, surfaceId)
            val row = android.widget.LinearLayout(this).apply {
                orientation = android.widget.LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    rowHeight
                )
                val outValue = android.util.TypedValue()
                theme.resolveAttribute(android.R.attr.selectableItemBackground, outValue, true)
                setBackgroundResource(outValue.resourceId)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    startActivity(SurfaceStyleActivity.createIntent(this@LauncherSettingsActivity, surfaceId))
                }
            }

            val tvLabel = android.widget.TextView(this).apply {
                text = surfaceId.title
                textSize = 16f
                typeface = ResourcesCompat.getFont(this@LauncherSettingsActivity, R.font.poppins_medium)
                setTextColor(labelTextColor)
                layoutParams = android.widget.LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }

            val badge = View(this).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(badgeSize, badgeSize)
                background = SurfacePreviewBadgeDrawable(
                    surfaceColor = style.surfaceColor,
                    textColor = style.effectiveTextColor(),
                    accentColor = style.effectiveAccentColor(),
                    showText = surfaceId.showTextBadge
                )
            }

            row.addView(tvLabel)
            row.addView(badge)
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
        binding.tabSettings.setOnClickListener {
            switchToSettingsTab()
        }

        binding.tabStyle.setOnClickListener {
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
                filterSettingsRows(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.btnClearSearch.setOnClickListener {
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

    private fun setupRowListeners() {
        binding.rowHomeScreen.setOnClickListener {
            startActivity(Intent(this, HomeScreenSettingsActivity::class.java))
        }

        binding.rowAppDrawer.setOnClickListener {
            startActivity(Intent(this, AppDrawerSettingsActivity::class.java))
        }

        binding.rowFolders.setOnClickListener {
            startActivity(Intent(this, FolderSettingsActivity::class.java))
        }

        binding.rowSearch.setOnClickListener {
            startActivity(Intent(this, SearchSettingsActivity::class.java))
        }

        binding.rowLookFeel.setOnClickListener {
            startActivity(Intent(this, LookFeelSettingsActivity::class.java))
        }

        binding.rowGesturesInputs.setOnClickListener {
            startActivity(Intent(this, GesturesSettingsActivity::class.java))
        }

        binding.rowFeedPage.setOnClickListener {
            startActivity(Intent(this, FeedPageSettingsActivity::class.java))
        }

        binding.rowSelectDefaultLauncher.setOnClickListener {
            openDefaultLauncherPicker()
        }

        binding.rowLanguage.setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS))
            } catch (_: Exception) {
                showUnavailableScreen(getString(R.string.ls_language), R.drawable.ic_ls_language)
            }
        }

        binding.rowAddExpenses.setOnClickListener {
            showUnavailableScreen(getString(R.string.ls_add_expenses), R.drawable.ic_ls_heart)
        }

        binding.rowUserReviews.setOnClickListener {
            showUnavailableScreen(getString(R.string.ls_user_reviews), R.drawable.ic_ls_reviews)
        }

        binding.rowShareLauncher.setOnClickListener {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, getString(R.string.ls_share_message))
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.ls_share_launcher)))
        }

        binding.rowPrivacyPolicy.setOnClickListener {
            showUnavailableScreen(getString(R.string.ls_privacy_policy), R.drawable.ic_ls_privacy)
        }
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
    }
}
