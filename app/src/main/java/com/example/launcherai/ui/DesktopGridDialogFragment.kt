package com.example.launcherai.ui

import android.app.Dialog
import android.content.Context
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
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.DialogFragment
import com.example.launcherai.R
import com.example.launcherai.data.repository.WorkspaceGridConfig

class DesktopGridDialogFragment : DialogFragment() {

    private var onGridSavedListener: ((cols: Int, rows: Int, subgrid: Boolean) -> Unit)? = null

    private var currentCols = 5
    private var currentRows = 6
    private var subgridEnabled = true
    private var subgridInfoDialog: Dialog? = null

    fun setOnGridSavedListener(listener: (cols: Int, rows: Int, subgrid: Boolean) -> Unit) {
        this.onGridSavedListener = listener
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
        val view = inflater.inflate(R.layout.dialog_desktop_grid, container, false)

        val prefs = requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        currentCols = prefs.getInt("key_grid_cols", 5)
        currentRows = prefs.getInt("key_grid_rows", 6)
        subgridEnabled = prefs.getBoolean("key_subgrid_positioning", true)

        val cardDesktopGrid = view.findViewById<LinearLayout>(R.id.cardDesktopGrid)
        val tvTitle = view.findViewById<TextView>(R.id.tvGridDialogTitle)
        val gridPreviewContainer = view.findViewById<LinearLayout>(R.id.gridPreviewContainer)
        val tvColsCount = view.findViewById<TextView>(R.id.tvColsCount)
        val btnColsMinus = view.findViewById<ImageButton>(R.id.btnColsMinus)
        val btnColsPlus = view.findViewById<ImageButton>(R.id.btnColsPlus)

        val tvRowsCount = view.findViewById<TextView>(R.id.tvRowsCount)
        val btnRowsMinus = view.findViewById<ImageButton>(R.id.btnRowsMinus)
        val btnRowsPlus = view.findViewById<ImageButton>(R.id.btnRowsPlus)

        val rowSubgrid = view.findViewById<LinearLayout>(R.id.rowSubgrid)
        val tvSubgridLabel = view.findViewById<TextView>(R.id.tvSubgridLabel)
        val btnSubgridInfo = view.findViewById<ImageButton>(R.id.btnSubgridInfo)
        val cbSubgrid = view.findViewById<CheckBox>(R.id.cbSubgrid)

        val btnCancel = view.findViewById<TextView>(R.id.btnGridCancel)
        val btnOk = view.findViewById<TextView>(R.id.btnGridOk)

        val resolved = SettingsCardStyleHelper.resolve(requireContext())
        applyDialogTheme(
            card = cardDesktopGrid,
            tvTitle = tvTitle,
            tvRowsCount = tvRowsCount,
            tvColsCount = tvColsCount,
            btnRowsPlus = btnRowsPlus,
            btnRowsMinus = btnRowsMinus,
            btnColsPlus = btnColsPlus,
            btnColsMinus = btnColsMinus,
            tvSubgridLabel = tvSubgridLabel,
            btnSubgridInfo = btnSubgridInfo,
            cbSubgrid = cbSubgrid,
            btnCancel = btnCancel,
            btnOk = btnOk,
            resolved = resolved
        )

        fun updateUI() {
            tvColsCount.text = currentCols.toString()
            tvRowsCount.text = currentRows.toString()
            renderBlockGrid(gridPreviewContainer, currentRows, currentCols, resolved.accent)
            cbSubgrid.isChecked = subgridEnabled
        }

        updateUI()

        btnColsMinus.setOnClickListener {
            if (currentCols > WorkspaceGridConfig.MIN_COLS) {
                currentCols--
                updateUI()
            }
        }

        btnColsPlus.setOnClickListener {
            if (currentCols < WorkspaceGridConfig.MAX_COLS) {
                currentCols++
                updateUI()
            }
        }

        btnRowsMinus.setOnClickListener {
            if (currentRows > WorkspaceGridConfig.MIN_ROWS) {
                currentRows--
                updateUI()
            }
        }

        btnRowsPlus.setOnClickListener {
            if (currentRows < WorkspaceGridConfig.MAX_ROWS) {
                currentRows++
                updateUI()
            }
        }

        rowSubgrid.setOnClickListener {
            subgridEnabled = !subgridEnabled
            cbSubgrid.isChecked = subgridEnabled
        }

        cbSubgrid.setOnCheckedChangeListener { _, isChecked ->
            subgridEnabled = isChecked
        }

        btnSubgridInfo.setOnClickListener {
            showSubgridInfoDialog(resolved)
        }

        btnCancel.setOnClickListener {
            dismiss()
        }

        btnOk.setOnClickListener {
            prefs.edit()
                .putBoolean("key_subgrid_positioning", subgridEnabled)
                .apply()
            onGridSavedListener?.invoke(currentCols, currentRows, subgridEnabled)
            dismiss()
        }

        return view
    }

    private fun renderBlockGrid(container: LinearLayout, rows: Int, cols: Int, cellColor: Int) {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val gapPx = when {
            rows >= 9 || cols >= 9 -> (5f * density).toInt()
            rows >= 7 || cols >= 7 -> (8f * density).toInt()
            else -> (12f * density).toInt()
        }
        val cornerRadius = when {
            rows >= 9 || cols >= 9 -> 4f * density
            rows >= 7 || cols >= 7 -> 6f * density
            else -> 9f * density
        }
        val ctx = requireContext()
        for (r in 0 until rows) {
            val rowLayout = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                ).apply {
                    if (r < rows - 1) bottomMargin = gapPx
                }
            }
            for (c in 0 until cols) {
                val cell = View(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1f
                    ).apply {
                        if (c < cols - 1) rightMargin = gapPx
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        this.cornerRadius = cornerRadius
                        setColor(cellColor)
                    }
                }
                rowLayout.addView(cell)
            }
            container.addView(rowLayout)
        }
    }

    private fun applyDialogTheme(
        card: LinearLayout,
        tvTitle: TextView,
        tvRowsCount: TextView,
        tvColsCount: TextView,
        btnRowsPlus: ImageButton,
        btnRowsMinus: ImageButton,
        btnColsPlus: ImageButton,
        btnColsMinus: ImageButton,
        tvSubgridLabel: TextView,
        btnSubgridInfo: ImageButton,
        cbSubgrid: CheckBox,
        btnCancel: TextView,
        btnOk: TextView,
        resolved: SettingsCardStyleHelper.ResolvedStyle
    ) {
        val density = resources.displayMetrics.density
        card.background = createOpaqueCardBackground(resolved, density)

        tvTitle.setTextColor(resolved.textPrimary)
        tvRowsCount.setTextColor(resolved.textPrimary)
        tvColsCount.setTextColor(resolved.textPrimary)
        tvSubgridLabel.setTextColor(resolved.textPrimary)

        val stepperTint = ColorUtils.setAlphaComponent(resolved.textPrimary, 130)
        btnRowsPlus.setColorFilter(stepperTint)
        btnRowsMinus.setColorFilter(stepperTint)
        btnColsPlus.setColorFilter(stepperTint)
        btnColsMinus.setColorFilter(stepperTint)

        btnSubgridInfo.setColorFilter(resolved.textPrimary)
        cbSubgrid.background = SettingsCardStyleHelper.createCheckboxDrawable(requireContext(), resolved)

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
        val okTextColor = if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) {
            Color.BLACK
        } else {
            Color.WHITE
        }
        btnOk.setTextColor(okTextColor)
    }

    private fun createOpaqueCardBackground(
        resolved: SettingsCardStyleHelper.ResolvedStyle,
        density: Float
    ): android.graphics.drawable.Drawable? {
        if (resolved.isDefaultDark) {
            return ContextCompat.getDrawable(requireContext(), R.drawable.bg_popup)?.mutate()
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(resolved.cardFill or 0xFF000000.toInt())
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
        }
    }

    private fun showSubgridInfoDialog(resolved: SettingsCardStyleHelper.ResolvedStyle) {
        if (subgridInfoDialog?.isShowing == true) return
        val ctx = requireContext()
        val infoView = LayoutInflater.from(ctx).inflate(R.layout.dialog_subgrid_info, null)
        val card = infoView.findViewById<LinearLayout>(R.id.cardSubgridInfo)
        val tvMessage = infoView.findViewById<TextView>(R.id.tvSubgridInfoMessage)
        val btnOk = infoView.findViewById<TextView>(R.id.btnSubgridInfoOk)

        val density = resources.displayMetrics.density
        card.background = createOpaqueCardBackground(resolved, density)
        tvMessage.setTextColor(resolved.textPrimary)
        btnOk.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        btnOk.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        val gridDialogRoot = view
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            gridDialogRoot?.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }

        val infoDialog = Dialog(ctx).apply {
            window?.apply {
                requestFeature(Window.FEATURE_NO_TITLE)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.5f)
            }
            setContentView(infoView)
            setOnDismissListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    gridDialogRoot?.setRenderEffect(null)
                }
                subgridInfoDialog = null
            }
        }
        btnOk.setOnClickListener { infoDialog.dismiss() }
        infoDialog.show()
        infoDialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.91).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        subgridInfoDialog = infoDialog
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
        subgridInfoDialog?.dismiss()
        subgridInfoDialog = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val activityContent = activity?.window?.decorView?.findViewById<View>(android.R.id.content)
            activityContent?.setRenderEffect(null)
        }
        super.onDismiss(dialog)
    }

    companion object {
        const val TAG = "DesktopGridDialogFragment"
        fun newInstance() = DesktopGridDialogFragment()
    }
}
