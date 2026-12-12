package com.example.launcherai.data.enums

import android.content.Context
import androidx.annotation.StringRes
import com.example.launcherai.R

enum class DockCornerShape(val label: String, @StringRes val stringResId: Int) {
    CROP("Crop", R.string.shape_crop),
    ROUND("Round", R.string.folder_icon_shape_round),
    SQUIRCLE("Squircle", R.string.folder_icon_shape_squircle);

    fun getLabel(context: Context): String {
        return context.getString(stringResId)
    }

    companion object {
        fun fromName(name: String?): DockCornerShape {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ROUND
        }
    }
}