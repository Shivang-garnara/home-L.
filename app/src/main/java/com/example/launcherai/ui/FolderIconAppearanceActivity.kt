package com.example.launcherai.ui

import android.app.WallpaperManager
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.lifecycleScope
import com.example.launcherai.R
import com.example.launcherai.util.AppManager
import com.example.launcherai.databinding.ActivityFolderIconAppearanceBinding
import com.example.launcherai.icons.FolderGeometry
import com.example.launcherai.icons.FolderIconRenderer
import com.example.launcherai.icons.IconShapeMasker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Nova-parity Folder Icon Appearance Sub-Screen (mirroring SettingsFolderIcon).
 * Features live wallpaper preview, visual grids for 7 Icon layouts (including Radial-5 & Radial-9)
 * and 6 Background shapes + More shapes dialog, Clip/Outline/Match folder window color toggles,
 * and conditional custom Colors + Transparency controls when unmatched.
 */
class FolderIconAppearanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFolderIconAppearanceBinding
    private lateinit var prefs: SharedPreferences
    private var sampleDrawables: List<Drawable> = emptyList()

    private var previewLayout: String = FolderIconRenderer.PREVIEW_GRID
    private var shape: String = FolderIconRenderer.SHAPE_SYSTEM
    private var clipToBounds: Boolean = true
    private var outline: Boolean = true
    private var matchWindowColor: Boolean = true
    private var customBgColor: Int = 0xFFE0E0E0.toInt()
    private var customBgTransparency: Int = 20

    private val mainShapes by lazy {
        listOf(
            FolderIconRenderer.SHAPE_SYSTEM to getString(R.string.folder_icon_shape_adaptive),
            FolderIconRenderer.SHAPE_ROUND to getString(R.string.folder_icon_shape_round),
            FolderIconRenderer.SHAPE_SQUIRCLE to getString(R.string.folder_icon_shape_squircle),
            FolderIconRenderer.SHAPE_ROUNDED_SQUARE to getString(R.string.folder_icon_shape_rounded_square),
            FolderIconRenderer.SHAPE_FLOWER to getString(R.string.folder_icon_shape_flower),
            FolderIconRenderer.SHAPE_PLATFORM to getString(R.string.folder_icon_shape_platform)
        )
    }

    private val layoutOptions by lazy {
        listOf(
            FolderIconRenderer.PREVIEW_GRID to getString(R.string.folder_icon_layout_grid),
            FolderIconRenderer.PREVIEW_GRID_9 to getString(R.string.folder_icon_layout_grid),
            FolderIconRenderer.PREVIEW_RADIAL_5 to getString(R.string.folder_icon_layout_radial),
            FolderIconRenderer.PREVIEW_RADIAL_9 to getString(R.string.folder_icon_layout_radial),
            FolderIconRenderer.PREVIEW_STACK to getString(R.string.folder_icon_layout_stack),
            FolderIconRenderer.PREVIEW_FAN to getString(R.string.folder_icon_layout_fan),
            FolderIconRenderer.PREVIEW_LINE to getString(R.string.folder_icon_layout_line)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_NovaDark)
        super.onCreate(savedInstanceState)
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = false,
            transparentBars = false,
            hideNavigationBar = true
        )
        binding = ActivityFolderIconAppearanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        SystemBarHelper.applyEdgeToEdgeInsets(
            insetsRootView = binding.root,
            topInsetView = binding.headerContainer,
            bottomInsetView = null
        )

        prefs = getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        loadState()
        setupWallpaperBackdrop()
        loadSampleIcons()
        setupViews()
        applyTheme()
        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        val isLight = SettingsCardStyleHelper.resolve(this).isLight
        SystemBarHelper.applySystemBars(
            this,
            isLightTheme = isLight,
            transparentBars = false,
            hideNavigationBar = true
        )
        loadState()
        applyTheme()
        refreshAll()
    }

    private fun applyTheme() {
        val resolved = SettingsCardStyleHelper.resolve(this)

        binding.root.setBackgroundColor(resolved.surface)
        binding.headerContainer.setBackgroundColor(resolved.surface)
        binding.btnBack.setColorFilter(resolved.textPrimary)
        binding.tvHeaderTitle.setTextColor(resolved.textPrimary)
        binding.previewBottomDivider.setBackgroundColor(resolved.cardStroke)

        binding.tvIconLayoutSectionTitle.setTextColor(resolved.textPrimary)
        binding.tvBgShapeSectionTitle.setTextColor(resolved.textPrimary)
        binding.tvClipToBackground.setTextColor(resolved.textPrimary)
        binding.tvOutlineLabel.setTextColor(resolved.textPrimary)
        binding.tvMatchWindowColorLabel.setTextColor(resolved.textPrimary)

        listOf(
            binding.cardIconLayouts,
            binding.cardBgShapes,
            binding.rowClipToBackground,
            binding.rowOutline,
            binding.rowMatchWindowColor
        ).forEach { card ->
            card.background = SettingsCardStyleHelper.createCardBackground(this, resolved)
        }

        binding.cbClipToBackground.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        binding.cbOutline.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
        binding.cbMatchWindowColor.background = SettingsCardStyleHelper.createCheckboxDrawable(this, resolved)
    }

    private fun loadState() {
        previewLayout = prefs.getString("key_folder_icon_preview", FolderIconRenderer.PREVIEW_GRID)
            ?: FolderIconRenderer.PREVIEW_GRID
        val savedShape = prefs.getString("key_folder_icon_shape", null)
        shape = when {
            savedShape.isNullOrBlank() || savedShape.equals("Adaptive", ignoreCase = true) -> {
                prefs.edit().putString("key_folder_icon_shape", FolderIconRenderer.SHAPE_SYSTEM).apply()
                FolderIconRenderer.SHAPE_SYSTEM
            }
            else -> savedShape
        }
        clipToBounds = prefs.getBoolean("key_folder_icon_clip", true)
        outline = prefs.getBoolean("key_folder_icon_outline", true)
        matchWindowColor = prefs.getBoolean("key_folder_icon_match_window_color", true)
        customBgColor = prefs.getInt("key_folder_icon_bg_color", 0xFFE0E0E0.toInt())
        customBgTransparency = prefs.getInt("key_folder_icon_bg_alpha", 20).coerceIn(0, 100)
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

    private fun loadSampleIcons() {
        lifecycleScope.launch(Dispatchers.IO) {
            val apps = AppManager.getInstalledApps(this@FolderIconAppearanceActivity)
            val list = apps.take(9).mapNotNull { it.icon }
            val fallback = ContextCompat.getDrawable(this@FolderIconAppearanceActivity, R.mipmap.ic_launcher)
            val drawables = if (list.isNotEmpty()) list else List(9) { fallback!! }
            withContext(Dispatchers.Main) {
                sampleDrawables = drawables
                buildIconLayoutGrid()
                refreshLivePreview()
            }
        }
    }

    private fun setupViews() {
        binding.btnBack.setOnClickListener { finish() }

        binding.cbClipToBackground.setOnCheckedChangeListener { _, isChecked ->
            clipToBounds = isChecked
            prefs.edit().putBoolean("key_folder_icon_clip", isChecked).apply()
            refreshLivePreview()
        }
        binding.rowClipToBackground.setOnClickListener {
            if (binding.cbClipToBackground.isEnabled) {
                binding.cbClipToBackground.isChecked = !binding.cbClipToBackground.isChecked
            }
        }

        binding.cbOutline.setOnCheckedChangeListener { _, isChecked ->
            outline = isChecked
            prefs.edit().putBoolean("key_folder_icon_outline", isChecked).apply()
            refreshLivePreview()
        }
        binding.rowOutline.setOnClickListener {
            binding.cbOutline.isChecked = !binding.cbOutline.isChecked
        }

        binding.cbMatchWindowColor.setOnCheckedChangeListener { _, isChecked ->
            matchWindowColor = isChecked
            prefs.edit().putBoolean("key_folder_icon_match_window_color", isChecked).apply()
            refreshLivePreview()
        }
        binding.rowMatchWindowColor.setOnClickListener {
            binding.cbMatchWindowColor.isChecked = !binding.cbMatchWindowColor.isChecked
        }
    }

    private fun refreshAll() {
        binding.cbClipToBackground.isChecked = clipToBounds
        binding.cbOutline.isChecked = outline
        binding.cbMatchWindowColor.isChecked = matchWindowColor
        refreshClipEnabledState()
        buildIconLayoutGrid()
        buildBackgroundShapeGrid()
        refreshLivePreview()
    }

    private fun refreshClipEnabledState() {
        val isPlatform = shape.equals(FolderIconRenderer.SHAPE_PLATFORM, ignoreCase = true)
        binding.cbClipToBackground.isEnabled = !isPlatform
        binding.rowClipToBackground.alpha = if (isPlatform) 0.45f else 1.0f
    }

    private fun buildIconLayoutGrid() {
        val grid = binding.gridIconLayouts
        grid.removeAllViews()
        val density = resources.displayMetrics.density
        val resolved = SettingsCardStyleHelper.resolve(this)
        val thumbPx = (44 * density).toInt()
        val activeColor = resolved.accent
        val activeBgColor = ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 24 else 38)
        val strokeColor = resolved.cardStroke
        val normalColor = resolved.textPrimary

        val fallback = ContextCompat.getDrawable(this, R.mipmap.ic_launcher)!!
        val iconsForThumb = if (sampleDrawables.isNotEmpty()) sampleDrawables else List(9) { fallback }

        for ((layoutKey, label) in layoutOptions) {
            val isSelected = previewLayout.equals(layoutKey, ignoreCase = true)
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding((4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt())
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((3 * density).toInt(), (4 * density).toInt(), (3 * density).toInt(), (4 * density).toInt())
                }
                background = GradientDrawable().apply {
                    cornerRadius = 10f * density
                    setColor(if (isSelected) activeBgColor else Color.TRANSPARENT)
                    setStroke(
                        (if (isSelected) 1.5f * density else 1f * density).toInt().coerceAtLeast(1),
                        if (isSelected) activeColor else strokeColor
                    )
                }
                setOnClickListener {
                    previewLayout = layoutKey
                    prefs.edit().putString("key_folder_icon_preview", layoutKey).apply()
                    buildIconLayoutGrid()
                    refreshLivePreview()
                }
            }

            val iv = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(thumbPx, thumbPx)
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageDrawable(
                    FolderIconRenderer.renderFolderIcon(
                        context = this@FolderIconAppearanceActivity,
                        children = iconsForThumb,
                        targetSizePx = thumbPx,
                        previewLayout = layoutKey,
                        shape = FolderIconRenderer.SHAPE_ROUNDED_SQUARE,
                        bgColor = Color.TRANSPARENT,
                        bgAlphaPercent = 100,
                        outline = false,
                        clipToBounds = false
                    )
                )
            }
            val tv = TextView(this).apply {
                text = label
                textSize = 11.5f
                gravity = Gravity.CENTER
                maxLines = 1
                setTextColor(if (isSelected) activeColor else normalColor)
                setPadding(0, (4 * density).toInt(), 0, 0)
            }
            cell.addView(iv)
            cell.addView(tv)
            grid.addView(cell)
        }
    }

    private fun buildBackgroundShapeGrid() {
        val grid = binding.gridBackgroundShapes
        grid.removeAllViews()
        val density = resources.displayMetrics.density
        val resolved = SettingsCardStyleHelper.resolve(this)
        val thumbPx = (38 * density).toInt()
        val activeColor = resolved.accent
        val normalTint = resolved.textSecondary
        val normalTextColor = resolved.textPrimary
        val isCustomMoreSelected = mainShapes.none { it.first.equals(shape, ignoreCase = true) }

        fun createShapeCell(
            label: String,
            isSelected: Boolean,
            thumbDrawable: Drawable?,
            thumbBg: Drawable? = null,
            thumbPadPx: Int = 0,
            onClick: () -> Unit
        ): LinearLayout {
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding((4 * density).toInt(), (8 * density).toInt(), (4 * density).toInt(), (8 * density).toInt())
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins((3 * density).toInt(), (4 * density).toInt(), (3 * density).toInt(), (4 * density).toInt())
                }
                setOnClickListener { onClick() }

                val iv = ImageView(this@FolderIconAppearanceActivity).apply {
                    layoutParams = LinearLayout.LayoutParams(thumbPx, thumbPx)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    if (thumbBg != null) background = thumbBg
                    if (thumbPadPx > 0) setPadding(thumbPadPx, thumbPadPx, thumbPadPx, thumbPadPx)
                    if (thumbDrawable != null) setImageDrawable(thumbDrawable)
                }
                val tv = TextView(this@FolderIconAppearanceActivity).apply {
                    text = label
                    textSize = 11f
                    gravity = Gravity.CENTER
                    maxLines = 2
                    setTextColor(if (isSelected) activeColor else normalTextColor)
                    setPadding(0, (5 * density).toInt(), 0, 0)
                }
                addView(iv)
                addView(tv)
            }
        }

        for ((shapeKey, label) in mainShapes) {
            val isSelected = shape.equals(shapeKey, ignoreCase = true)
            val thumbTint = if (isSelected) activeColor else normalTint
            var thumbBg: Drawable? = null
            var thumbPad = 0
            val thumb = when (shapeKey) {
                FolderIconRenderer.SHAPE_SYSTEM -> {
                    if (isSelected) {
                        thumbBg = GradientDrawable().apply {
                            cornerRadius = 10f * density
                            setColor(activeColor)
                        }
                        thumbPad = (9 * density).toInt()
                        ContextCompat.getDrawable(this, R.drawable.ic_setup_check)?.mutate()
                    } else {
                        IconShapeMasker.createShapeThumbnail(this, FolderIconRenderer.SHAPE_ROUNDED_SQUARE, thumbPx, thumbTint)
                    }
                }
                FolderIconRenderer.SHAPE_FLOWER -> {
                    ContextCompat.getDrawable(this, R.drawable.ic_setup_shape_flower)?.mutate()?.apply { setTint(thumbTint) }
                }
                FolderIconRenderer.SHAPE_PLATFORM -> {
                    ContextCompat.getDrawable(this, R.drawable.ic_folder_shape_platform)?.mutate()?.apply { setTint(thumbTint) }
                }
                else -> {
                    IconShapeMasker.createShapeThumbnail(this, shapeKey, thumbPx, thumbTint)
                }
            }
            grid.addView(
                createShapeCell(label, isSelected, thumb, thumbBg, thumbPad) {
                    shape = shapeKey
                    prefs.edit().putString("key_folder_icon_shape", shapeKey).apply()
                    refreshClipEnabledState()
                    buildBackgroundShapeGrid()
                    refreshLivePreview()
                }
            )
        }

        // "More" 7th tile opening MoreShapesDialogFragment
        val moreBg = if (!isCustomMoreSelected) {
            ContextCompat.getDrawable(this, R.drawable.bg_folder_appearance_box)?.mutate()
        } else null
        val morePad = if (!isCustomMoreSelected) (8 * density).toInt() else 0
        val moreThumb = if (isCustomMoreSelected) {
            IconShapeMasker.createShapeThumbnail(this, shape, thumbPx, activeColor)
        } else {
            ContextCompat.getDrawable(this, R.drawable.ic_setup_more_hex)?.mutate()
        }
        val moreLabel = if (isCustomMoreSelected) shape else getString(R.string.folder_icon_shape_more)
        grid.addView(
            createShapeCell(moreLabel, isCustomMoreSelected, moreThumb, moreBg, morePad) {
                val dlg = MoreShapesDialogFragment.newInstance(
                    prefKey = "key_folder_icon_shape",
                    defaultShape = FolderIconRenderer.SHAPE_SYSTEM
                )
                dlg.onShapeSelectedListener = { chosen ->
                    shape = chosen
                    refreshClipEnabledState()
                    buildBackgroundShapeGrid()
                    refreshLivePreview()
                }
                dlg.show(supportFragmentManager, MoreShapesDialogFragment.TAG)
            }
        )
    }

    private fun refreshLivePreview() {
        val icons = if (sampleDrawables.isNotEmpty()) {
            sampleDrawables
        } else {
            val fallback = ContextCompat.getDrawable(this, R.mipmap.ic_launcher) ?: return
            List(9) { fallback }
        }
        val sizePx = (76 * resources.displayMetrics.density).toInt()
        val drawable = FolderIconRenderer.renderFolderIconFromPrefs(
            context = this,
            childrenDrawables = icons,
            targetSizePx = sizePx
        )
        binding.ivFolderIconPreview.setImageDrawable(drawable)
    }
}
