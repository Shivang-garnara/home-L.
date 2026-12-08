package com.example.launcherai.ui

import android.app.Dialog
import android.app.WallpaperManager
import android.content.Context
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
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import com.example.launcherai.databinding.ActivityIconStyleBinding
import com.example.launcherai.icons.IconPackManager
import com.example.launcherai.icons.IconShapeMasker

/**
 * Dedicated Icon Style screen opened from Look & feel -> Icon style.
 * Matches Figma design with 4-icon live wallpaper preview, Icon theme,
 * Icon Shape grid (Rounded square, Round, Squircle, Flower, More, Custom),
 * and Reshape legacy icons / Adaptive icon animations / Shadow / Android 7.1 icons checkboxes.
 */
class IconStyleActivity : AppCompatActivity() {

    private lateinit var binding: ActivityIconStyleBinding
    private lateinit var prefs: SharedPreferences
    private var activeDialog: Dialog? = null
    private var activePopup: PopupWindow? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        binding = ActivityIconStyleBinding.inflate(layoutInflater)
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

        prefs = getSharedPreferences(LookFeelSettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        binding.btnBack.setOnClickListener { finish() }

        setupWallpaperBackdrop()
        setupViews()
        applyTheme()
        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        applyTheme()
        refreshAll()
    }

    override fun onDestroy() {
        activePopup?.dismiss()
        activePopup = null
        activeDialog?.dismiss()
        activeDialog = null
        super.onDestroy()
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

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.textPrimary)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)
        binding.previewBottomDivider.setBackgroundColor(resolved.cardStroke)

        listOf(
            binding.rowIconTheme,
            binding.cardIconShapes,
            binding.rowReshapeLegacy,
            binding.rowAdaptiveAnimations,
            binding.rowIconShadow,
            binding.rowAndroid71Icons
        ).forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        listOf(
            binding.tvIconThemeTitle,
            binding.tvIconShapeSectionTitle,
            binding.tvReshapeLegacyTitle,
            binding.tvAdaptiveAnimationsTitle,
            binding.tvIconShadowTitle,
            binding.tvAndroid71IconsTitle,
            binding.tvShapeMore,
            binding.tvShapeCustom
        ).forEach { it.setTextColor(resolved.textPrimary) }

        listOf(
            binding.tvIconThemeSubtitle,
            binding.tvReshapeLegacyDesc,
            binding.tvAdaptiveAnimationsDesc,
            binding.tvIconShadowDesc,
            binding.tvAndroid71IconsDesc
        ).forEach { it.setTextColor(resolved.textSecondary) }

        listOf(
            binding.cbReshapeLegacy,
            binding.cbAdaptiveAnimations,
            binding.cbIconShadow,
            binding.cbAndroid71Icons
        ).forEach { cb ->
            cb.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        }

        val tileColor = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.accent, 28)
        } else {
            ColorUtils.blendARGB(resolved.cardFill, Color.WHITE, 0.10f)
        }
        val tileRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
        binding.tileShapeMore.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = tileRadius
            setColor(tileColor)
        }
        binding.tileShapeCustom.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = tileRadius
            setColor(tileColor)
        }
        binding.ivShapeMore.setColorFilter(resolved.textPrimary)
        binding.ivShapeCustom.setColorFilter(resolved.textPrimary)
    }

    private fun setupViews() {
        binding.rowIconTheme.setOnClickListener { showIconThemeDialog() }

        fun selectShape(shapeName: String) {
            prefs.edit().putString(LookFeelSettingsActivity.KEY_ICON_SHAPE, shapeName).apply()
            refreshAll()
        }

        binding.btnShapeRoundedSquare.setOnClickListener { selectShape("Rounded square") }
        binding.btnShapeRound.setOnClickListener { selectShape("Round") }
        binding.btnShapeSquircle.setOnClickListener { selectShape("Squircle") }
        binding.btnShapeFlower.setOnClickListener { selectShape("Flower") }
        binding.btnShapeMore.setOnClickListener { showMoreShapesDialog() }
        binding.btnShapeCustom.setOnClickListener { showCustomizeShapeDialog() }

        binding.cbReshapeLegacy.isChecked =
            prefs.getBoolean(LookFeelSettingsActivity.KEY_RESHAPE_LEGACY_ICONS, true)
        binding.cbReshapeLegacy.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(LookFeelSettingsActivity.KEY_RESHAPE_LEGACY_ICONS, isChecked).apply()
            updateLivePreview()
        }
        binding.rowReshapeLegacy.setOnClickListener { binding.cbReshapeLegacy.toggle() }

        binding.cbAdaptiveAnimations.isChecked =
            prefs.getBoolean(LookFeelSettingsActivity.KEY_ADAPTIVE_ICON_ANIMATIONS, true)
        binding.cbAdaptiveAnimations.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(LookFeelSettingsActivity.KEY_ADAPTIVE_ICON_ANIMATIONS, isChecked).apply()
        }
        binding.rowAdaptiveAnimations.setOnClickListener { binding.cbAdaptiveAnimations.toggle() }

        binding.cbIconShadow.isChecked =
            prefs.getBoolean(LookFeelSettingsActivity.KEY_ICON_SHADOW, true)
        binding.cbIconShadow.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(LookFeelSettingsActivity.KEY_ICON_SHADOW, isChecked).apply()
            updateLivePreview()
        }
        binding.rowIconShadow.setOnClickListener { binding.cbIconShadow.toggle() }

        binding.cbAndroid71Icons.isChecked =
            prefs.getBoolean(LookFeelSettingsActivity.KEY_ANDROID_71_ICONS, false)
        binding.cbAndroid71Icons.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(LookFeelSettingsActivity.KEY_ANDROID_71_ICONS, isChecked).apply()
            Toast.makeText(this, "Icon style updated", Toast.LENGTH_SHORT).show()
        }
        binding.rowAndroid71Icons.setOnClickListener { binding.cbAndroid71Icons.toggle() }
    }

    private fun refreshAll() {
        refreshShapeGrid()
        updateLivePreview()
    }

    private fun refreshShapeGrid() {
        val resolved = SettingsCardStyleHelper.resolve(this)
        val currentShape = prefs.getString(
            LookFeelSettingsActivity.KEY_ICON_SHAPE,
            "Rounded square"
        ) ?: "Rounded square"
        val thumbSizePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._42sdp)
        val unselectedColor = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.textPrimary, 75)
        } else {
            Color.parseColor("#AEAEAE")
        }

        val items = listOf(
            Triple("Rounded square", binding.ivShapeRoundedSquare, Pair(binding.ivCheckRoundedSquare, binding.tvShapeRoundedSquare)),
            Triple("Round", binding.ivShapeRound, Pair(binding.ivCheckRound, binding.tvShapeRound)),
            Triple("Squircle", binding.ivShapeSquircle, Pair(binding.ivCheckSquircle, binding.tvShapeSquircle)),
            Triple("Flower", binding.ivShapeFlower, Pair(binding.ivCheckFlower, binding.tvShapeFlower))
        )

        items.forEach { (shapeName, ivThumb, checkAndLabel) ->
            val selected = currentShape.equals(shapeName, ignoreCase = true)
            val color = if (selected) resolved.accent else unselectedColor
            ivThumb.setImageDrawable(
                IconShapeMasker.createShapeThumbnail(this, shapeName, thumbSizePx, color)
            )
            checkAndLabel.first.visibility = if (selected) View.VISIBLE else View.GONE
            checkAndLabel.second.setTextColor(if (selected) resolved.accent else resolved.textPrimary)
        }

        val isMoreSelected = currentShape.lowercase() !in listOf("rounded square", "round", "squircle", "flower")
        binding.tvShapeMore.setTextColor(if (isMoreSelected) resolved.accent else resolved.textPrimary)
    }

    private fun updateLivePreview() {
        val currentShape = prefs.getString(
            LookFeelSettingsActivity.KEY_ICON_SHAPE,
            "Rounded square"
        ) ?: "Rounded square"
        val currentSize = prefs.getInt(
            LookFeelSettingsActivity.KEY_ICON_SIZE_PERCENT,
            LookFeelSettingsActivity.DEFAULT_ICON_SIZE_PERCENT
        )
        val selectedPack = prefs.getString(LookFeelSettingsActivity.KEY_SELECTED_ICON_PACK, "") ?: ""
        val hasShadow = prefs.getBoolean(LookFeelSettingsActivity.KEY_ICON_SHADOW, true)
        val reshapeLegacy = prefs.getBoolean(LookFeelSettingsActivity.KEY_RESHAPE_LEGACY_ICONS, true)

        val density = resources.displayMetrics.density
        val basePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._42sdp)
        val targetSizePx = (basePx * (currentSize / 100f)).toInt()
            .coerceIn((32 * density).toInt(), (54 * density).toInt())

        val baseDrawables = arrayOf(
            ContextCompat.getDrawable(this, R.mipmap.ic_launcher) ?: packageManager.defaultActivityIcon,
            ContextCompat.getDrawable(this, R.drawable.ic_messages) ?: packageManager.defaultActivityIcon,
            ContextCompat.getDrawable(this, R.drawable.ic_browser) ?: packageManager.defaultActivityIcon,
            ContextCompat.getDrawable(this, R.drawable.ic_look_feel_icon_style) ?: packageManager.defaultActivityIcon
        )
        val imageViews = arrayOf(
            binding.ivPreview1,
            binding.ivPreview2,
            binding.ivPreview3,
            binding.ivPreview4
        )
        val samplePkgs = arrayOf(
            packageName,
            "com.android.messaging",
            "com.android.chrome",
            "com.android.settings"
        )

        for (i in 0 until 4) {
            val iv = imageViews[i]
            var rawDrawable = baseDrawables[i]
            if (selectedPack.isNotBlank()) {
                val packDrawable = IconPackManager.getIconDrawable(this, selectedPack, samplePkgs[i], rawDrawable)
                if (packDrawable != null) {
                    rawDrawable = packDrawable
                }
            }

            val masked = IconShapeMasker.createMaskedIcon(
                context = this,
                originalDrawable = rawDrawable,
                shapeName = currentShape,
                scalePercent = currentSize,
                targetSizePx = targetSizePx,
                reshapeLegacy = reshapeLegacy
            )

            iv.layoutParams = iv.layoutParams.apply {
                width = targetSizePx
                height = targetSizePx
            }
            iv.setImageDrawable(masked ?: rawDrawable)
            iv.elevation = if (hasShadow) 6f * density else 0f
        }
    }

    private fun showMoreShapesDialog() {
        val moreDialog = MoreShapesDialogFragment.newInstance()
        moreDialog.onShapeSelectedListener = { chosen ->
            prefs.edit().putString(LookFeelSettingsActivity.KEY_ICON_SHAPE, chosen).apply()
            refreshAll()
        }
        moreDialog.show(supportFragmentManager, MoreShapesDialogFragment.TAG)
    }

    private fun showIconThemeDialog() {
        if (activeDialog?.isShowing == true) return
        val iconPacks = IconPackManager.getInstalledIconPacks(this)
        val selectedPkg = prefs.getString(KEY_SELECTED_ICON_PACK_REF, "") ?: ""
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._16sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        }
        headerRow.addView(TextView(this).apply {
            text = getString(R.string.icon_style_theme_title)
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })

        val btnMenu = ImageButton(this).apply {
            val size = (24 * density).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = null
            setPadding(0, 0, 0, 0)
            setImageResource(R.drawable.ic_more_vert_white)
            setColorFilter(resolved.textPrimary)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            contentDescription = getString(R.string.icon_style_reset_custom_icon)
        }
        headerRow.addView(btnMenu)
        container.addView(headerRow)

        var dialogRef: Dialog? = null

        // Installed icon packs (showing "Style" for default system entry)
        iconPacks.forEachIndexed { index, pack ->
            val label = if (index == 0 && pack.packageName.isBlank()) {
                getString(R.string.icon_style_theme_style)
            } else {
                pack.label
            }
            val isSelected = pack.packageName == selectedPkg || (selectedPkg.isBlank() && index == 0)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, (6 * density).toInt(), 0, (6 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            row.addView(TextView(this).apply {
                text = label
                textSize = 15f
                setTextColor(resolved.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.setOnClickListener {
                prefs.edit().putString(LookFeelSettingsActivity.KEY_SELECTED_ICON_PACK, pack.packageName).apply()
                Toast.makeText(this, "Icon theme: $label", Toast.LENGTH_SHORT).show()
                refreshAll()
                dialogRef?.dismiss()
            }
            container.addView(row)
        }

        btnMenu.setOnClickListener { anchor ->
            showResetCustomIconPopup(anchor, resolved) {
                dialogRef?.dismiss()
                showResetAllCustomIconsConfirmDialog {
                    prefs.edit()
                        .putString(LookFeelSettingsActivity.KEY_SELECTED_ICON_PACK, "")
                        .putString(LookFeelSettingsActivity.KEY_ICON_SHAPE, "Rounded square")
                        .putInt(
                            LookFeelSettingsActivity.KEY_ICON_SIZE_PERCENT,
                            LookFeelSettingsActivity.DEFAULT_ICON_SIZE_PERCENT
                        )
                        .apply()
                    Toast.makeText(
                        this,
                        getString(R.string.icon_style_reset_custom_icon_done),
                        Toast.LENGTH_SHORT
                    ).show()
                    refreshAll()
                }
            }
        }

        val dialog = buildThemedDialog(container)
        dialogRef = dialog
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showResetAllCustomIconsConfirmDialog(onConfirm: () -> Unit) {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        container.addView(TextView(this).apply {
            text = getString(R.string.icon_style_reset_confirm_title)
            textSize = 17f
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = (6 * density).toInt() }
        })

        container.addView(TextView(this).apply {
            text = getString(R.string.icon_style_reset_confirm_desc)
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(resolved.textSecondary)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        })

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val btnRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
        val btnHeight = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._38sdp)
        val btnGap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)

        val btnCancel = TextView(this).apply {
            text = getString(android.R.string.cancel)
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = btnRadius
                setColor(ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 20 else 28))
                setStroke(
                    resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                    resolved.accent
                )
            }
            layoutParams = LinearLayout.LayoutParams(0, btnHeight, 1f).apply {
                marginEnd = btnGap
            }
        }

        val btnReset = TextView(this).apply {
            text = getString(R.string.icon_style_reset_action)
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = btnRadius
                setColor(resolved.accent)
            }
            layoutParams = LinearLayout.LayoutParams(0, btnHeight, 1f)
        }

        btnRow.addView(btnCancel)
        btnRow.addView(btnReset)
        container.addView(btnRow)

        val dialog = buildThemedDialog(container)
        btnCancel.setOnClickListener { dialog.dismiss() }
        btnReset.setOnClickListener {
            dialog.dismiss()
            onConfirm()
        }
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showResetCustomIconPopup(
        anchor: View,
        resolved: SettingsCardStyleHelper.ResolvedStyle,
        onReset: () -> Unit
    ) {
        activePopup?.dismiss()
        val padH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)
        val padV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._9sdp)
        val popupBgColor = if (resolved.isLight) {
            resolved.cardFill or 0xFF000000.toInt()
        } else {
            ColorUtils.blendARGB(resolved.cardFill or 0xFF000000.toInt(), Color.WHITE, 0.06f)
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
                setColor(popupBgColor)
                setStroke(
                    resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                    resolved.cardStroke
                )
            }
            addView(TextView(this@IconStyleActivity).apply {
                text = getString(R.string.icon_style_reset_custom_icon)
                textSize = 14f
                setTextColor(resolved.textPrimary)
            })
        }
        card.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )

        val popup = PopupWindow(
            card,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            elevation = resources.getDimension(com.intuit.sdp.R.dimen._8sdp)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        card.setOnClickListener {
            popup.dismiss()
            onReset()
        }
        activePopup = popup
        val xOff = anchor.width - card.measuredWidth
        val yOff = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp)
        popup.showAsDropDown(anchor, xOff, yOff)
    }

    private fun showCustomSizeDialog() {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val density = resources.displayMetrics.density
        val pad = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._18sdp)
        val gap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._12sdp)

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = createOpaqueDialogBackground(resolved)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
        }
        headerRow.addView(TextView(this).apply {
            text = getString(R.string.icon_style_custom_size_title)
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(resolved.textPrimary)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        val curSize = prefs.getInt(
            LookFeelSettingsActivity.KEY_ICON_SIZE_PERCENT,
            LookFeelSettingsActivity.DEFAULT_ICON_SIZE_PERCENT
        )
        val tvVal = TextView(this).apply {
            text = "$curSize%"
            textSize = 14f
            setTextColor(resolved.textSecondary)
        }
        headerRow.addView(tvVal)
        container.addView(headerRow)

        val sbSize = SeekBar(this).apply {
            max = LookFeelSettingsActivity.MAX_ICON_SIZE - LookFeelSettingsActivity.MIN_ICON_SIZE
            progress = (curSize - LookFeelSettingsActivity.MIN_ICON_SIZE).coerceIn(
                0,
                LookFeelSettingsActivity.MAX_ICON_SIZE - LookFeelSettingsActivity.MIN_ICON_SIZE
            )
            progressDrawable = ContextCompat.getDrawable(this@IconStyleActivity, R.drawable.seekbar_track_cyan)
            thumb = ContextCompat.getDrawable(this@IconStyleActivity, R.drawable.seekbar_thumb_cyan)
            splitTrack = false
            progressTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = gap }
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val size = LookFeelSettingsActivity.MIN_ICON_SIZE + progress
                    tvVal.text = "$size%"
                    if (fromUser) {
                        prefs.edit().putInt(LookFeelSettingsActivity.KEY_ICON_SIZE_PERCENT, size).apply()
                        updateLivePreview()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        container.addView(sbSize)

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
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showCustomizeShapeDialog() {
        if (activeDialog?.isShowing == true) return
        val resolved = SettingsCardStyleHelper.resolve(this)
        val view = android.view.LayoutInflater.from(this)
            .inflate(R.layout.dialog_customize_icon_shape, null)

        val card = view.findViewById<LinearLayout>(R.id.cardCustomizeShape)
        card.background = createOpaqueDialogBackground(resolved)
        view.findViewById<TextView>(R.id.tvCustomizeTitle).setTextColor(resolved.textPrimary)

        val accentTint = android.content.res.ColorStateList.valueOf(resolved.accent)
        val modes = arrayOf(
            getString(R.string.icon_style_corner_mode_crop),
            getString(R.string.folder_icon_shape_round),
            getString(R.string.folder_icon_shape_squircle)
        )

        data class CornerSpec(
            val labelId: Int,
            val iconId: Int,
            val valueId: Int,
            val minusId: Int,
            val seekId: Int,
            val plusId: Int,
            val modeId: Int,
            val prefValKey: String,
            val prefModeKey: String,
            var value: Int = 0,
            var mode: String = "Crop"
        )

        val corners = listOf(
            CornerSpec(
                R.id.tvTopLeftLabel, R.id.ivTopLeftCorner, R.id.tvTopLeftValue,
                R.id.btnTopLeftMinus, R.id.sbTopLeft, R.id.btnTopLeftPlus,
                R.id.tvTopLeftMode, "key_custom_shape_tl", "key_custom_shape_tl_mode"
            ),
            CornerSpec(
                R.id.tvTopRightLabel, R.id.ivTopRightCorner, R.id.tvTopRightValue,
                R.id.btnTopRightMinus, R.id.sbTopRight, R.id.btnTopRightPlus,
                R.id.tvTopRightMode, "key_custom_shape_tr", "key_custom_shape_tr_mode"
            ),
            CornerSpec(
                R.id.tvBottomLeftLabel, R.id.ivBottomLeftCorner, R.id.tvBottomLeftValue,
                R.id.btnBottomLeftMinus, R.id.sbBottomLeft, R.id.btnBottomLeftPlus,
                R.id.tvBottomLeftMode, "key_custom_shape_bl", "key_custom_shape_bl_mode"
            ),
            CornerSpec(
                R.id.tvBottomRightLabel, R.id.ivBottomRightCorner, R.id.tvBottomRightValue,
                R.id.btnBottomRightMinus, R.id.sbBottomRight, R.id.btnBottomRightPlus,
                R.id.tvBottomRightMode, "key_custom_shape_br", "key_custom_shape_br_mode"
            )
        )

        corners.forEach { c ->
            c.value = prefs.getInt(c.prefValKey, 0).coerceIn(0, 100)
            c.mode = prefs.getString(c.prefModeKey, modes[0]) ?: modes[0]

            val tvLabel = view.findViewById<TextView>(c.labelId)
            val ivCorner = view.findViewById<ImageView>(c.iconId)
            val tvVal = view.findViewById<TextView>(c.valueId)
            val btnMinus = view.findViewById<ImageButton>(c.minusId)
            val sb = view.findViewById<SeekBar>(c.seekId)
            val btnPlus = view.findViewById<ImageButton>(c.plusId)
            val tvMode = view.findViewById<TextView>(c.modeId)

            tvLabel.setTextColor(resolved.textPrimary)
            ivCorner.setColorFilter(resolved.textPrimary)
            tvVal.setTextColor(resolved.textPrimary)
            tvVal.text = "${c.value}%"
            btnMinus.setColorFilter(resolved.textSecondary)
            btnPlus.setColorFilter(resolved.textSecondary)
            sb.progressTintList = accentTint
            sb.progress = c.value

            tvMode.background = SettingsCardStyleHelper.createDropdownPillBackground(this, resolved)
            tvMode.setTextColor(resolved.textPrimary)
            tvMode.text = c.mode

            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    c.value = progress
                    tvVal.text = "${progress}%"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
            btnMinus.setOnClickListener {
                val next = (c.value - 5).coerceIn(0, 100)
                c.value = next
                sb.progress = next
                tvVal.text = "${next}%"
            }
            btnPlus.setOnClickListener {
                val next = (c.value + 5).coerceIn(0, 100)
                c.value = next
                sb.progress = next
                tvVal.text = "${next}%"
            }
            tvMode.setOnClickListener {
                activePopup?.dismiss()
                activePopup = showCornerModeDropdown(tvMode, modes, resolved) { chosen ->
                    c.mode = chosen
                    tvMode.text = chosen
                }
            }
        }

        val btnCancel = view.findViewById<TextView>(R.id.btnCustomizeCancel)
        val btnOk = view.findViewById<TextView>(R.id.btnCustomizeOk)
        val btnRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)

        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 20 else 28))
            setStroke(resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp), resolved.accent)
        }
        btnCancel.setTextColor(resolved.textPrimary)

        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(resolved.accent)
        }
        btnOk.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        val dialog = buildThemedDialog(view)
        btnCancel.setOnClickListener { dialog.dismiss() }
        btnOk.setOnClickListener {
            val ed = prefs.edit()
            corners.forEach { c ->
                ed.putInt(c.prefValKey, c.value)
                ed.putString(c.prefModeKey, c.mode)
            }
            ed.putString(LookFeelSettingsActivity.KEY_ICON_SHAPE, "Custom").apply()
            refreshAll()
            dialog.dismiss()
        }
        activeDialog = dialog
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun showCornerModeDropdown(
        anchor: View,
        options: Array<String>,
        resolved: SettingsCardStyleHelper.ResolvedStyle,
        onSelected: (String) -> Unit
    ): PopupWindow {
        val padH = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._14sdp)
        val padV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._10sdp)
        val itemPadV = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp)
        val dividerHeight = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp)
        val dividerMargin = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._3sdp)

        val popupBgColor = if (resolved.isLight) {
            resolved.cardFill or 0xFF000000.toInt()
        } else {
            ColorUtils.blendARGB(resolved.cardFill or 0xFF000000.toInt(), Color.WHITE, 0.06f)
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = resources.getDimension(com.intuit.sdp.R.dimen._10sdp)
                setColor(popupBgColor)
                setStroke(
                    resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp),
                    resolved.cardStroke
                )
            }
        }

        val minW = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._105sdp)
        var popupRef: PopupWindow? = null

        options.forEachIndexed { index, option ->
            val tv = TextView(this).apply {
                text = option
                textSize = 14f
                setTextColor(resolved.textPrimary)
                setPadding(0, itemPadV, 0, itemPadV)
                setOnClickListener {
                    popupRef?.dismiss()
                    onSelected(option)
                }
            }
            card.addView(
                tv,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
            if (index < options.lastIndex) {
                card.addView(
                    View(this).apply { setBackgroundColor(resolved.cardStroke) },
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dividerHeight
                    ).apply {
                        topMargin = dividerMargin
                        bottomMargin = dividerMargin
                    }
                )
            }
        }

        card.minimumWidth = minW
        card.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val popupWidth = maxOf(minW, card.measuredWidth)

        val popup = PopupWindow(
            card,
            popupWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            isOutsideTouchable = true
            elevation = resources.getDimension(com.intuit.sdp.R.dimen._8sdp)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        }
        popupRef = popup
        val xOff = anchor.width - popupWidth
        val yOff = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp)
        popup.showAsDropDown(anchor, xOff, yOff)
        return popup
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
        resolved: SettingsCardStyleHelper.ResolvedStyle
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

    companion object {
        private const val KEY_SELECTED_ICON_PACK_REF = LookFeelSettingsActivity.KEY_SELECTED_ICON_PACK
    }
}
