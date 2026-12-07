package com.example.launcherai.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.PathParser
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Custom Icon Masking & Scaling engine (Phase 9.3R).
 * Applies icon size scale % and adaptive path masks (Rounded square, Round, Squircle, Flower, Teardrop, Hexagon, etc.)
 * across workspace icons, dock icons, and app drawer items.
 */
object IconShapeMasker {

    fun createMaskedIcon(
        context: Context,
        originalDrawable: Drawable?,
        shapeName: String,
        scalePercent: Int,
        targetSizePx: Int? = null,
        reshapeLegacy: Boolean? = null
    ): Drawable? {
        if (originalDrawable == null) return null

        val finalSize = targetSizePx ?: DeviceIconMetrics.getWorkspaceIconSizePx(
            context,
            context.resources.displayMetrics.widthPixels / 4,
            context.resources.displayMetrics.heightPixels / 5,
            scalePercent
        )

        val prefs = context.getSharedPreferences("workspace_prefs", Context.MODE_PRIVATE)
        val shouldReshape = reshapeLegacy ?: prefs.getBoolean("key_reshape_legacy_icons", true)

        val bitmap = Bitmap.createBitmap(finalSize, finalSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val path = createShapePath(shapeName, finalSize.toFloat())

        canvas.save()
        canvas.clipPath(path)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && originalDrawable is AdaptiveIconDrawable) {
            val bleed = (finalSize * 0.25f).toInt()
            val layerBounds = Rect(-bleed, -bleed, finalSize + bleed, finalSize + bleed)
            originalDrawable.background?.let { bg ->
                bg.bounds = layerBounds
                bg.draw(canvas)
            }
            originalDrawable.foreground?.let { fg ->
                fg.bounds = layerBounds
                fg.draw(canvas)
            }
        } else {
            if (shouldReshape) {
                // Nova Launcher legacy reshaping: draw clean white background fill, then center scaled legacy icon at 70%
                canvas.drawColor(android.graphics.Color.WHITE)
                val inset = (finalSize * 0.15f).toInt()
                originalDrawable.setBounds(inset, inset, finalSize - inset, finalSize - inset)
                originalDrawable.draw(canvas)
            } else {
                originalDrawable.setBounds(0, 0, finalSize, finalSize)
                originalDrawable.draw(canvas)
            }
        }
        canvas.restore()

        return BitmapDrawable(context.resources, bitmap)
    }

    fun createShapeThumbnail(context: Context, shapeName: String, sizePx: Int, color: Int): Drawable {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val path = createShapePath(shapeName, sizePx.toFloat())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
        return BitmapDrawable(context.resources, bitmap)
    }

    fun createShapePath(shapeName: String, size: Float): Path {
        val path = Path()
        val rect = RectF(0f, 0f, size, size)
        val cx = size / 2f
        val cy = size / 2f
        val radius = size / 2f

        when (shapeName.trim().lowercase()) {
            "round" -> {
                path.addCircle(cx, cy, radius, Path.Direction.CW)
            }
            "square" -> {
                path.addRect(rect, Path.Direction.CW)
            }
            "squircle" -> {
                val r = size * 0.38f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            "teardrop" -> {
                val radii = floatArrayOf(
                    radius, radius,
                    radius, radius,
                    radius, radius,
                    0f, 0f
                )
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }
            "pebble" -> {
                val radii = floatArrayOf(
                    radius, radius,
                    size * 0.2f, size * 0.2f,
                    radius, radius,
                    size * 0.2f, size * 0.2f
                )
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }
            "flower" -> {
                val parsed = PathParser.createPathFromPathData(
                    "M20.4594,3.8963C21.5525,-0.9429 28.4475,-0.9429 29.5406,3.8963C30.2491,7.0325 33.8481,8.5233 36.5667,6.8066C40.7615,4.1577 45.637,9.0333 42.9881,13.228C41.2714,15.9466 42.7622,19.5456 45.8984,20.2541C50.7376,21.3472 50.7376,28.2422 45.8984,29.3353C42.7622,30.0438 41.2714,33.6428 42.9881,36.3614C45.637,40.5562 40.7615,45.4317 36.5667,42.7829C33.8481,41.0661 30.2491,42.5569 29.5406,45.6932C28.4475,50.5323 21.5525,50.5323 20.4594,45.6932C19.7509,42.5569 16.1519,41.0661 13.4333,42.7829C9.2385,45.4317 4.363,40.5562 7.0119,36.3614C8.7286,33.6428 7.2378,30.0438 4.1016,29.3353C-0.7376,28.2422 -0.7376,21.3472 4.1016,20.2541C7.2378,19.5456 8.7286,15.9466 7.0119,13.228C4.363,9.0333 9.2385,4.1577 13.4333,6.8066C16.1519,8.5233 19.7509,7.0325 20.4594,3.8963Z"
                )
                val matrix = Matrix().apply {
                    val s = size / 50f
                    setScale(s, s)
                }
                parsed.transform(matrix)
                path.set(parsed)
            }
            "pentagon" -> {
                createPolygonPath(path, cx, cy, radius, 5)
            }
            "hexagon" -> {
                createPolygonPath(path, cx, cy, radius, 6, startAngle = 0.0)
            }
            "hexagon2", "hexagon_90" -> {
                createPolygonPath(path, cx, cy, radius, 6, startAngle = -Math.PI / 2.0)
            }
            "heptagon" -> {
                createPolygonPath(path, cx, cy, radius, 7)
            }
            "octagon" -> {
                createPolygonPath(path, cx, cy, radius, 8)
            }
            "vessel" -> {
                val radii = floatArrayOf(
                    size * 0.4f, size * 0.4f,
                    size * 0.1f, size * 0.1f,
                    size * 0.4f, size * 0.4f,
                    size * 0.1f, size * 0.1f
                )
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }
            "crop" -> {
                val r = size * 0.15f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            else -> { // "Rounded square (Default)"
                val r = size * 0.22f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
        }
        return path
    }

    private fun createPolygonPath(
        path: Path,
        cx: Float,
        cy: Float,
        radius: Float,
        sides: Int,
        startAngle: Double = -Math.PI / 2.0
    ) {
        val angleStep = 2.0 * Math.PI / sides
        for (i in 0 until sides) {
            val angle = startAngle + i * angleStep
            val x = cx + radius * cos(angle).toFloat()
            val y = cy + radius * sin(angle).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }
}
