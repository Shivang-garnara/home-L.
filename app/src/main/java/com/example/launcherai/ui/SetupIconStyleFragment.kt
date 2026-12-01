package com.example.launcherai.ui

import android.content.Context
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.launcherai.R
import com.example.launcherai.databinding.FragmentSetupIconStyleBinding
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

        // Icon Size Slider (70% - 150%, default 125%)
        val currentSize = prefs.getInt("key_icon_size_percent", 125)
        binding.seekIconSize.progress = (currentSize - 70).coerceIn(0, 80)
        updateIconSizeDisplay(currentSize)

        binding.seekIconSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val size = 70 + progress
                updateIconSizeDisplay(size)
                prefs.edit().putInt("key_icon_size_percent", size).apply()
                updateSwatchPreview()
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

        // Icon Shapes (Round is default)
        val currentShape = prefs.getString("key_icon_shape", "Round") ?: "Round"
        updateShapeSelectionUI(currentShape)

        binding.shapeRound.setOnClickListener { selectIconShape("Round") }
        binding.shapeSquircle.setOnClickListener { selectIconShape("Squircle") }
        binding.shapeRoundedSquare.setOnClickListener { selectIconShape("Rounded square") }
        binding.shapeFlower.setOnClickListener { selectIconShape("Flower") }

        binding.btnMoreShapes.setOnClickListener {
            showMoreShapesDialog()
        }

        updateSwatchPreview()
    }

    fun showMoreShapesDialog() {
        val dialog = MoreShapesDialogFragment.newInstance()
        dialog.onShapeSelectedListener = { selectedShape ->
            selectIconShape(selectedShape)
        }
        dialog.show(parentFragmentManager, MoreShapesDialogFragment.TAG)
    }

    private fun updateIconSizeDisplay(size: Int) {
        if (_binding == null) return
        binding.tvIconSizeValue.text = "$size%"
    }

    private fun selectIconShape(shape: String) {
        requireContext().getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
            .edit().putString("key_icon_shape", shape).apply()
        updateShapeSelectionUI(shape)
        updateSwatchPreview()
    }

    private fun updateSwatchPreview() {
        if (_binding == null) return
        val context = requireContext()
        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val shape = prefs.getString("key_icon_shape", "Round") ?: "Round"
        val sizePercent = prefs.getInt("key_icon_size_percent", 125)

        val baseSizePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._42sdp)
        val minSizePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._24sdp)
        val maxSizePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._46sdp)
        val scaledSizePx = (baseSizePx * (sizePercent / 125f)).toInt().coerceIn(minSizePx, maxSizePx)

        val swatches = listOf(
            binding.swatchCyan to ContextCompat.getColor(context, R.color.setup_swatch_cyan),
            binding.swatchWhite to ContextCompat.getColor(context, R.color.white),
            binding.swatchGreen to ContextCompat.getColor(context, R.color.setup_swatch_green),
            binding.swatchMagenta to ContextCompat.getColor(context, R.color.setup_swatch_magenta)
        )

        swatches.forEach { (view, color) ->
            view.backgroundTintList = null
            view.background = IconShapeMasker.createShapeThumbnail(context, shape, scaledSizePx, color)
            view.layoutParams = view.layoutParams.apply {
                width = scaledSizePx
                height = scaledSizePx
            }
        }
    }

    private fun updateShapeSelectionUI(shape: String) {
        if (_binding == null) return
        val context = requireContext()
        val activeColor = ContextCompat.getColor(context, R.color.setup_swatch_cyan)
        val inactiveColor = ContextCompat.getColor(context, R.color.setup_text_secondary)
        val textWhite = ContextCompat.getColor(context, R.color.white)

        val normalized = shape.trim().lowercase()

        // Reset all shapes to unselected state
        binding.ivShapeRound.isSelected = false
        binding.checkShapeRound.visibility = View.GONE
        binding.tvShapeRound.setTextColor(inactiveColor)

        binding.ivShapeSquircle.isSelected = false
        binding.checkShapeSquircle.visibility = View.GONE
        binding.tvShapeSquircle.setTextColor(inactiveColor)

        binding.ivShapeRoundedSquare.isSelected = false
        binding.checkShapeRoundedSquare.visibility = View.GONE
        binding.tvShapeRoundedSquare.setTextColor(inactiveColor)

        binding.ivShapeFlower.setImageResource(R.drawable.ic_setup_shape_flower)
        binding.ivShapeFlower.imageTintList = null
        binding.checkShapeFlower.visibility = View.GONE
        binding.tvShapeFlower.setTextColor(inactiveColor)

        binding.ivShapeMoreBg.backgroundTintList = null
        binding.ivShapeMoreBg.setBackgroundResource(R.drawable.bg_setup_more_shapes_btn)
        binding.tvShapeMore.setTextColor(textWhite)
        binding.tvShapeMore.text = getString(R.string.setup_shape_more)

        when (normalized) {
            "round" -> {
                binding.ivShapeRound.isSelected = true
                binding.checkShapeRound.visibility = View.VISIBLE
                binding.tvShapeRound.setTextColor(activeColor)
            }
            "squircle" -> {
                binding.ivShapeSquircle.isSelected = true
                binding.checkShapeSquircle.visibility = View.VISIBLE
                binding.tvShapeSquircle.setTextColor(activeColor)
            }
            "rounded square" -> {
                binding.ivShapeRoundedSquare.isSelected = true
                binding.checkShapeRoundedSquare.visibility = View.VISIBLE
                binding.tvShapeRoundedSquare.setTextColor(activeColor)
            }
            "flower" -> {
                binding.ivShapeFlower.setImageResource(R.drawable.ic_setup_shape_flower_selected)
                binding.checkShapeFlower.visibility = View.VISIBLE
                binding.tvShapeFlower.setTextColor(activeColor)
            }
            else -> {
                val moreSizePx = resources.getDimensionPixelSize(com.intuit.sdp.R.dimen._42sdp)
                binding.ivShapeMoreBg.backgroundTintList = null
                binding.ivShapeMoreBg.background = IconShapeMasker.createShapeThumbnail(
                    context,
                    shape,
                    moreSizePx,
                    activeColor
                )
                binding.tvShapeMore.setTextColor(activeColor)
                binding.tvShapeMore.text = shape
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
