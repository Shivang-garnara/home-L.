package com.example.launcherai.ui

import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.launcherai.R
import com.example.launcherai.data.appdata.SearchBarConfig
import com.example.launcherai.data.model.AppInfo
import com.example.launcherai.icons.DeviceIconMetrics
import com.example.launcherai.icons.IconShapeMasker

class AppsAdapter(
    private var apps: List<AppInfo>,
    private val onAppClick: (AppInfo, View) -> Unit,
    private val onAppLongClick: ((View, AppInfo, Float, Float) -> Boolean)? = null,
    private var displayMode: DisplayMode = DisplayMode.GRID,
    private val isFolder: Boolean = false
) : RecyclerView.Adapter<AppsAdapter.AppViewHolder>() {

    private var horizontalContainerWidthPx: Int = 0

    fun updateHorizontalContainerWidth(widthPx: Int) {
        if (widthPx > 0 && horizontalContainerWidthPx != widthPx) {
            horizontalContainerWidthPx = widthPx
            if (displayMode == DisplayMode.HORIZONTAL) {
                notifyDataSetChanged()
            }
        }
    }

    enum class DisplayMode {
        GRID,
        LIST,
        HORIZONTAL
    }

    fun setDisplayMode(mode: DisplayMode) {
        if (this.displayMode != mode) {
            this.displayMode = mode
            notifyDataSetChanged()
        }
    }

    fun updateApps(newApps: List<AppInfo>) {
        apps = newApps
        notifyDataSetChanged()
    }

    fun getApps(): List<AppInfo> = apps

    override fun getItemViewType(position: Int): Int {
        return if (displayMode == DisplayMode.LIST) 1 else 0
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        if (parent.width > 0) {
            horizontalContainerWidthPx = parent.width
        }
        val layoutRes = if (viewType == 1) R.layout.item_app_list else R.layout.item_app_grid
        val view = LayoutInflater.from(parent.context).inflate(layoutRes, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val lp = holder.itemView.layoutParams
        if (displayMode == DisplayMode.HORIZONTAL) {
            val dm = holder.itemView.resources.displayMetrics
            val prefs = holder.itemView.context.getSharedPreferences("workspace_prefs", android.content.Context.MODE_PRIVATE)
            val cols = if (isFolder) {
                prefs.getInt("key_folder_grid_cols", 4).coerceAtLeast(1)
            } else {
                prefs.getInt("key_drawer_grid_cols", 5).coerceAtLeast(1)
            }
            val availW = if (horizontalContainerWidthPx > 0) {
                horizontalContainerWidthPx
            } else {
                dm.widthPixels - (if (isFolder) (72 * dm.density).toInt() else (16 * dm.density).toInt())
            }
            val itemWidth = (availW / cols).coerceAtLeast((56 * dm.density).toInt())
            if (lp != null && lp.width != itemWidth) {
                lp.width = itemWidth
                holder.itemView.layoutParams = lp
            }
        } else {
            if (lp != null && lp.width != ViewGroup.LayoutParams.MATCH_PARENT) {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                holder.itemView.layoutParams = lp
            }
        }
        val app = apps[position]
        holder.bind(app)
    }

    override fun getItemCount(): Int = apps.size

    inner class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivAppIcon)
        private val tvLabel: TextView = itemView.findViewById(R.id.tvAppLabel)

        fun bind(app: AppInfo) {
            tvLabel.text = app.label
            val prefs = itemView.context.getSharedPreferences("workspace_prefs", android.content.Context.MODE_PRIVATE)
            val shape = prefs.getString("key_icon_shape", "Round") ?: "Round"

            val iconSizePercent: Int
            val labelVisible: Boolean
            val labelSizePercent: Int
            val labelFont: String
            val labelColor: Int
            val labelShadow: Boolean
            val labelSingleLine: Boolean

            if (isFolder) {
                val matchDesktop = prefs.getBoolean("key_folder_match_desktop_size", true)
                iconSizePercent = if (matchDesktop) {
                    prefs.getInt("key_desktop_icon_size_percent", 100)
                } else {
                    prefs.getInt("key_folder_icon_size_percent", 100)
                }
                labelVisible = prefs.getBoolean("key_folder_label_visible", true)
                labelSizePercent = prefs.getInt("key_folder_label_size_percent", 100)
                labelFont = prefs.getString("key_folder_label_font", "Normal") ?: "Normal"
                labelColor = prefs.getInt("key_folder_label_color", 0xFFFFFFFF.toInt())
                labelShadow = prefs.getBoolean("key_folder_label_shadow", true)
                labelSingleLine = prefs.getBoolean("key_folder_label_single_line", true)
            } else {
                iconSizePercent = prefs.getInt("key_drawer_icon_size_percent", 100)
                labelVisible = prefs.getBoolean("key_drawer_label_visible", true)
                labelSizePercent = prefs.getInt("key_drawer_label_size_percent", 100)
                labelFont = prefs.getString("key_drawer_label_font", "Normal") ?: "Normal"
                val drawerStyle = SurfaceStyleConfig.loadSurfaceStyle(
                    itemView.context,
                    SurfaceStyleConfig.SurfaceId.APP_DRAWER
                )
                val rawTextColor = prefs.getInt("key_drawer_label_color", drawerStyle.textColor)
                val adjustContrast = prefs.getBoolean("key_drawer_low_contrast_adjust", true)
                labelColor = if (adjustContrast) {
                    SearchBarConfig.resolveContrastColor(
                        rawTextColor,
                        drawerStyle.surfaceColor,
                        drawerStyle.textMinContrast
                    )
                } else {
                    rawTextColor
                }
                labelShadow = prefs.getBoolean("key_drawer_label_shadow", false)
                labelSingleLine = prefs.getBoolean("key_drawer_label_single_line", true)
            }

            val cols = if (isFolder) {
                prefs.getInt("key_folder_grid_cols", 4).coerceAtLeast(1)
            } else {
                prefs.getInt("key_drawer_grid_cols", 5).coerceAtLeast(1)
            }

            val sizePx = if (displayMode == DisplayMode.LIST) {
                DeviceIconMetrics.getListIconSizePx(itemView.context, iconSizePercent)
            } else {
                DeviceIconMetrics.getDrawerIconSizePx(itemView.context, cols, iconSizePercent)
            }

            if (app.isFolder) {
                val childDrawables = app.folderChildren.mapNotNull { it.icon }
                val folderIcon = com.example.launcherai.icons.FolderIconRenderer.renderFolderIconFromPrefs(
                    itemView.context,
                    childDrawables,
                    targetSizePx = sizePx
                )
                ivIcon.setImageDrawable(folderIcon)
            } else {
                val maskedIcon = IconShapeMasker.createMaskedIcon(
                    itemView.context,
                    app.icon ?: androidx.core.content.ContextCompat.getDrawable(itemView.context, R.mipmap.ic_launcher),
                    shape,
                    iconSizePercent,
                    targetSizePx = sizePx
                )

                if (maskedIcon != null) {
                    ivIcon.setImageDrawable(maskedIcon)
                } else if (app.icon != null) {
                    ivIcon.setImageDrawable(app.icon)
                } else {
                    ivIcon.setImageResource(R.mipmap.ic_launcher)
                }
            }

            val iconShadow = prefs.getBoolean("key_icon_shadow", true)
            ivIcon.elevation = if (iconShadow) 4f * itemView.context.resources.displayMetrics.density else 0f

            ivIcon.layoutParams = ivIcon.layoutParams.apply {
                width = sizePx
                height = sizePx
            }

            // Apply independent drawer label typography
            if (!labelVisible) {
                tvLabel.visibility = View.GONE
            } else {
                tvLabel.visibility = View.VISIBLE
                val baseTextSizeSp = if (displayMode == DisplayMode.LIST) 14f else 11f
                tvLabel.textSize = baseTextSizeSp * (labelSizePercent / 100f)
                tvLabel.typeface = when (labelFont) {
                    "Medium" -> android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                    "Condensed" -> android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL)
                    "Light" -> android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL)
                    else -> android.graphics.Typeface.DEFAULT
                }
                tvLabel.setTextColor(labelColor)
                val isDark = androidx.core.graphics.ColorUtils.calculateLuminance(labelColor) < 0.5
                if (labelShadow) {
                    if (isDark) {
                        tvLabel.setShadowLayer(3f, 0f, 1f, 0x44FFFFFF.toInt())
                    } else {
                        tvLabel.setShadowLayer(4f, 0f, 2f, 0x88000000.toInt())
                    }
                } else {
                    tvLabel.setShadowLayer(0f, 0f, 0f, 0)
                }
                if (labelSingleLine) {
                    tvLabel.maxLines = 1
                    tvLabel.isSingleLine = true
                } else {
                    tvLabel.maxLines = 2
                    tvLabel.isSingleLine = false
                }
            }

            var lastTouchX = 0f
            var lastTouchY = 0f

            itemView.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    val loc = IntArray(2)
                    itemView.getLocationOnScreen(loc)
                    lastTouchX = loc[0] + event.x
                    lastTouchY = loc[1] + event.y
                }
                false
            }

            itemView.setOnClickListener {
                onAppClick(app, ivIcon)
            }

            itemView.setOnLongClickListener { v ->
                onAppLongClick?.invoke(v, app, lastTouchX, lastTouchY) ?: false
            }
        }
    }
}
