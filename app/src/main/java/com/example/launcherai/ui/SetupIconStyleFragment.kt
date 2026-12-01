package com.example.launcherai.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.launcherai.R
import com.example.launcherai.databinding.FragmentSetupIconStyleBinding
import com.example.launcherai.icons.DeviceIconMetrics
import com.example.launcherai.icons.IconShapeMasker

class SetupIconStyleFragment : Fragment() {

    private var _binding: FragmentSetupIconStyleBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSetupIconStyleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initIconStyleStep()
    }

    override fun onResume() {
        super.onResume()
        initIconStyleStep()
    }

    private fun initIconStyleStep() {
        if (_binding == null) return
        val context = requireContext()
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)

        // Color Swatches
        val currentAccent = prefs.getString("key_accent_color", "#00BCD4") ?: "#00BCD4"
        updateColorSwatchSelection(currentAccent)

        binding.containerSwatchCyan.setOnClickListener { selectAccentColor("#00BCD4") }
        binding.containerSwatchWhite.setOnClickListener { selectAccentColor("#FFFFFF") }
        binding.containerSwatchGreen.setOnClickListener { selectAccentColor("#00E676") }
        binding.containerSwatchMagenta.setOnClickListener { selectAccentColor("#E040FB") }

        // Icon Size Slider (70% - 150%, default 125%)
        val currentSize = prefs.getInt("key_icon_size_percent", 125)
        binding.seekIconSize.progress = (currentSize - 70).coerceIn(0, 80)
        updateIconSizeDisplay(currentSize)

        binding.seekIconSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val size = 70 + progress
                updateIconSizeDisplay(size)
                prefs.edit().putInt("key_icon_size_percent", size).apply()
                updateIconPreview()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.btnIconSizeMinus.setOnClickListener {
            val nextProg = (binding.seekIconSize.progress - 5).coerceAtLeast(0)
            binding.seekIconSize.progress = nextProg
        }

        binding.btnIconSizePlus.setOnClickListener {
            val nextProg = (binding.seekIconSize.progress + 5).coerceAtMost(80)
            binding.seekIconSize.progress = nextProg
        }

        // Icon Shapes (Round is default in Nova 8.9.9)
        val currentShape = prefs.getString("key_icon_shape", "Round") ?: "Round"
        updateShapeSelectionUI(currentShape)

        binding.shapeRound.setOnClickListener { selectIconShape("Round") }
        binding.shapeSquircle.setOnClickListener { selectIconShape("Squircle") }
        binding.shapeRoundedSquare.setOnClickListener { selectIconShape("Rounded square") }
        binding.shapeFlower.setOnClickListener { selectIconShape("Flower") }

        binding.btnMoreShapes.setOnClickListener {
            showMoreShapesDialog()
        }

        updateIconPreview()
    }

    fun showMoreShapesDialog() {
        val dialog = MoreShapesDialogFragment.newInstance()
        dialog.onShapeSelectedListener = { selectedShape ->
            selectIconShape(selectedShape)
        }
        dialog.show(parentFragmentManager, MoreShapesDialogFragment.TAG)
    }

    private fun selectAccentColor(colorHex: String) {
        requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            .edit().putString("key_accent_color", colorHex).apply()
        updateColorSwatchSelection(colorHex)
    }

    private fun updateColorSwatchSelection(selectedHex: String) {
        if (_binding == null) return
        binding.ringSwatchCyan.visibility = if (selectedHex.equals("#00BCD4", ignoreCase = true)) View.VISIBLE else View.GONE
        binding.ringSwatchWhite.visibility = if (selectedHex.equals("#FFFFFF", ignoreCase = true)) View.VISIBLE else View.GONE
        binding.ringSwatchGreen.visibility = if (selectedHex.equals("#00E676", ignoreCase = true)) View.VISIBLE else View.GONE
        binding.ringSwatchMagenta.visibility = if (selectedHex.equals("#E040FB", ignoreCase = true)) View.VISIBLE else View.GONE
    }

    private fun updateIconSizeDisplay(size: Int) {
        if (_binding == null) return
        binding.tvIconSizeValue.text = "$size%"
    }

    private fun selectIconShape(shape: String) {
        requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            .edit().putString("key_icon_shape", shape).apply()
        updateShapeSelectionUI(shape)
        updateIconPreview()
    }

    private fun updateShapeSelectionUI(shape: String) {
        if (_binding == null) return
        val context = requireContext()
        val activeColor = ContextCompat.getColor(context, R.color.nova_accent_orange)
        val inactiveColor = Color.parseColor("#555555")
        val textWhite = ContextCompat.getColor(context, R.color.white)

        // Reset all shapes to inactive
        binding.ivShapeRound.backgroundTintList = ColorStateList.valueOf(inactiveColor)
        binding.tvShapeRound.setTextColor(textWhite)
        binding.ivShapeSquircle.backgroundTintList = ColorStateList.valueOf(inactiveColor)
        binding.tvShapeSquircle.setTextColor(textWhite)
        binding.ivShapeRoundedSquare.backgroundTintList = ColorStateList.valueOf(inactiveColor)
        binding.tvShapeRoundedSquare.setTextColor(textWhite)
        binding.ivShapeFlower.backgroundTintList = ColorStateList.valueOf(inactiveColor)
        binding.tvShapeFlower.setTextColor(textWhite)
        binding.ivShapeMore.backgroundTintList = ColorStateList.valueOf(inactiveColor)
        binding.tvShapeMore.setTextColor(textWhite)
        binding.tvShapeMore.text = "More"

        when (shape.trim().lowercase()) {
            "round" -> {
                binding.ivShapeRound.backgroundTintList = ColorStateList.valueOf(activeColor)
                binding.tvShapeRound.setTextColor(activeColor)
            }
            "squircle" -> {
                binding.ivShapeSquircle.backgroundTintList = ColorStateList.valueOf(activeColor)
                binding.tvShapeSquircle.setTextColor(activeColor)
            }
            "rounded square" -> {
                binding.ivShapeRoundedSquare.backgroundTintList = ColorStateList.valueOf(activeColor)
                binding.tvShapeRoundedSquare.setTextColor(activeColor)
            }
            "flower" -> {
                binding.ivShapeFlower.backgroundTintList = ColorStateList.valueOf(activeColor)
                binding.tvShapeFlower.setTextColor(activeColor)
            }
            else -> {
                // Extended shape chosen from MoreShapesDialogFragment
                binding.ivShapeMore.backgroundTintList = ColorStateList.valueOf(activeColor)
                binding.tvShapeMore.setTextColor(activeColor)
                binding.tvShapeMore.text = shape
            }
        }
    }

    private fun updateIconPreview() {
        if (_binding == null) return
        val context = requireContext()
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val shape = prefs.getString("key_icon_shape", "Round") ?: "Round"
        val sizePercent = prefs.getInt("key_icon_size_percent", 125)

        val baseDrawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
        val previewSizePx = DeviceIconMetrics.getPreviewIconSizePx(context, sizePercent)
        val masked = IconShapeMasker.createMaskedIcon(context, baseDrawable, shape, sizePercent, targetSizePx = previewSizePx)
        binding.ivIconStylePreview.setImageDrawable(masked ?: baseDrawable)

        binding.ivIconStylePreview.layoutParams = binding.ivIconStylePreview.layoutParams.apply {
            width = previewSizePx
            height = previewSizePx
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
