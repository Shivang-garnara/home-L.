package com.example.launcherai.ui

import android.app.Dialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.DialogFragment
import com.example.launcherai.R
import com.example.launcherai.data.appdata.ResolvedStyle

class DockPaddingDialogFragment : DialogFragment() {

    private var onDockPaddingSavedListener: ((auto: Boolean, horizStep: Int, vertStep: Int) -> Unit)? = null

    private var autoEnabled = true
    private var horizontalStep = 0
    private var verticalStep = 2

    fun setOnDockPaddingSavedListener(listener: (auto: Boolean, horizStep: Int, vertStep: Int) -> Unit) {
        this.onDockPaddingSavedListener = listener
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.apply {
            requestFeature(Window.FEATURE_NO_TITLE)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.5f)
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.dialog_dock_padding, container, false)

        val prefs = requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        autoEnabled = prefs.getBoolean("key_dock_padding_auto", true)
        horizontalStep = prefs.getInt("key_dock_padding_horizontal", 0).coerceIn(0, 3)
        verticalStep = prefs.getInt("key_dock_padding_vertical", 2).coerceIn(0, 3)

        val card = view.findViewById<LinearLayout>(R.id.cardDockPaddingDialog)
        val tvTitle = view.findViewById<TextView>(R.id.tvDockPaddingDialogTitle)
        val viewBorder = view.findViewById<View>(R.id.viewDockPaddingBorder)
        val viewLeft = view.findViewById<View>(R.id.viewDockPaddingLeft)
        val viewRight = view.findViewById<View>(R.id.viewDockPaddingRight)
        val viewTop = view.findViewById<View>(R.id.viewDockPaddingTop)
        val viewBottom = view.findViewById<View>(R.id.viewDockPaddingBottom)
        val sbHoriz = view.findViewById<SeekBar>(R.id.sbDockPaddingHorizontal)
        val sbVert = view.findViewById<SeekBar>(R.id.sbDockPaddingVertical)
        val rowAuto = view.findViewById<RelativeLayout>(R.id.rowDockPaddingAuto)
        val tvAutoLabel = view.findViewById<TextView>(R.id.tvDockPaddingAutoLabel)
        val swAuto = view.findViewById<Switch>(R.id.swDockPaddingAuto)
        val btnCancel = view.findViewById<TextView>(R.id.btnDockPaddingCancel)
        val btnOk = view.findViewById<TextView>(R.id.btnDockPaddingOk)

        val resolved = SettingsCardStyleHelper.resolve(requireContext())
        applyDialogTheme(
            card = card,
            tvTitle = tvTitle,
            viewBorder = viewBorder,
            sbHoriz = sbHoriz,
            sbVert = sbVert,
            tvAutoLabel = tvAutoLabel,
            swAuto = swAuto,
            btnCancel = btnCancel,
            btnOk = btnOk,
            resolved = resolved
        )

        val density = resources.displayMetrics.density

        fun updatePreviewOverlays() {
            val hStep = if (autoEnabled) 1 else horizontalStep
            val vStep = if (autoEnabled) 2 else verticalStep
            val horizPx = (hStep * 12f * density).toInt()
            val vertPx = (vStep * 9f * density).toInt()
            viewLeft.layoutParams = viewLeft.layoutParams.apply { width = horizPx }
            viewRight.layoutParams = viewRight.layoutParams.apply { width = horizPx }
            viewTop.layoutParams = viewTop.layoutParams.apply { height = vertPx }
            viewBottom.layoutParams = viewBottom.layoutParams.apply { height = vertPx }
            viewLeft.requestLayout()
            viewRight.requestLayout()
            viewTop.requestLayout()
            viewBottom.requestLayout()
        }

        fun updateAutoState() {
            swAuto.isChecked = autoEnabled
            sbHoriz.isEnabled = !autoEnabled
            sbVert.isEnabled = !autoEnabled
            val sliderAlpha = if (autoEnabled) 0.65f else 1.0f
            sbHoriz.alpha = sliderAlpha
            sbVert.alpha = sliderAlpha
            updatePreviewOverlays()
        }

        sbHoriz.progress = horizontalStep
        sbVert.progress = verticalStep
        updateAutoState()

        sbHoriz.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                horizontalStep = progress
                updatePreviewOverlays()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        sbVert.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                verticalStep = progress
                updatePreviewOverlays()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        swAuto.setOnCheckedChangeListener { _, isChecked ->
            autoEnabled = isChecked
            updateAutoState()
        }
        rowAuto.setOnClickListener { swAuto.toggle() }

        btnCancel.setOnClickListener { dismiss() }

        btnOk.setOnClickListener {
            prefs.edit()
                .putBoolean("key_dock_padding_auto", autoEnabled)
                .putInt("key_dock_padding_horizontal", horizontalStep)
                .putInt("key_dock_padding_vertical", verticalStep)
                .apply()
            onDockPaddingSavedListener?.invoke(autoEnabled, horizontalStep, verticalStep)
            dismiss()
        }

        return view
    }

    private fun applyDialogTheme(
        card: LinearLayout,
        tvTitle: TextView,
        viewBorder: View,
        sbHoriz: SeekBar,
        sbVert: SeekBar,
        tvAutoLabel: TextView,
        swAuto: Switch,
        btnCancel: TextView,
        btnOk: TextView,
        resolved: ResolvedStyle
    ) {
        val density = resources.displayMetrics.density
        card.background = if (resolved.isDefaultDark) {
            ContextCompat.getDrawable(requireContext(), R.drawable.bg_popup)?.mutate()
        } else {
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 20f * density
                setColor(resolved.cardFill or 0xFF000000.toInt())
                setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
            }
        }

        tvTitle.setTextColor(resolved.textPrimary)
        tvAutoLabel.setTextColor(resolved.textPrimary)
        swAuto.trackDrawable = SettingsCardStyleHelper.createSwitchTrackDrawable(requireContext(), resolved.accent)

        viewBorder.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.TRANSPARENT)
            setStroke((1f * density).toInt().coerceAtLeast(1), Color.parseColor("#888888"))
        }

        val trackBgColor = if (resolved.isLight) {
            ColorUtils.setAlphaComponent(resolved.textPrimary, 45)
        } else {
            Color.parseColor("#3C4356")
        }
        val thumbColor = if (resolved.isLight) resolved.accent else Color.WHITE
        listOf(sbHoriz, sbVert).forEach { sb ->
            sb.progressDrawable = createSliderTrackDrawable(trackBgColor, resolved.accent, density)
            sb.thumb = createSliderThumbDrawable(thumbColor, density)
        }

        val btnRadius = 12f * density
        val cancelFill = if (resolved.isDefaultDark && !resolved.hasCustomAccent) {
            Color.parseColor("#173C49")
        } else {
            ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 28 else 42)
        }
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = btnRadius
            setColor(cancelFill)
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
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
    }

    private fun createSliderTrackDrawable(
        inactiveColor: Int,
        activeColor: Int,
        density: Float
    ): LayerDrawable {
        val trackHeight = (6f * density).toInt().coerceAtLeast(2)
        val radius = 3f * density
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(inactiveColor)
            setSize(-1, trackHeight)
        }
        val fg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(activeColor)
            setSize(-1, trackHeight)
        }
        val clip = ClipDrawable(fg, Gravity.START, ClipDrawable.HORIZONTAL)
        return LayerDrawable(arrayOf(bg, clip)).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
            setLayerGravity(0, Gravity.CENTER_VERTICAL)
            setLayerGravity(1, Gravity.CENTER_VERTICAL)
        }
    }

    private fun createSliderThumbDrawable(color: Int, density: Float): GradientDrawable {
        val size = (14f * density).toInt().coerceAtLeast(8)
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setSize(size, size)
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.91).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val activityContent = activity?.window?.decorView?.findViewById<View>(android.R.id.content)
            activityContent?.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val activityContent = activity?.window?.decorView?.findViewById<View>(android.R.id.content)
            activityContent?.setRenderEffect(null)
        }
        super.onDismiss(dialog)
    }

    companion object {
        const val TAG = "DockPaddingDialogFragment"
        fun newInstance() = DockPaddingDialogFragment()
    }
}
