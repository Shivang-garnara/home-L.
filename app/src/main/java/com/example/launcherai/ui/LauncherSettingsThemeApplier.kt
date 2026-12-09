package com.example.launcherai.ui

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.example.launcherai.MainActivity
import com.example.launcherai.R


/**
 * Applies SurfaceId.LAUNCHER_SETTINGS (Surface, Text, Accent) across all sub-settings activities
 * (HomeScreenSettingsActivity, AppDrawerSettingsActivity, FolderSettingsActivity, SearchSettingsActivity,
 * DockSettingsActivity, LookFeelSettingsActivity, GesturesInputsSettingsActivity, SurfaceStyleActivity, etc.).
 */
object LauncherSettingsThemeApplier {

    private val SKIP_CLASSES = setOf(
        MainActivity::class.java.name,
        SetupActivity::class.java.name,
        LauncherSettingsActivity::class.java.name, // has its own fine-grained applier
        HomeScreenSettingsActivity::class.java.name, // has its own fine-grained applier
        DockSettingsActivity::class.java.name, // has its own fine-grained applier
        DockBackgroundSettingsActivity::class.java.name, // has its own fine-grained applier
        DockColorActivity::class.java.name, // has its own fine-grained applier
        SearchBarSettingsActivity::class.java.name // has its own fine-grained applier
    )

    private val SKIP_VIEW_IDS = setOf(
        R.id.containerSearchPill,
        R.id.viewCustomColorSwatch,
        R.id.gridActivePalette,
        R.id.gridFixedColors,
        R.id.rowAccentPalette,
        R.id.layoutContrastSwatches,
        R.id.btnContrastMinus,
        R.id.btnContrastPlus
    )

    fun applyIfSettingsActivity(activity: Activity) {
        if (activity.javaClass.name in SKIP_CLASSES) return
        val style = SurfaceStyleConfig.loadSurfaceStyle(activity, SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS)
        // Only override default XML colors when user has customized Launcher Settings or Palette/Mode
        val paletteType = SurfaceStyleConfig.getPaletteType(activity)
        val nightMode = SurfaceStyleConfig.getNightMode(activity)
        val shouldApply = style.hasCustomSurface ||
            style.hasCustomText ||
            style.hasCustomAccent ||
            paletteType != SurfaceStyleConfig.PaletteType.SYSTEM ||
            nightMode != SurfaceStyleConfig.NightMode.FOLLOW_SYSTEM
        if (!shouldApply) {
            SystemBarHelper.applySystemBars(activity, isLightTheme = false, transparentBars = false)
            return
        }

        apply(activity, style)
    }

    fun apply(activity: Activity, style: SurfaceStyleConfig.SurfaceStyle) {
        val resolved = SettingsCardStyleHelper.resolve(activity)
        val surface = resolved.surface
        val textPrimary = resolved.textPrimary
        val textSecondary = resolved.textSecondary
        val accent = resolved.accent
        val isLight = resolved.isLight

        SystemBarHelper.applySystemBars(activity, isLightTheme = isLight, transparentBars = false)
        @Suppress("DEPRECATION")
        activity.window.statusBarColor = surface
        @Suppress("DEPRECATION")
        activity.window.navigationBarColor = surface

        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val root = content.getChildAt(0) ?: return
        root.setBackgroundColor(surface)

        val density = activity.resources.displayMetrics.density
        val scaledDensity = activity.resources.displayMetrics.scaledDensity
        val subtitleThresholdPx = activity.resources.getDimension(com.intuit.ssp.R.dimen._10ssp) + 1f
        val sectionThresholdPx = activity.resources.getDimension(com.intuit.ssp.R.dimen._12ssp) + 1f
        applyToViewTree(
            root,
            resolved,
            surface,
            textPrimary,
            textSecondary,
            accent,
            density,
            scaledDensity,
            subtitleThresholdPx,
            sectionThresholdPx
        )
    }

    private fun applyToViewTree(
        view: View,
        resolved: SettingsCardStyleHelper.ResolvedStyle,
        surface: Int,
        textPrimary: Int,
        textSecondary: Int,
        accent: Int,
        density: Float,
        scaledDensity: Float,
        subtitleThresholdPx: Float,
        sectionThresholdPx: Float
    ) {
        if (view.id in SKIP_VIEW_IDS) return
        val idName = if (view.id != View.NO_ID) {
            try { view.resources.getResourceEntryName(view.id) } catch (_: Exception) { "" }
        } else ""
        if (idName.contains("Swatch", ignoreCase = true) ||
            (idName.contains("Preview", ignoreCase = true) && !idName.contains("GridPreview", ignoreCase = true)) ||
            idName.contains("ColorBox", ignoreCase = true) ||
            idName.contains("SearchBarPreview", ignoreCase = true)
        ) {
            return
        }

        // Tint card containers that have a solid background drawable
        if (view is ViewGroup && view.background is ColorDrawable) {
            view.setBackgroundColor(surface)
        } else if (view is ViewGroup && view.background is GradientDrawable && view.childCount > 0) {
            view.background = SettingsCardStyleHelper.createCardBackground(view.context, resolved)
        }

        when (view) {
            is CompoundButton -> {
                view.setTextColor(textPrimary)
                if (view is androidx.appcompat.widget.SwitchCompat) {
                    view.trackTintList = null
                    view.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(view.context, accent)
                } else if (view is android.widget.Switch) {
                    view.trackTintList = null
                    view.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(view.context, accent)
                } else if (view is android.widget.CheckBox) {
                    view.background = SettingsCardStyleHelper.createCheckboxDrawable(view.context, resolved)
                } else {
                    view.buttonTintList = ColorStateList.valueOf(accent)
                }
            }
            is SeekBar -> {
                view.progressTintList = ColorStateList.valueOf(accent)
                view.thumbTintList = ColorStateList.valueOf(accent)
            }
            is EditText -> {
                view.setTextColor(textPrimary)
                view.setHintTextColor(textSecondary)
            }
            is FolderGridBlockPreviewView -> {
                view.applyTheme(resolved)
            }
            is ImageView -> {
                if (idName == "ivFolderIconThumb") {
                    view.background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = 8f * density
                        setColor(resolved.surface)
                        setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
                    }
                    view.imageTintList = ColorStateList.valueOf(accent)
                    view.setColorFilter(accent)
                } else if (idName.contains("Back", ignoreCase = true) ||
                    idName.contains("Minus", ignoreCase = true) ||
                    idName.contains("Plus", ignoreCase = true) ||
                    idName.contains("GridPreview", ignoreCase = true) ||
                    idName.contains("Settings", ignoreCase = true) ||
                    idName.isEmpty()
                ) {
                    view.imageTintList = ColorStateList.valueOf(accent)
                    view.setColorFilter(accent)
                }
            }
            is TextView -> {
                if (idName.endsWith("Value", ignoreCase = true) && view.background != null) {
                    view.background = SettingsCardStyleHelper.createDropdownPillBackground(view.context, resolved)
                    androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(
                        view,
                        ColorStateList.valueOf(accent)
                    )
                }
                val isSubtitle = idName.contains("Subtitle", ignoreCase = true) ||
                    idName.contains("Summary", ignoreCase = true) ||
                    idName.contains("Desc", ignoreCase = true) ||
                    idName.contains("Hint", ignoreCase = true) ||
                    view.textSize <= subtitleThresholdPx
                val isSectionHeader = idName.startsWith("tvSection", ignoreCase = true)
                when {
                    isSectionHeader -> view.setTextColor(accent)
                    isSubtitle -> view.setTextColor(textSecondary)
                    else -> view.setTextColor(textPrimary)
                }
            }
            is ImageButton -> {
                view.setColorFilter(textPrimary)
            }
            is FolderGridBlockPreviewView -> {
                view.applyTheme(resolved)
            }
            is ImageView -> {
                if (idName != "ivPaletteIcon" &&
                    !idName.contains("Logo", ignoreCase = true) &&
                    !idName.contains("Thumb", ignoreCase = true) &&
                    !idName.contains("Sample", ignoreCase = true) &&
                    !idName.contains("Icon", ignoreCase = true)
                ) {
                    if (idName.contains("Back", ignoreCase = true) ||
                        idName.contains("Chevron", ignoreCase = true) ||
                        idName.contains("Close", ignoreCase = true)
                    ) {
                        view.setColorFilter(textPrimary)
                    } else {
                        view.setColorFilter(accent)
                    }
                }
            }
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyToViewTree(
                    view.getChildAt(i),
                    resolved,
                    surface,
                    textPrimary,
                    textSecondary,
                    accent,
                    density,
                    scaledDensity,
                    subtitleThresholdPx,
                    sectionThresholdPx
                )
            }
        }
    }
}
