package com.example.launcherai.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import com.example.launcherai.data.appdata.ResolvedStyle

/**
 * Miniature and interactive dialog block-grid preview matching Nova Launcher's FancyPrefGridView
 * for Folder Immersive Grid selection (rows x cols of rounded app icon slots inside a card frame).
 */
class FolderGridBlockPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var rows: Int = 3
        set(value) {
            field = value.coerceIn(2, 7)
            invalidate()
        }

    var cols: Int = 4
        set(value) {
            field = value.coerceIn(3, 7)
            invalidate()
        }

    var isMiniThumbnail: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val density = resources.displayMetrics.density

    private val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = androidx.core.content.ContextCompat.getColor(context, com.example.launcherai.R.color.setup_card_bg)
        style = Paint.Style.FILL
    }

    private val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = androidx.core.content.ContextCompat.getColor(context, com.example.launcherai.R.color.setup_card_stroke)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }

    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = androidx.core.content.ContextCompat.getColor(context, com.example.launcherai.R.color.accent_cyan)
        style = Paint.Style.FILL
    }

    private val frameRect = RectF()
    private val cellRect = RectF()

    fun setGrid(newRows: Int, newCols: Int) {
        rows = newRows
        cols = newCols
    }

    fun applyTheme(resolved: ResolvedStyle) {
        cardBgPaint.color = resolved.surface
        cardStrokePaint.color = resolved.cardStroke
        cellPaint.color = resolved.accent
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 4f || h <= 4f) return

        if (isMiniThumbnail) {
            val gap = 2.5f * density
            val availW = (w - gap * (cols - 1)).coerceAtLeast(1f)
            val availH = (h - gap * (rows - 1)).coerceAtLeast(1f)
            val cellSize = minOf(availW / cols, availH / rows)
            val totalW = cellSize * cols + gap * (cols - 1)
            val totalH = cellSize * rows + gap * (rows - 1)
            val startX = (w - totalW) / 2f
            val startY = (h - totalH) / 2f
            val cellCorner = 2f * density

            cellPaint.alpha = 255
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val left = startX + c * (cellSize + gap)
                    val top = startY + r * (cellSize + gap)
                    cellRect.set(left, top, left + cellSize, top + cellSize)
                    canvas.drawRoundRect(cellRect, cellCorner, cellCorner, cellPaint)
                }
            }
            return
        }

        val pad = 6f * density
        frameRect.set(pad, pad, w - pad, h - pad)
        val corner = 16f * density
        canvas.drawRoundRect(frameRect, corner, corner, cardBgPaint)
        canvas.drawRoundRect(frameRect, corner, corner, cardStrokePaint)

        val innerPad = 14f * density
        val availW = (frameRect.width() - innerPad * 2).coerceAtLeast(1f)
        val availH = (frameRect.height() - innerPad * 2).coerceAtLeast(1f)

        val gap = 6f * density
        val cellW = ((availW - gap * (cols - 1)) / cols).coerceAtLeast(2f)
        val cellH = ((availH - gap * (rows - 1)) / rows).coerceAtLeast(2f)
        val cellCorner = 6f * density

        cellPaint.alpha = 255
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = frameRect.left + innerPad + c * (cellW + gap)
                val top = frameRect.top + innerPad + r * (cellH + gap)
                cellRect.set(left, top, left + cellW, top + cellH)
                canvas.drawRoundRect(cellRect, cellCorner, cellCorner, cellPaint)
            }
        }
    }
}
