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
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.DialogFragment
import com.example.launcherai.R
import com.example.launcherai.data.appdata.ResolvedStyle

/**
 * Interactive visual Folder Grid Picker Dialog matching the dark Figma design
 * (live block grid preview with vertical Rows stepper on right and horizontal Columns stepper below).
 */
class FolderGridDialogFragment : DialogFragment() {

    private var onGridSavedListener: ((cols: Int, rows: Int) -> Unit)? = null
    private var currentCols = 4
    private var currentRows = 3

    fun setOnGridSavedListener(listener: (cols: Int, rows: Int) -> Unit) {
        onGridSavedListener = listener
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

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity?.window?.decorView?.setRenderEffect(
                RenderEffect.createBlurEffect(12f, 12f, Shader.TileMode.CLAMP)
            )
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity?.window?.decorView?.setRenderEffect(null)
        }
        super.onDismiss(dialog)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.dialog_folder_grid, container, false)
        val prefs = requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        currentCols = prefs.getInt(FolderSettingsActivity.KEY_FOLDER_GRID_COLS, 4).coerceIn(MIN_COLS, MAX_COLS)
        currentRows = prefs.getInt(FolderSettingsActivity.KEY_FOLDER_GRID_ROWS, 3).coerceIn(MIN_ROWS, MAX_ROWS)

        val card = view.findViewById<LinearLayout>(R.id.cardFolderGrid)
        val tvTitle = view.findViewById<TextView>(R.id.tvFolderGridDialogTitle)
        val previewContainer = view.findViewById<LinearLayout>(R.id.folderGridPreviewContainer)
        val tvCols = view.findViewById<TextView>(R.id.tvFolderColsCount)
        val tvRows = view.findViewById<TextView>(R.id.tvFolderRowsCount)
        val btnColsMinus = view.findViewById<ImageButton>(R.id.btnFolderColsMinus)
        val btnColsPlus = view.findViewById<ImageButton>(R.id.btnFolderColsPlus)
        val btnRowsMinus = view.findViewById<ImageButton>(R.id.btnFolderRowsMinus)
        val btnRowsPlus = view.findViewById<ImageButton>(R.id.btnFolderRowsPlus)
        val btnCancel = view.findViewById<TextView>(R.id.btnFolderGridCancel)
        val btnOk = view.findViewById<TextView>(R.id.btnFolderGridOk)

        val resolved = SettingsCardStyleHelper.resolve(requireContext())
        applyDialogTheme(
            card = card,
            tvTitle = tvTitle,
            tvRowsCount = tvRows,
            tvColsCount = tvCols,
            btnRowsPlus = btnRowsPlus,
            btnRowsMinus = btnRowsMinus,
            btnColsPlus = btnColsPlus,
            btnColsMinus = btnColsMinus,
            btnCancel = btnCancel,
            btnOk = btnOk,
            resolved = resolved
        )

        fun refresh() {
            tvCols.text = currentCols.toString()
            tvRows.text = currentRows.toString()
            btnColsMinus.alpha = if (currentCols > MIN_COLS) 1f else 0.35f
            btnColsPlus.alpha = if (currentCols < MAX_COLS) 1f else 0.35f
            btnRowsMinus.alpha = if (currentRows > MIN_ROWS) 1f else 0.35f
            btnRowsPlus.alpha = if (currentRows < MAX_ROWS) 1f else 0.35f
            renderBlockGrid(previewContainer, currentRows, currentCols, resolved.accent)
        }
        refresh()

        btnColsMinus.setOnClickListener {
            if (currentCols > MIN_COLS) {
                currentCols--
                refresh()
            }
        }
        btnColsPlus.setOnClickListener {
            if (currentCols < MAX_COLS) {
                currentCols++
                refresh()
            }
        }
        btnRowsMinus.setOnClickListener {
            if (currentRows > MIN_ROWS) {
                currentRows--
                refresh()
            }
        }
        btnRowsPlus.setOnClickListener {
            if (currentRows < MAX_ROWS) {
                currentRows++
                refresh()
            }
        }
        btnCancel.setOnClickListener { dismiss() }
        btnOk.setOnClickListener {
            prefs.edit()
                .putInt(FolderSettingsActivity.KEY_FOLDER_GRID_COLS, currentCols)
                .putInt(FolderSettingsActivity.KEY_FOLDER_GRID_ROWS, currentRows)
                .apply()
            onGridSavedListener?.invoke(currentCols, currentRows)
            dismiss()
        }
        return view
    }

    private fun renderBlockGrid(container: LinearLayout, rows: Int, cols: Int, cellColor: Int) {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val gapPx = when {
            rows >= 7 || cols >= 6 -> (8f * density).toInt()
            else -> (12f * density).toInt()
        }
        val cornerRadius = when {
            rows >= 7 || cols >= 6 -> 6f * density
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
        tvRowsCount.setTextColor(resolved.textPrimary)
        tvColsCount.setTextColor(resolved.textPrimary)

        val stepperTint = ColorUtils.setAlphaComponent(resolved.textPrimary, 130)
        btnRowsPlus.setColorFilter(stepperTint)
        btnRowsMinus.setColorFilter(stepperTint)
        btnColsPlus.setColorFilter(stepperTint)
        btnColsMinus.setColorFilter(stepperTint)

        val btnRadius = 12f * density
        val cancelFill = if (resolved.isDefaultDark && !resolved.hasCustomAccent) {
            ContextCompat.getColor(requireContext(), R.color.folder_cancel_fill)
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

    companion object {
        const val TAG = "FolderGridDialogFragment"
        private const val MIN_COLS = 3
        private const val MAX_COLS = 6
        private const val MIN_ROWS = 2
        private const val MAX_ROWS = 7

        fun newInstance() = FolderGridDialogFragment()
    }
}
