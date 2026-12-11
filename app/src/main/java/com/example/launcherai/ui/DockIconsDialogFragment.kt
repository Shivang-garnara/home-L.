package com.example.launcherai.ui

import android.app.Dialog
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.DialogFragment
import com.example.launcherai.R
import com.example.launcherai.data.appdata.ResolvedStyle

/**
 * Dialog matching the Figma Dock Icons picker with live square preview and +/- stepper.
 */
class DockIconsDialogFragment : DialogFragment() {

    private var currentCount: Int = 5
    private var titleResId: Int = R.string.dock_icons_title
    private var showPreview: Boolean = true
    private var minCount: Int = DEFAULT_MIN_COUNT
    private var maxCount: Int = DEFAULT_MAX_COUNT
    private var onDockIconsSelectedListener: ((Int) -> Unit)? = null

    fun setOnDockIconsSelectedListener(listener: (Int) -> Unit) {
        this.onDockIconsSelectedListener = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        titleResId = arguments?.getInt(ARG_TITLE_RES, R.string.dock_icons_title) ?: R.string.dock_icons_title
        showPreview = arguments?.getBoolean(ARG_SHOW_PREVIEW, true) ?: true
        minCount = arguments?.getInt(ARG_MIN_COUNT, DEFAULT_MIN_COUNT) ?: DEFAULT_MIN_COUNT
        maxCount = arguments?.getInt(ARG_MAX_COUNT, DEFAULT_MAX_COUNT) ?: DEFAULT_MAX_COUNT
        currentCount = (arguments?.getInt(ARG_INITIAL_COUNT, 5) ?: 5).coerceIn(minCount, maxCount)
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
        val view = inflater.inflate(R.layout.dialog_dock_icons, container, false)

        val card = view.findViewById<LinearLayout>(R.id.cardDockIconsDialog)
        val tvTitle = view.findViewById<TextView>(R.id.tvDockIconsDialogTitle)
        val layoutPreview = view.findViewById<LinearLayout>(R.id.layoutDockIconsPreview)
        val layoutStepper = view.findViewById<RelativeLayout>(R.id.layoutDockIconsStepper)
        val btnMinus = view.findViewById<ImageButton>(R.id.btnDockIconsMinus)
        val btnPlus = view.findViewById<ImageButton>(R.id.btnDockIconsPlus)
        val tvCount = view.findViewById<TextView>(R.id.tvDockIconsCount)
        val btnCancel = view.findViewById<TextView>(R.id.btnDockIconsCancel)
        val btnOk = view.findViewById<TextView>(R.id.btnDockIconsOk)

        val resolved = SettingsCardStyleHelper.resolve(requireContext())
        applyDialogTheme(card, tvTitle, layoutStepper, btnMinus, btnPlus, tvCount, btnCancel, btnOk, resolved)
        tvTitle.setText(titleResId)
        layoutPreview.visibility = if (showPreview) View.VISIBLE else View.GONE

        fun renderPreviewAndCount() {
            tvCount.text = currentCount.toString()
            btnMinus.isEnabled = currentCount > minCount
            btnMinus.alpha = if (currentCount > minCount) 1.0f else 0.35f
            btnPlus.isEnabled = currentCount < maxCount
            btnPlus.alpha = if (currentCount < maxCount) 1.0f else 0.35f
            if (showPreview) {
                renderPreviewBlocks(layoutPreview, currentCount, resolved.accent)
            }
        }

        renderPreviewAndCount()

        btnMinus.setOnClickListener {
            if (currentCount > minCount) {
                currentCount -= 1
                renderPreviewAndCount()
            }
        }
        btnPlus.setOnClickListener {
            if (currentCount < maxCount) {
                currentCount += 1
                renderPreviewAndCount()
            }
        }
        btnCancel.setOnClickListener { dismiss() }
        btnOk.setOnClickListener {
            onDockIconsSelectedListener?.invoke(currentCount)
            dismiss()
        }

        return view
    }

    private fun renderPreviewBlocks(container: LinearLayout, count: Int, accentColor: Int) {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val dialogContentWidthPx = (resources.displayMetrics.widthPixels * 0.91f) - (40f * density)
        val gapPx = (if (count <= 6) 8f else 5f) * density
        val maxSquarePx = 44f * density
        val availablePerItem = ((dialogContentWidthPx - gapPx * (count - 1)) / count).coerceAtMost(maxSquarePx)
        val sizePx = availablePerItem.toInt().coerceAtLeast((14f * density).toInt())
        val radiusPx = (sizePx * 0.2f).coerceAtLeast(3f * density)

        for (i in 0 until count) {
            val block = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    if (i > 0) marginStart = gapPx.toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = radiusPx
                    setColor(accentColor)
                }
            }
            container.addView(block)
        }
    }

    private fun applyDialogTheme(
        card: LinearLayout,
        tvTitle: TextView,
        layoutStepper: RelativeLayout,
        btnMinus: ImageButton,
        btnPlus: ImageButton,
        tvCount: TextView,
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
        tvCount.setTextColor(resolved.textPrimary)

        val stepperStroke = if (resolved.isDefaultDark) {
            Color.parseColor("#2B2D36")
        } else {
            resolved.cardStroke
        }
        layoutStepper.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(Color.TRANSPARENT)
            setStroke((1f * density).toInt().coerceAtLeast(1), stepperStroke)
        }

        val iconTint = ColorUtils.setAlphaComponent(resolved.textPrimary, 140)
        btnMinus.setColorFilter(iconTint)
        btnPlus.setColorFilter(iconTint)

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
        const val TAG = "DockIconsDialogFragment"
        const val TAG_PAGES = "DockPagesDialogFragment"
        private const val ARG_INITIAL_COUNT = "arg_initial_count"
        private const val ARG_TITLE_RES = "arg_title_res"
        private const val ARG_SHOW_PREVIEW = "arg_show_preview"
        private const val ARG_MIN_COUNT = "arg_min_count"
        private const val ARG_MAX_COUNT = "arg_max_count"
        private const val DEFAULT_MIN_COUNT = 1
        private const val DEFAULT_MAX_COUNT = 12

        fun newInstance(initialCount: Int): DockIconsDialogFragment {
            return DockIconsDialogFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_INITIAL_COUNT, initialCount)
                    putInt(ARG_TITLE_RES, R.string.dock_icons_title)
                    putBoolean(ARG_SHOW_PREVIEW, true)
                    putInt(ARG_MIN_COUNT, DEFAULT_MIN_COUNT)
                    putInt(ARG_MAX_COUNT, DEFAULT_MAX_COUNT)
                }
            }
        }

        fun newDockPagesInstance(initialCount: Int): DockIconsDialogFragment {
            return DockIconsDialogFragment().apply {
                arguments = Bundle().apply {
                    putInt(ARG_INITIAL_COUNT, initialCount)
                    putInt(ARG_TITLE_RES, R.string.dock_pages_title)
                    putBoolean(ARG_SHOW_PREVIEW, false)
                    putInt(ARG_MIN_COUNT, 1)
                    putInt(ARG_MAX_COUNT, 5)
                }
            }
        }
    }
}
