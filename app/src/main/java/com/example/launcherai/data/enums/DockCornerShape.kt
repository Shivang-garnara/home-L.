package com.example.launcherai.data.enums

enum class DockCornerShape(val label: String) {
    CROP("Crop"),
    ROUND("Round"),
    SQUIRCLE("Squircle");

    companion object {
        fun fromName(name: String?): DockCornerShape {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ROUND
        }
    }
}