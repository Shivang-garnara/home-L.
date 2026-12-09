package com.example.launcherai.ui

import android.app.Dialog
import android.content.DialogInterface
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.launcherai.R

class SetDefaultLauncherDialogFragment : DialogFragment() {

    var onSetDefaultClickListener: (() -> Unit)? = null
    var onDismissListener: (() -> Unit)? = null

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.requestFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_set_default_launcher, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val resolved = SettingsCardStyleHelper.resolve(requireContext())
        (view as? com.google.android.material.card.MaterialCardView)?.apply {
            setCardBackgroundColor(resolved.cardFill)
            strokeColor = resolved.cardStroke
        }
        val inner = (view as? ViewGroup)?.getChildAt(0) ?: view
        SettingsCardStyleHelper.applyDialogTheme(inner, requireContext())
        val density = resources.displayMetrics.density

        val btnClose = view.findViewById<ImageView>(R.id.btnClose)
        val btnSetAsDefault = view.findViewById<TextView>(R.id.btnSetAsDefault)
        btnClose?.setColorFilter(resolved.accent)
        btnSetAsDefault?.apply {
            backgroundTintList = null
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 12f * density
                setColor(resolved.accent)
            }
            setTextColor(
                if (androidx.core.graphics.ColorUtils.calculateLuminance(resolved.accent) > 0.65)
                    Color.BLACK else Color.WHITE
            )
        }
        val itemSelected: View? = null

        btnClose?.setOnClickListener {
            dismiss()
        }

        btnSetAsDefault?.setOnClickListener {
            dismiss()
            onSetDefaultClickListener?.invoke()
        }

        itemSelected?.setOnClickListener {
            dismiss()
            onSetDefaultClickListener?.invoke()
        }
    }

    override fun onStart() {
        super.onStart()
        val width = (resources.displayMetrics.widthPixels * 0.90).toInt()
        dialog?.window?.let { window ->
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.setDimAmount(0.6f)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val radius = (35 * resources.displayMetrics.density).toInt()
                    window.attributes = window.attributes.apply {
                        blurBehindRadius = radius
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        onDismissListener?.invoke()
    }

    companion object {
        const val TAG = "SetDefaultLauncherDialogFragment"

        fun newInstance(
            onSetDefault: () -> Unit,
            onDismiss: (() -> Unit)? = null
        ): SetDefaultLauncherDialogFragment {
            return SetDefaultLauncherDialogFragment().apply {
                onSetDefaultClickListener = onSetDefault
                onDismissListener = onDismiss
            }
        }
    }
}
