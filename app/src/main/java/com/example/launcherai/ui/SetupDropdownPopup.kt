package com.example.launcherai.ui

import android.app.Activity
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.fragment.app.Fragment
import com.example.launcherai.R

/**
 * Shared Figma-styled dropdown popup with blurred/dimmed scrim and anchor-relative positioning.
 */
object SetupDropdownPopup {

    fun show(
        fragment: Fragment,
        anchor: View,
        options: Array<String>,
        onSelected: (String) -> Unit
    ): PopupWindow = show(fragment.requireActivity(), anchor, options, onSelected)

    fun show(
        activity: Activity,
        anchor: View,
        options: Array<String>,
        onSelected: (String) -> Unit
    ): PopupWindow {
        val resources = activity.resources
        val poppinsMedium = ResourcesCompat.getFont(activity, R.font.poppins_medium)
        val itemVerticalPadding = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._6sdp)
        val textSizePx = resources.getDimension(com.intuit.ssp.R.dimen._13ssp)
        return showViews(activity, anchor, options.size, { index, textColor ->
            TextView(activity).apply {
                text = options[index]
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_PX, textSizePx)
                typeface = poppinsMedium
                includeFontPadding = false
                maxLines = 1
                setPadding(0, itemVerticalPadding, 0, itemVerticalPadding)
            }
        }) { index ->
            onSelected(options[index])
        }
    }

    fun showViews(
        activity: Activity,
        anchor: View,
        itemCount: Int,
        createView: (index: Int, textColor: Int) -> View,
        onSelected: (index: Int) -> Unit
    ): PopupWindow {
        val context = activity
        val resources = activity.resources
        val popupRoot = LayoutInflater.from(context)
            .inflate(R.layout.popup_setup_dropdown, null) as FrameLayout
        val popupCard = popupRoot.findViewById<LinearLayout>(R.id.popupCard)

        val dividerHeight = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._1sdp)
        val dividerMargin = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._2sdp)
        val isSetup = activity is SetupActivity
        val resolved = if (isSetup) null else SettingsCardStyleHelper.resolve(context)
        if (resolved == null || resolved.isDefaultDark) {
            popupCard.background = ContextCompat.getDrawable(context, R.drawable.bg_popup)?.mutate()
        } else {
            val density = resources.displayMetrics.density
            popupCard.background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 24f * density
                setColor(resolved.cardFill or 0xFF000000.toInt())
                setStroke((1f * density).toInt().coerceAtLeast(1), resolved.cardStroke)
            }
        }
        val dividerColor = resolved?.cardStroke ?: ContextCompat.getColor(context, R.color.setup_card_stroke)
        val textColor = resolved?.textPrimary ?: ContextCompat.getColor(context, R.color.white)

        val popupWindow = PopupWindow(
            popupRoot,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            isClippingEnabled = false
        }

        var maxItemWidth = 0

        for (index in 0 until itemCount) {
            val itemView = createView(index, textColor).apply {
                measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
                )
                if (measuredWidth > maxItemWidth) {
                    maxItemWidth = measuredWidth
                }
                setOnClickListener {
                    onSelected(index)
                    popupWindow.dismiss()
                }
            }
            popupCard.addView(
                itemView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            if (index < itemCount - 1) {
                val divider = View(context).apply {
                    setBackgroundColor(dividerColor)
                }
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dividerHeight
                ).apply {
                    topMargin = dividerMargin
                    bottomMargin = dividerMargin
                }
                popupCard.addView(divider, lp)
            }
        }

        val activityContent = activity.window.decorView.findViewById<View>(android.R.id.content)
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val edgeMargin = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._13sdp)
        val minCardWidth = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._113sdp)

        val cardWidth = maxOf(
            minCardWidth,
            maxItemWidth + popupCard.paddingLeft + popupCard.paddingRight
        ).coerceAtMost(screenWidth - edgeMargin * 2)

        popupCard.measure(
            View.MeasureSpec.makeMeasureSpec(cardWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(screenHeight, View.MeasureSpec.AT_MOST)
        )
        val cardHeight = popupCard.measuredHeight

        val anchorLoc = IntArray(2)
        anchor.getLocationInWindow(anchorLoc)
        val anchorOverlap = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._4sdp)

        val targetX = (anchorLoc[0] + anchor.width - cardWidth)
            .coerceIn(edgeMargin, (screenWidth - cardWidth - edgeMargin).coerceAtLeast(edgeMargin))

        val belowY = anchorLoc[1] + anchor.height - anchorOverlap
        val targetY = if (belowY + cardHeight <= screenHeight - edgeMargin) {
            belowY
        } else {
            (anchorLoc[1] - cardHeight + anchorOverlap).coerceAtLeast(edgeMargin)
        }

        (popupCard.layoutParams as FrameLayout.LayoutParams).apply {
            width = cardWidth
            height = ViewGroup.LayoutParams.WRAP_CONTENT
            leftMargin = targetX
            topMargin = targetY
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activityContent?.setRenderEffect(
                RenderEffect.createBlurEffect(10f, 10f, Shader.TileMode.CLAMP)
            )
        }

        popupRoot.setOnClickListener {
            popupWindow.dismiss()
        }

        popupWindow.setOnDismissListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                activityContent?.setRenderEffect(null)
            }
        }

        popupWindow.showAtLocation(activity.window.decorView, Gravity.NO_GRAVITY, 0, 0)
        return popupWindow
    }
}
