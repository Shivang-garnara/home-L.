package com.example.launcherai.ui

import android.Manifest
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.launcherai.data.appdata.ResolvedStyle
import com.example.launcherai.R
import com.example.launcherai.ads.AdPresenter
import com.example.launcherai.ads.interManager.InterManager
import com.example.launcherai.base.BaseActivity
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.databinding.ActivitySearchSettingsBinding

class SearchSettingsActivity : BaseActivity<ActivitySearchSettingsBinding>() {

    override fun getAppTheme(): Int = R.style.Theme_NovaDark

    override fun inflateBinding(inflater: LayoutInflater): ActivitySearchSettingsBinding {
        return ActivitySearchSettingsBinding.inflate(inflater)
    }

    private lateinit var prefs: SharedPreferences
    private var activePopup: PopupWindow? = null
    private var microresultsInfoDialog: Dialog? = null
    private var contactPermissionDialog: Dialog? = null

    companion object {
        const val PREFS_NAME = "workspace_prefs"

        const val KEY_SEARCH_MODE = "key_search_mode"
        const val KEY_SEARCH_LIMIT_ONE_ROW = "key_search_limit_one_row"
        const val KEY_SEARCH_MICRORESULTS = "key_search_microresults"
        const val KEY_SEARCH_FOLDERS = "key_search_folders"

        const val KEY_SHORTCUT_SEARCH = "key_shortcut_search"
        const val KEY_CONTACT_SEARCH = "key_contact_search"
        const val KEY_CONTACT_CARD_VIEW = "key_contact_card_view"
        const val KEY_CONTACT_PERMISSION_REQUESTED = "key_contact_permission_requested"
        const val KEY_WEB_SUGGESTIONS = "key_web_suggestions"
        const val KEY_SEARCH_PROVIDERS = "key_search_providers"
        const val KEY_SEARCH_PROVIDERS_ORDER = "key_search_providers_order"
        const val KEY_CUSTOM_SEARCH_PROVIDERS = "key_custom_search_providers"

        const val KEY_RECENT_SEARCH_SHORTCUTS = "key_recent_search_shortcuts"
        const val KEY_PRIVATE_KEYBOARD = "key_private_keyboard"

        const val KEY_SEARCH_BAR_PLACEMENT_HOME = "key_search_bar_placement_home"
        const val KEY_HOME_BAR_RADIUS = "key_home_bar_radius"
        const val KEY_HOME_BAR_SHADOW = "key_home_bar_shadow"
        const val KEY_HOME_BAR_WIREFRAME = "key_home_bar_wireframe"
        const val KEY_HOME_BAR_INTERFACE = "key_home_bar_interface"

        const val KEY_SEARCH_BAR_PLACEMENT_DRAWER = "key_search_bar_placement_drawer"
        const val KEY_DRAWER_BAR_RADIUS = "key_drawer_bar_radius"
        const val KEY_DRAWER_BAR_VOICE = "key_drawer_bar_voice"

        const val KEY_NOVA_NOW_BAR_ENABLED = "key_nova_now_bar_enabled"
        const val KEY_NOVA_NOW_BAR_RADIUS = "key_nova_now_bar_radius"

        val ALL_PROVIDERS = arrayOf(
            "Google", "DuckDuckGo", "Play Store", "Wikipedia",
            "Google Maps", "YouTube", "Google (web)", "YouTube Music", "Spotify"
        )
        val DEFAULT_PROVIDERS = setOf(
            "Google", "DuckDuckGo", "Play Store", "Wikipedia", "Google Maps", "Spotify", "YouTube"
        )

        fun getProviderIconRes(provider: String): Int = when (provider) {
            "Google" -> R.drawable.ic_bar_logo_google_g
            "DuckDuckGo" -> R.drawable.ic_provider_duckduckgo
            "Play Store" -> R.drawable.ic_bar_play_store
            "Wikipedia" -> R.drawable.ic_provider_wikipedia
            "Google Maps" -> R.drawable.ic_provider_maps
            "Spotify" -> R.drawable.ic_provider_spotify
            "YouTube" -> R.drawable.ic_provider_youtube
            "Google (web)" -> R.drawable.ic_provider_google_web
            "YouTube Music" -> R.drawable.ic_provider_youtube_music
            else -> R.drawable.ic_search
        }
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
        setupLayoutAndResults()
        setupShortcutSearchAndProviders()
        setupBehaviorAndPrivacy()
        setupSearchBars()
        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        refreshUi()
        binding.root.postDelayed({
            com.example.launcherai.LauncherApplication.instance.shouldShowResumeAd = true
        }, 1000L)
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        microresultsInfoDialog?.dismiss()
        microresultsInfoDialog = null
        contactPermissionDialog?.dismiss()
        contactPermissionDialog = null
        super.onDestroy()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.accent)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)

        binding.previewContainer.setBackgroundColor(resolved.surface)
        binding.previewBottomDivider.setBackgroundColor(resolved.cardStroke)

        // Section & row titles
        binding.tvLayoutSectionTitle.setTextColor(resolved.textPrimary)
        binding.tvSearchModeLabel.setTextColor(resolved.textPrimary)
        binding.tvSearchColorLabel.setTextColor(resolved.textPrimary)
        binding.ivSearchColorChevron.setColorFilter(resolved.accent)
        binding.ivSearchColorIcon.setColorFilter(resolved.accent)
        binding.tvSearchCornerRadiusLabel.setTextColor(resolved.textPrimary)
        binding.ivSearchCornerRadiusIcon.setColorFilter(resolved.accent)
        binding.tvSearchCornerRadiusValue.setTextColor(resolved.textSecondary)
        binding.btnSearchCornerRadiusMinus.setColorFilter(resolved.accent)
        binding.btnSearchCornerRadiusPlus.setColorFilter(resolved.accent)

        binding.tvLimitOneRowTitle.setTextColor(resolved.textPrimary)
        binding.tvLimitOneRowDesc.setTextColor(resolved.textSecondary)
        binding.tvMicroresultsTitle.setTextColor(resolved.textPrimary)
        binding.tvMicroresultsDesc.setTextColor(resolved.textSecondary)
        binding.ivMicroresultsInfo.setColorFilter(resolved.accent)
        binding.tvShortcutSearchTitle.setTextColor(resolved.textPrimary)
        binding.tvShortcutSearchDesc.setTextColor(resolved.textSecondary)
        binding.tvContactSearchTitle.setTextColor(resolved.textPrimary)
        binding.tvContactSearchDesc.setTextColor(resolved.textSecondary)
        binding.tvContactCardViewTitle.setTextColor(resolved.textPrimary)
        binding.tvContactCardViewDesc.setTextColor(resolved.textSecondary)
        binding.tvWebSuggestionsTitle.setTextColor(resolved.textPrimary)
        binding.tvWebSuggestionsDesc.setTextColor(resolved.textSecondary)
        binding.tvSearchProvidersTitle.setTextColor(resolved.textPrimary)
        binding.tvSearchProvidersSubtitle.setTextColor(resolved.textSecondary)
        binding.tvSearchFoldersTitle.setTextColor(resolved.textPrimary)
        binding.tvSearchFoldersDesc.setTextColor(resolved.textSecondary)
        binding.tvRecentShortcutsTitle.setTextColor(resolved.textPrimary)
        binding.tvRecentShortcutsDesc.setTextColor(resolved.textSecondary)
        binding.tvPrivateKeyboardTitle.setTextColor(resolved.textPrimary)
        binding.tvPrivateKeyboardDesc.setTextColor(resolved.textSecondary)
        binding.tvDesktopSearchBarTitle.setTextColor(resolved.textPrimary)
        binding.tvDesktopSearchBarSubtitle.setTextColor(resolved.textSecondary)
        binding.tvDrawerSearchBarTitle.setTextColor(resolved.textPrimary)
        binding.tvDrawerSearchBarSubtitle.setTextColor(resolved.textSecondary)
        binding.tvNovaNowSearchBarTitle.setTextColor(resolved.textPrimary)
        binding.tvNovaNowSearchBarSubtitle.setTextColor(resolved.textSecondary)

        // Cards using shared SettingsCardStyleHelper
        val cards = listOf(
            binding.rowSearchMode,
            binding.rowSearchColor,
            binding.rowSearchCornerRadius,
            binding.rowLimitOneRow,
            binding.rowMicroresults,
            binding.rowShortcutSearch,
            binding.rowContactSearch,
            binding.rowContactCardView,
            binding.rowWebSuggestions,
            binding.rowSearchProviders,
            binding.rowSearchFolders,
            binding.rowRecentShortcuts,
            binding.rowPrivateKeyboard,
            binding.rowDesktopSearchBar,
            binding.rowDrawerSearchBar,
            binding.rowNovaNowSearchBar
        )
        cards.forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        // Dropdown pills
        binding.tvSearchModeSubtitle.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvSearchModeSubtitle.setTextColor(resolved.textPrimary)
        binding.tvWebSuggestionsSubtitle.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
        binding.tvWebSuggestionsSubtitle.setTextColor(resolved.textPrimary)

        // Checkboxes
        val checkboxes = listOf(
            binding.cbLimitOneRow,
            binding.cbMicroresults,
            binding.cbContactSearch,
            binding.cbContactCardView,
            binding.cbSearchFolders,
            binding.cbRecentShortcuts,
            binding.cbPrivateKeyboard
        )
        checkboxes.forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        // Switch
        binding.swShortcutSearch.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(this, resolved.accent)
    }

    // =========================================================================
    // 1. LAYOUT & ON-DEVICE RESULTS
    // =========================================================================
    private fun setupLayoutAndResults() {
        binding.rowSearchMode.setOnClickListener {
            val modes = arrayOf(
                getString(R.string.search_mode_immersive),
                getString(R.string.search_mode_window)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.tvSearchModeSubtitle, modes) { chosen ->
                prefs.edit().putString(KEY_SEARCH_MODE, chosen).apply()
                refreshUi()
            }
        }

        binding.rowSearchColor.setOnClickListener {
            openActivityWithInter(DockColorActivity.createSearchBarIntent(this, SearchBarConfig.MODE_DESKTOP))
        }

        val initialRadius = prefs.getInt(KEY_HOME_BAR_RADIUS, 16).coerceIn(0, 32)
        binding.sbSearchCornerRadius.progress = initialRadius
        binding.tvSearchCornerRadiusValue.text = "${initialRadius}dp"

        binding.sbSearchCornerRadius.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvSearchCornerRadiusValue.text = "${progress}dp"
                updatePreviewCardRadius(progress)
                if (fromUser) {
                    val homeCfg = SearchBarConfig.load(prefs, SearchBarConfig.MODE_DESKTOP).copy(cornerRadius = progress)
                    SearchBarConfig.save(prefs, homeCfg)
                    prefs.edit().putInt(KEY_HOME_BAR_RADIUS, progress).apply()
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                refreshUi()
            }
        })

        binding.btnSearchCornerRadiusMinus.setOnClickListener {
            val next = (binding.sbSearchCornerRadius.progress - 1).coerceIn(0, 32)
            binding.sbSearchCornerRadius.progress = next
            val homeCfg = SearchBarConfig.load(prefs, SearchBarConfig.MODE_DESKTOP).copy(cornerRadius = next)
            SearchBarConfig.save(prefs, homeCfg)
            prefs.edit().putInt(KEY_HOME_BAR_RADIUS, next).apply()
            refreshUi()
        }

        binding.btnSearchCornerRadiusPlus.setOnClickListener {
            val next = (binding.sbSearchCornerRadius.progress + 1).coerceIn(0, 32)
            binding.sbSearchCornerRadius.progress = next
            val homeCfg = SearchBarConfig.load(prefs, SearchBarConfig.MODE_DESKTOP).copy(cornerRadius = next)
            SearchBarConfig.save(prefs, homeCfg)
            prefs.edit().putInt(KEY_HOME_BAR_RADIUS, next).apply()
            refreshUi()
        }

        binding.cbLimitOneRow.isChecked = prefs.getBoolean(KEY_SEARCH_LIMIT_ONE_ROW, false)
        binding.cbLimitOneRow.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SEARCH_LIMIT_ONE_ROW, isChecked).apply()
        }
        binding.rowLimitOneRow.setOnClickListener { binding.cbLimitOneRow.toggle() }

        binding.cbMicroresults.isChecked = prefs.getBoolean(KEY_SEARCH_MICRORESULTS, true)
        binding.cbMicroresults.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SEARCH_MICRORESULTS, isChecked).apply()
        }
        binding.rowMicroresults.setOnClickListener { binding.cbMicroresults.toggle() }
        binding.ivMicroresultsInfo.setOnClickListener {
            showMicroresultsInfoDialog()
        }

        binding.cbSearchFolders.isChecked = prefs.getBoolean(KEY_SEARCH_FOLDERS, true)
        binding.cbSearchFolders.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SEARCH_FOLDERS, isChecked).apply()
        }
        binding.rowSearchFolders.setOnClickListener { binding.cbSearchFolders.toggle() }
    }

    // =========================================================================
    // 2. SHORTCUT SEARCH & PROVIDERS
    // =========================================================================
    private fun setupShortcutSearchAndProviders() {
        binding.swShortcutSearch.isChecked = prefs.getBoolean(KEY_SHORTCUT_SEARCH, true)
        binding.swShortcutSearch.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHORTCUT_SEARCH, isChecked).apply()
            binding.rowPreviewShortcutSetting.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
        binding.rowShortcutSearch.setOnClickListener { binding.swShortcutSearch.toggle() }

        val hasContactPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        if (hasContactPerm && !prefs.getBoolean(KEY_CONTACT_SEARCH, false)) {
            prefs.edit().putBoolean(KEY_CONTACT_SEARCH, true).apply()
        }
        val contactSearchEnabled = prefs.getBoolean(KEY_CONTACT_SEARCH, false) && hasContactPerm
        binding.cbContactSearch.setOnCheckedChangeListener(null)
        binding.cbContactSearch.isChecked = contactSearchEnabled
        updateContactCardViewEnabled(contactSearchEnabled)

        binding.cbContactSearch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                binding.cbContactSearch.isChecked = false
                showContactPermissionDialog()
            } else {
                prefs.edit().putBoolean(KEY_CONTACT_SEARCH, isChecked).apply()
                updateContactCardViewEnabled(isChecked)
            }
        }
        binding.rowContactSearch.setOnClickListener { binding.cbContactSearch.toggle() }

        binding.cbContactCardView.isChecked = prefs.getBoolean(KEY_CONTACT_CARD_VIEW, true)
        binding.cbContactCardView.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_CONTACT_CARD_VIEW, isChecked).apply()
            updateContactPreviewVisibility(binding.cbContactSearch.isChecked, isChecked)
        }
        binding.rowContactCardView.setOnClickListener {
            if (binding.cbContactSearch.isChecked) {
                binding.cbContactCardView.toggle()
            }
        }

        binding.rowWebSuggestions.setOnClickListener {
            val options = arrayOf(
                getString(R.string.search_web_none),
                getString(R.string.search_web_duckduckgo),
                getString(R.string.search_web_google)
            )
            activePopup?.dismiss()
            activePopup = SetupDropdownPopup.show(this, binding.tvWebSuggestionsSubtitle, options) { chosen ->
                prefs.edit().putString(KEY_WEB_SUGGESTIONS, chosen).apply()
                refreshUi()
            }
        }

        binding.rowSearchProviders.setOnClickListener {
            openActivityWithInter(Intent(this, SearchMoreProvidersActivity::class.java))
        }
    }

    private fun showMicroresultsInfoDialog() {
        if (microresultsInfoDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val infoView = LayoutInflater.from(this).inflate(R.layout.dialog_subgrid_info, null)
        val card = infoView.findViewById<LinearLayout>(R.id.cardSubgridInfo)
        val tvMessage = infoView.findViewById<TextView>(R.id.tvSubgridInfoMessage)
        val btnOk = infoView.findViewById<TextView>(R.id.btnSubgridInfoOk)

        card.background = createOpaqueDialogBackground(resolved)
        tvMessage.text = getString(R.string.search_microresults_info_message)
        tvMessage.setTextColor(resolved.textPrimary)
        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
            setColor(resolved.accent)
        }
        btnOk.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.root.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }

        val infoDialog = Dialog(this).apply {
            window?.apply {
                requestFeature(Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(infoView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                microresultsInfoDialog = null
            }
        }
        btnOk.setOnClickListener { infoDialog.dismiss() }
        microresultsInfoDialog = infoDialog
        infoDialog.show()
        infoDialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.91).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showContactPermissionDialog() {
        if (contactPermissionDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val permView = LayoutInflater.from(this).inflate(R.layout.dialog_contact_permission, null)
        val card = permView.findViewById<LinearLayout>(R.id.cardContactPermission)
        val iconCircle = permView.findViewById<FrameLayout>(R.id.containerContactPermIcon)
        val ivIcon = permView.findViewById<ImageView>(R.id.ivContactPermIcon)
        val tvTitle = permView.findViewById<TextView>(R.id.tvContactPermTitle)
        val tvDesc = permView.findViewById<TextView>(R.id.tvContactPermDesc)
        val btnAllow = permView.findViewById<TextView>(R.id.btnContactPermAllow)
        val btnDeny = permView.findViewById<TextView>(R.id.btnContactPermDeny)

        card.background = createOpaqueDialogBackground(resolved)

        val circleColor = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.accent, 28)
        } else {
            ColorUtils.blendARGB(resolved.cardFill, Color.WHITE, 0.08f)
        }
        iconCircle.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(circleColor)
        }
        ivIcon.setColorFilter(resolved.accent)
        tvTitle.setTextColor(resolved.textPrimary)
        tvDesc.setTextColor(resolved.textSecondary)

        val btnRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
        btnAllow.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(resolved.accent)
        }
        btnAllow.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        val denyFill = ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 20 else 28)
        btnDeny.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(denyFill)
            setStroke(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                resolved.accent
            )
        }
        btnDeny.setTextColor(resolved.textPrimary)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            binding.root.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }

        val permDialog = Dialog(this).apply {
            window?.apply {
                requestFeature(Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(permView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.root.setRenderEffect(null)
                }
                contactPermissionDialog = null
            }
        }

        btnAllow.setOnClickListener {
            permDialog.dismiss()
            val wasRequested = prefs.getBoolean(KEY_CONTACT_PERMISSION_REQUESTED, false)
            val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                this, Manifest.permission.READ_CONTACTS
            )
            if (wasRequested && !shouldShowRationale) {
                openAppSettings()
            } else {
                prefs.edit().putBoolean(KEY_CONTACT_PERMISSION_REQUESTED, true).apply()
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_CONTACTS), 201)
            }
        }
        btnDeny.setOnClickListener {
            permDialog.dismiss()
        }

        contactPermissionDialog = permDialog
        permDialog.show()
        permDialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.86).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun openAppSettings() {
        try {
            com.example.launcherai.LauncherApplication.instance.shouldShowResumeAd = false
            com.ads.qtonz.admob.AppOpenManager.getInstance().disableAppResume()
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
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

    private fun updateContactCardViewEnabled(contactSearchEnabled: Boolean) {
        binding.rowContactCardView.alpha = if (contactSearchEnabled) 1.0f else 0.5f
        binding.cbContactCardView.isEnabled = contactSearchEnabled
        updateContactPreviewVisibility(contactSearchEnabled, binding.cbContactCardView.isChecked)
    }

    private fun updateContactPreviewVisibility(
        contactSearchEnabled: Boolean,
        contactCardViewEnabled: Boolean
    ) {
        binding.rowPreviewContact.visibility = if (contactSearchEnabled) View.VISIBLE else View.GONE
        binding.containerPreviewContactActions.visibility =
            if (contactSearchEnabled && contactCardViewEnabled) View.VISIBLE else View.GONE
    }

    // =========================================================================
    // 3. BEHAVIOR & PRIVACY
    // =========================================================================
    private fun setupBehaviorAndPrivacy() {
        binding.cbRecentShortcuts.isChecked = prefs.getBoolean(KEY_RECENT_SEARCH_SHORTCUTS, false)
        binding.cbRecentShortcuts.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_RECENT_SEARCH_SHORTCUTS, isChecked).apply()
        }
        binding.rowRecentShortcuts.setOnClickListener { binding.cbRecentShortcuts.toggle() }

        binding.cbPrivateKeyboard.isChecked = prefs.getBoolean(KEY_PRIVATE_KEYBOARD, false)
        binding.cbPrivateKeyboard.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_PRIVATE_KEYBOARD, isChecked).apply()
        }
        binding.rowPrivateKeyboard.setOnClickListener { binding.cbPrivateKeyboard.toggle() }
    }

    private fun openActivityWithInter(intent: Intent) {
        InterManager.showInterAd(this) {
            startActivity(intent)
        }
    }

    // =========================================================================
    // 4. SEARCH BARS
    // =========================================================================
    private fun setupSearchBars() {
        binding.rowDesktopSearchBar.setOnClickListener {
            openActivityWithInter(Intent(this, SearchBarSettingsActivity::class.java).apply {
                putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_DESKTOP)
            })
        }

        binding.rowDrawerSearchBar.setOnClickListener {
            openActivityWithInter(Intent(this, SearchBarSettingsActivity::class.java).apply {
                putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_DRAWER)
            })
        }

        binding.rowNovaNowSearchBar.setOnClickListener {
            openActivityWithInter(Intent(this, SearchBarSettingsActivity::class.java).apply {
                putExtra(SearchBarSettingsActivity.EXTRA_MODE, SearchBarConfig.MODE_NOVA_NOW)
            })
        }
    }

    private fun updatePreviewCardRadius(radiusDp: Int) {
        val density = resources.displayMetrics.density
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusDp * density
            setColor(ContextCompat.getColor(this@SearchSettingsActivity, R.color.ls_card_bg))
            setStroke(
                resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                ContextCompat.getColor(this@SearchSettingsActivity, R.color.ls_card_stroke)
            )
        }
        binding.cardSearchPreview.background = bg
    }

    private fun refreshUi() {
        binding.tvSearchModeSubtitle.text = prefs.getString(KEY_SEARCH_MODE, getString(R.string.search_mode_immersive))
            ?: getString(R.string.search_mode_immersive)
        binding.tvWebSuggestionsSubtitle.text = prefs.getString(KEY_WEB_SUGGESTIONS, getString(R.string.search_web_google))
            ?: getString(R.string.search_web_google)

        val providers = prefs.getStringSet(KEY_SEARCH_PROVIDERS, DEFAULT_PROVIDERS) ?: DEFAULT_PROVIDERS
        val customProviders = prefs.getStringSet(KEY_CUSTOM_SEARCH_PROVIDERS, emptySet()) ?: emptySet()
        val allKnown = (ALL_PROVIDERS.toList() + customProviders).distinct()
        val savedOrderRaw = prefs.getString(KEY_SEARCH_PROVIDERS_ORDER, null)
        val orderedAll = if (!savedOrderRaw.isNullOrBlank()) {
            val savedList = savedOrderRaw.split("|").filter { it.isNotBlank() && allKnown.contains(it) }
            savedList + allKnown.filter { !savedList.contains(it) }
        } else {
            allKnown
        }
        val orderedProviders = orderedAll.filter { providers.contains(it) }
        val providerText = if (orderedProviders.isEmpty()) "None" else orderedProviders.joinToString(", ")
        binding.tvSearchProvidersSubtitle.text = providerText

        // Populate Figma-style provider icon row in preview card
        populatePreviewProviderIcons(orderedProviders)

        val shortcutEnabled = prefs.getBoolean(KEY_SHORTCUT_SEARCH, true)
        binding.rowPreviewShortcutSetting.visibility = if (shortcutEnabled) View.VISIBLE else View.GONE

        val hasContactPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (hasContactPerm && !prefs.getBoolean(KEY_CONTACT_SEARCH, false)) {
            prefs.edit().putBoolean(KEY_CONTACT_SEARCH, true).apply()
        }
        val contactEnabled = prefs.getBoolean(KEY_CONTACT_SEARCH, false) && hasContactPerm
        binding.cbContactSearch.setOnCheckedChangeListener(null)
        binding.cbContactSearch.isChecked = contactEnabled
        binding.cbContactSearch.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                binding.cbContactSearch.isChecked = false
                showContactPermissionDialog()
            } else {
                prefs.edit().putBoolean(KEY_CONTACT_SEARCH, isChecked).apply()
                updateContactCardViewEnabled(isChecked)
            }
        }
        val contactCardEnabled = prefs.getBoolean(KEY_CONTACT_CARD_VIEW, true)
        updateContactCardViewEnabled(contactEnabled)
        updateContactPreviewVisibility(contactEnabled, contactCardEnabled)

        val placementMap = mapOf(
            "NONE" to "None", "WIDGET" to "Widget",
            "DOCK_ABOVE" to "Dock (Above icons)", "DOCK_BELOW" to "Dock (Below icons)",
            "PERSISTENT" to "Persistent"
        )
        val homeCfg = SearchBarConfig.load(prefs, SearchBarConfig.MODE_DESKTOP)
        val drawerCfg = SearchBarConfig.load(prefs, SearchBarConfig.MODE_DRAWER)
        val novaNowCfg = SearchBarConfig.load(prefs, SearchBarConfig.MODE_NOVA_NOW)

        val radius = homeCfg.cornerRadius.coerceIn(0, 32)
        if (binding.sbSearchCornerRadius.progress != radius) {
            binding.sbSearchCornerRadius.progress = radius
        }
        binding.tvSearchCornerRadiusValue.text = "${radius}dp"
        updatePreviewCardRadius(radius)

        val homePlace = placementMap[homeCfg.placement] ?: "Dock (Below icons)"
        binding.tvDesktopSearchBarSubtitle.text = "$homePlace • ${homeCfg.cornerRadius}dp radius"

        val drawerActionsCount = drawerCfg.enabledActions.size
        binding.tvDrawerSearchBarSubtitle.text = "${drawerCfg.placement} • ${drawerCfg.cornerRadius}dp radius • $drawerActionsCount action(s)"

        binding.tvNovaNowSearchBarSubtitle.text = if (novaNowCfg.enabled) {
            "Enabled • ${novaNowCfg.cornerRadius}% corner radius"
        } else {
            "Disabled"
        }

        // Update Top Live Search Bar Preview header bar
        val density = resources.displayMetrics.density
        binding.previewSearchBar.elevation = if (homeCfg.hasShadow) 4f * density else 0f
        binding.tvPreviewSearchHint.setTextColor(ContextCompat.getColor(this, R.color.white))
        val logoRes = when (homeCfg.logoStyle) {
            SearchBarConfig.LOGO_CALENDAR_SEARCH -> R.drawable.ic_bar_logo_calendar_search
            SearchBarConfig.LOGO_MAGNIFIER -> R.drawable.ic_search
            SearchBarConfig.LOGO_GOOGLE_G -> R.drawable.ic_bar_logo_google_g
            else -> R.drawable.ic_bar_logo_nova_dots
        }
        binding.ivPreviewLogo.setImageResource(logoRes)
        if (homeCfg.isMonochrome || homeCfg.logoStyle == SearchBarConfig.LOGO_MAGNIFIER) {
            binding.ivPreviewLogo.setColorFilter(homeCfg.effectiveAccentColor())
        } else {
            binding.ivPreviewLogo.clearColorFilter()
        }
    }

    private fun populatePreviewProviderIcons(orderedProviders: List<String>) {
        binding.containerPreviewProviderIcons.removeAllViews()
        if (orderedProviders.isEmpty()) return

        val iconSize = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._19sdp)
        val smallCountGap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)
        val distributeEvenly = orderedProviders.size > 4

        orderedProviders.forEachIndexed { index, provider ->
            val iconRes = getProviderIconRes(provider)
            val iv = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                    if (!distributeEvenly && index < orderedProviders.lastIndex) {
                        marginEnd = smallCountGap
                    }
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                setImageResource(iconRes)
                contentDescription = provider
            }
            binding.containerPreviewProviderIcons.addView(iv)

            if (distributeEvenly && index < orderedProviders.lastIndex) {
                val spacer = android.widget.Space(this).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                }
                binding.containerPreviewProviderIcons.addView(spacer)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 201) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            prefs.edit()
                .putBoolean(KEY_CONTACT_SEARCH, granted)
                .putBoolean(KEY_CONTACT_PERMISSION_REQUESTED, true)
                .apply()
            binding.cbContactSearch.isChecked = granted
            updateContactCardViewEnabled(granted)
            if (!granted) {
                Toast.makeText(this, R.string.contacts_permission_denied_toast, Toast.LENGTH_SHORT).show()
            }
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
