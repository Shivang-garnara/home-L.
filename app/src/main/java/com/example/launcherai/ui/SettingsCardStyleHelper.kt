package com.example.launcherai.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import com.example.launcherai.R

/**
 * Shared theme style resolver for LauncherSettingsActivity and HomeScreenSettingsActivity
 * so bg_ls_card containers, text, and accents render identically across both screens.
 */
object SettingsCardStyleHelper {

    data class ResolvedStyle(
        val surface: Int,
        val cardFill: Int,
        val cardStroke: Int,
        val textPrimary: Int,
        val textSecondary: Int,
        val accent: Int,
        val isLight: Boolean,
        val isDefaultDark: Boolean,
        val hasCustomText: Boolean,
        val hasCustomAccent: Boolean
    )

    fun resolve(context: Context): ResolvedStyle {
        val style = SurfaceStyleConfig.loadSurfaceStyle(
            context,
            SurfaceStyleConfig.SurfaceId.LAUNCHER_SETTINGS
        )
        val isLight = ColorUtils.calculateLuminance(style.surfaceColor) > 0.5
        val isDefaultDark = !isLight &&
            !style.hasCustomSurface &&
            SurfaceStyleConfig.getPaletteType(context) == SurfaceStyleConfig.PaletteType.SYSTEM

        val surface = if (isDefaultDark) {
            ContextCompat.getColor(context, R.color.setup_bg_dark)
        } else {
            style.surfaceColor
        }
        val textPrimary = if (isDefaultDark && !style.hasCustomText) {
            ContextCompat.getColor(context, R.color.white)
        } else {
            style.effectiveTextColor()
        }
        val textSecondary = if (isDefaultDark && !style.hasCustomText) {
            ContextCompat.getColor(context, R.color.setup_text_secondary)
        } else {
            ColorUtils.setAlphaComponent(textPrimary, 165)
        }
        val accent = style.effectiveAccentColor()

        val cardFill = if (isDefaultDark) {
            ContextCompat.getColor(context, R.color.setup_card_bg)
        } else if (isLight) {
            ColorUtils.blendARGB(surface, Color.WHITE, 0.72f)
        } else {
            ColorUtils.blendARGB(surface, Color.WHITE, 0.08f)
        }

        val cardStroke = if (isDefaultDark) {
            ContextCompat.getColor(context, R.color.setup_card_stroke)
        } else {
            ColorUtils.setAlphaComponent(textPrimary, if (isLight) 38 else 48)
        }

        return ResolvedStyle(
            surface = surface,
            cardFill = cardFill,
            cardStroke = cardStroke,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            accent = accent,
            isLight = isLight,
            isDefaultDark = isDefaultDark,
            hasCustomText = style.hasCustomText,
            hasCustomAccent = style.hasCustomAccent
        )
    }

    fun createCardBackground(context: Context, resolved: ResolvedStyle): Drawable? {
        if (resolved.isDefaultDark) {
            return ContextCompat.getDrawable(context, R.drawable.bg_ls_card)?.mutate()
        }
        val res = context.resources
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = res.getDimension(com.intuit.sdp.R.dimen._12sdp)
            setColor(resolved.cardFill)
            setStroke(res.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp), resolved.cardStroke)
        }
    }

    fun createIconBoxBackground(context: Context, resolved: ResolvedStyle): Drawable? {
        if (resolved.isDefaultDark) {
            return ContextCompat.getDrawable(context, R.drawable.bg_ls_icon_box)?.mutate()
        }
        val res = context.resources
        val boxColor = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.accent, 28)
        } else {
            ColorUtils.blendARGB(resolved.cardFill, Color.WHITE, 0.10f)
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = res.getDimension(com.intuit.sdp.R.dimen._8sdp)
            setColor(boxColor)
        }
    }

    fun createSwitchTrackDrawable(context: Context, accentColor: Int): StateListDrawable {
        val res = context.resources
        val trackWidth = res.getDimensionPixelSize(com.intuit.sdp.R.dimen._36sdp)
        val trackHeight = res.getDimensionPixelSize(com.intuit.sdp.R.dimen._19sdp)
        val cornerRadius = res.getDimension(com.intuit.sdp.R.dimen._10sdp)
        val uncheckedColor = ContextCompat.getColor(context, R.color.switch_track_unchecked)

        val checkedDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setColor(accentColor)
            setSize(trackWidth, trackHeight)
        }
        val uncheckedDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setColor(uncheckedColor)
            setSize(trackWidth, trackHeight)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_checked), checkedDrawable)
            addState(intArrayOf(), uncheckedDrawable)
        }
    }

    fun createCheckboxDrawable(context: Context, resolved: ResolvedStyle): Drawable? {
        val res = context.resources
        val cornerRadius = res.getDimension(com.intuit.sdp.R.dimen._4sdp)
        val strokeWidth = res.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp)
        val accent = resolved.accent

        // Checked state: Dark translucent fill of selected accent + stroke of selected accent + checkmark of selected accent
        val checkedFill = ColorUtils.setAlphaComponent(accent, 35)
        val checkedBox = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setColor(checkedFill)
            setStroke(strokeWidth, accent)
        }
        val checkIcon = ContextCompat.getDrawable(context, R.drawable.ic_setup_check_cyan)?.mutate()?.also {
            DrawableCompat.setTint(it, accent)
        }
        val checkedLayer = if (checkIcon != null) {
            LayerDrawable(arrayOf(checkedBox, checkIcon)).apply {
                setLayerGravity(1, Gravity.CENTER)
            }
        } else {
            checkedBox
        }

        // Unchecked state: Transparent background + stroke of unchecked gray
        val uncheckedStroke = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.textPrimary, 95)
        } else {
            ContextCompat.getColor(context, R.color.switch_track_unchecked)
        }
        val uncheckedBox = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            this.cornerRadius = cornerRadius
            setColor(Color.TRANSPARENT)
            setStroke(strokeWidth, uncheckedStroke)
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_checked), checkedLayer)
            addState(intArrayOf(), uncheckedBox)
        }
    }

    fun createDropdownPillBackground(context: Context, resolved: ResolvedStyle): Drawable? {
        val defaultCyan = ContextCompat.getColor(context, R.color.accent_cyan)
        if (resolved.isDefaultDark && resolved.accent == defaultCyan) {
            return ContextCompat.getDrawable(context, R.drawable.bg_setup_search_dropdown)?.mutate()
        }
        val res = context.resources
        val pillFill = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.accent, 20)
        } else {
            ColorUtils.blendARGB(resolved.cardFill, Color.BLACK, 0.25f)
        }
        val pillStroke = ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 180 else 210)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = res.getDimension(com.intuit.sdp.R.dimen._7sdp)
            setColor(pillFill)
            setStroke(res.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp), pillStroke)
        }
    }

    fun applyDialogTheme(root: android.view.View, context: Context) {
        val resolved = resolve(context)
        if (resolved.isDefaultDark && !resolved.hasCustomText && !resolved.hasCustomAccent) return
        val res = context.resources
        root.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = res.getDimension(com.intuit.sdp.R.dimen._16sdp)
            setColor(resolved.cardFill)
            setStroke(res.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp), resolved.cardStroke)
        }
        applyDialogThemeRecursive(root, resolved, res.getDimension(com.intuit.ssp.R.dimen._11ssp))
    }

    private fun applyDialogThemeRecursive(
        view: android.view.View,
        resolved: ResolvedStyle,
        subtitleThresholdPx: Float
    ) {
        when (view) {
            is android.widget.CompoundButton -> {
                view.setTextColor(resolved.textPrimary)
                view.buttonTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
            }
            is android.widget.SeekBar -> {
                view.progressTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
                view.thumbTintList = android.content.res.ColorStateList.valueOf(resolved.accent)
            }
            is android.widget.Button -> {
                view.setTextColor(resolved.textPrimary)
            }
            is android.widget.TextView -> {
                val color = if (view.textSize <= subtitleThresholdPx) {
                    resolved.textSecondary
                } else {
                    resolved.textPrimary
                }
                view.setTextColor(color)
            }
        }
        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                applyDialogThemeRecursive(view.getChildAt(i), resolved, subtitleThresholdPx)
            }
        }
    }
}
