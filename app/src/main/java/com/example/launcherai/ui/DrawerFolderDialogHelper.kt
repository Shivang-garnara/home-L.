package com.example.launcherai.ui

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.launcherai.R
import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.data.model.SmartCategoryHelper
import com.example.launcherai.data.model.SmartFolderCategory

/**
 * Shared Nova-style Create / Edit Drawer Folder dialog (DialogAddDrawerGroupFragment + Smart Category presets).
 * Styled to match the dark Figma New drawer folder modal with category chips, outlined name input,
 * category auto-add / keep-in-main checkboxes, and Cancel / Add buttons.
 */
object DrawerFolderDialogHelper {

    fun showFolderEditorDialog(
        context: Context,
        initialTitle: String = "",
        initialKeepInMainDrawer: Boolean = false,
        initialCategoryId: String? = null,
        initialAutoAddNewApps: Boolean = false,
        installedApps: List<AppInfo> = emptyList(),
        isEditing: Boolean = false,
        onSave: (title: String, keepInMainDrawer: Boolean, categoryId: String?, autoAddNewApps: Boolean) -> Unit,
        onDelete: (() -> Unit)? = null
    ) {
        val density = context.resources.displayMetrics.density
        val resolved = SettingsCardStyleHelper.resolve(context)
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_new_drawer_folder, null)

        val card = dialogView.findViewById<LinearLayout>(R.id.cardNewDrawerFolderDialog)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvNewDrawerFolderTitle)
        val chipRow = dialogView.findViewById<LinearLayout>(R.id.llFolderCategoryChips)
        val input = dialogView.findViewById<EditText>(R.id.etDrawerFolderName)
        val rowAutoAdd = dialogView.findViewById<LinearLayout>(R.id.rowAutoAddCategory)
        val cbAutoAddCategory = dialogView.findViewById<CheckBox>(R.id.cbAutoAddCategory)
        val tvAutoAdd = dialogView.findViewById<TextView>(R.id.tvAutoAddCategory)
        val rowKeepInMain = dialogView.findViewById<LinearLayout>(R.id.rowKeepInMainDrawer)
        val cbKeepInMainDrawer = dialogView.findViewById<CheckBox>(R.id.cbKeepInMainDrawer)
        val tvKeepInMain = dialogView.findViewById<TextView>(R.id.tvKeepInMainDrawer)
        val btnCancel = dialogView.findViewById<TextView>(R.id.btnFolderDialogCancel)
        val btnAdd = dialogView.findViewById<TextView>(R.id.btnFolderDialogAdd)
        val btnDelete = dialogView.findViewById<TextView>(R.id.btnFolderDialogDelete)
        val btnSaveFull = dialogView.findViewById<TextView>(R.id.btnFolderDialogSaveFull)
        val spaceDeleteCancel = dialogView.findViewById<View>(R.id.spaceFolderDialogDeleteCancel)
        val spaceCancelAdd = dialogView.findViewById<View>(R.id.spaceFolderDialogCancelAdd)

        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 20f * density
            setColor(if (resolved.isDefaultDark) Color.parseColor("#1B1E27") else resolved.cardFill)
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }

        tvTitle.text = context.getString(
            if (isEditing) R.string.drawer_folder_edit_title else R.string.drawer_folder_new_title
        )
        tvTitle.setTextColor(resolved.textPrimary)

        input.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(
                if (resolved.isDefaultDark) Color.parseColor("#1B1E27")
                else ColorUtils.setAlphaComponent(resolved.textPrimary, 10)
            )
            setStroke(
                (1f * density).toInt().coerceAtLeast(1),
                if (resolved.isDefaultDark) Color.parseColor("#2B2D36") else resolved.cardStroke
            )
        }
        input.setTextColor(resolved.textPrimary)
        input.setHintTextColor(resolved.textSecondary)
        input.setText(initialTitle)
        input.setSelection(input.text.length)

        cbAutoAddCategory.background = SettingsCardStyleHelper.createCheckboxDrawable(context, resolved)
        cbKeepInMainDrawer.background = SettingsCardStyleHelper.createCheckboxDrawable(context, resolved)
        tvAutoAdd.setTextColor(resolved.textPrimary)
        tvKeepInMain.setTextColor(resolved.textPrimary)

        val cancelFill = if (resolved.isDefaultDark && !resolved.hasCustomAccent) {
            Color.parseColor("#173C49")
        } else {
            ColorUtils.setAlphaComponent(resolved.accent, if (resolved.isLight) 28 else 42)
        }
        btnCancel.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(cancelFill)
            setStroke((1f * density).toInt().coerceAtLeast(1), resolved.accent)
        }
        btnCancel.setTextColor(resolved.textPrimary)

        btnAdd.text = context.getString(
            if (isEditing) R.string.drawer_folder_save else R.string.drawer_folder_add
        )
        btnAdd.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 12f * density
            setColor(resolved.accent)
        }
        btnAdd.setTextColor(
            if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        )

        var selectedCategoryId: String? = SmartFolderCategory.fromIdOrName(initialCategoryId)?.id
        var lastAutoFilledTitle: String? = null
        val nonFolderApps = installedApps.filter { !it.isFolder }

        cbAutoAddCategory.isChecked = if (isEditing) initialAutoAddNewApps else (selectedCategoryId != null)
        cbKeepInMainDrawer.isChecked = initialKeepInMainDrawer

        rowAutoAdd.setOnClickListener { cbAutoAddCategory.toggle() }
        rowKeepInMain.setOnClickListener { cbKeepInMainDrawer.toggle() }

        fun updatePresetState() {
            val cat = SmartFolderCategory.fromIdOrName(selectedCategoryId)
            if (cat == null) {
                rowAutoAdd.visibility = View.GONE
                cbAutoAddCategory.isChecked = false
            } else {
                rowAutoAdd.visibility = View.VISIBLE
            }
        }

        val chipViews = mutableListOf<Pair<String?, TextView>>()
        val poppinsMedium = ResourcesCompat.getFont(context, R.font.poppins_medium)
        val onAccentColor = if (ColorUtils.calculateLuminance(resolved.accent) > 0.65) Color.BLACK else Color.WHITE
        val inactiveChipFill = if (resolved.isDefaultDark) {
            Color.parseColor("#252A36")
        } else {
            ColorUtils.setAlphaComponent(resolved.textPrimary, 18)
        }

        fun refreshChipStyles() {
            val unselectedFill = if (resolved.isLight) {
                ColorUtils.setAlphaComponent(resolved.textPrimary, 20)
            } else {
                ColorUtils.setAlphaComponent(Color.WHITE, 28)
            }
            val unselectedStroke = ColorUtils.setAlphaComponent(resolved.textSecondary, 70)
            chipViews.forEach { (catId, chip) ->
                val isSelected = (catId == selectedCategoryId)
                chip.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 500f * density
                    setColor(if (isSelected) resolved.accent else unselectedFill)
                    setStroke((1f * density).toInt().coerceAtLeast(1), if (isSelected) resolved.accent else unselectedStroke)
                }
                chip.setTextColor(if (isSelected) onAccentColor else resolved.textPrimary)
            }
        }

        fun addCategoryChip(catId: String?, label: String) {
            val chip = TextView(context).apply {
                text = label
                textSize = 12f
                typeface = poppinsMedium
                includeFontPadding = false
                gravity = Gravity.CENTER
                setPadding(
                    (14 * density).toInt(),
                    (6 * density).toInt(),
                    (14 * density).toInt(),
                    (6 * density).toInt()
                )
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    (32 * density).toInt()
                ).apply {
                    marginEnd = (8 * density).toInt()
                }
                setOnClickListener {
                    selectedCategoryId = catId
                    val cat = SmartFolderCategory.fromIdOrName(catId)
                    val currentText = input.text.toString().trim()
                    if (cat != null) {
                        if (currentText.isEmpty() || currentText == lastAutoFilledTitle) {
                            input.setText(cat.defaultTitle)
                            input.setSelection(input.text.length)
                            lastAutoFilledTitle = cat.defaultTitle
                        }
                        if (!isEditing) {
                            cbAutoAddCategory.isChecked = true
                        }
                    } else {
                        if (!isEditing && currentText == lastAutoFilledTitle) {
                            input.setText("")
                            lastAutoFilledTitle = null
                        }
                    }
                    refreshChipStyles()
                    updatePresetState()
                }
            }
            chipViews.add(catId to chip)
            chipRow.addView(chip)
        }

        addCategoryChip(null, context.getString(R.string.drawer_folder_custom_chip))
        for (cat in SmartFolderCategory.PRESET_CATEGORIES) {
            val matchCount = nonFolderApps.count { SmartCategoryHelper.matchesCategory(it, cat.id) }
            val chipLabel = if (matchCount > 0) "${cat.defaultTitle}($matchCount)" else cat.defaultTitle
            addCategoryChip(cat.id, chipLabel)
        }

        refreshChipStyles()
        updatePresetState()

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .create()

        val activityContent = (context as? Activity)?.window?.decorView?.findViewById<View>(android.R.id.content)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activityContent?.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }
        dialog.setOnDismissListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(null)
            }
        }

        val onSaveClick: (View) -> Unit = {
            val chosenCat = SmartFolderCategory.fromIdOrName(selectedCategoryId)
            val defaultFallback = chosenCat?.defaultTitle ?: "Folder"
            val title = input.text.toString().trim().ifEmpty { defaultFallback }
            val autoAdd = chosenCat != null && cbAutoAddCategory.isChecked
            onSave(title, cbKeepInMainDrawer.isChecked, chosenCat?.id, autoAdd)
            dialog.dismiss()
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnAdd.setOnClickListener(onSaveClick)
        btnSaveFull.setOnClickListener(onSaveClick)

        if (isEditing && onDelete != null) {
            val deleteFill = if (resolved.isLight) Color.argb(32, 245, 72, 72) else Color.parseColor("#3D1F28")
            val deleteStroke = Color.parseColor("#F54848")
            btnDelete.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f * density
                setColor(deleteFill)
                setStroke((1f * density).toInt().coerceAtLeast(1), deleteStroke)
            }
            btnDelete.setTextColor(if (resolved.isLight) deleteStroke else Color.WHITE)
            btnDelete.visibility = View.VISIBLE
            spaceDeleteCancel.visibility = View.VISIBLE
            spaceCancelAdd.visibility = View.GONE
            btnAdd.visibility = View.GONE

            btnSaveFull.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f * density
                setColor(resolved.accent)
            }
            btnSaveFull.setTextColor(onAccentColor)
            btnSaveFull.visibility = View.VISIBLE

            btnDelete.setOnClickListener {
                dialog.dismiss()
                onDelete()
            }
        }

        dialog.show()
        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            w.setDimAmount(0.5f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    w.setBackgroundBlurRadius(12)
                } catch (_: Throwable) {
                }
            }
            w.setLayout(
                (context.resources.displayMetrics.widthPixels - (32f * density).toInt()),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }
}
