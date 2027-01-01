package com.ontariofishingmap.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Renders crisp angler-themed fish pins and cluster badges directly on Android Canvas
 * and caches the resulting BitmapDescriptors. Avoids offscreen ComposeView inflation
 * during map pan/zoom for 60 FPS scrolling across 2,800+ waterbodies.
 */
class FishingMarkerIconCache(context: Context) {

    private val density = context.resources.displayMetrics.density
    private val spotCache = ConcurrentHashMap<Long, BitmapDescriptor>()
    private val clusterCache = ConcurrentHashMap<String, BitmapDescriptor>()

    private val colorLakeTeal = Color.parseColor("#15657A")
    private val colorPineGreen = Color.parseColor("#0B4F3A")
    private val colorMidPine = Color.parseColor("#0F5E4B")
    private val colorSunsetAmber = Color.parseColor("#D97706")
    private val colorFishEye = Color.parseColor("#0A2E23")

    fun getSpotIcon(speciesCount: Int, isFavorite: Boolean): BitmapDescriptor {
        val key = (speciesCount.toLong() shl 1) or (if (isFavorite) 1L else 0L)
        return spotCache.getOrPut(key) {
            createSpotBitmapDescriptor(speciesCount, isFavorite)
        }
    }

    fun getClusterIcon(clusterSize: Int): BitmapDescriptor {
        val bucketLabel = clusterBucketLabel(clusterSize)
        return clusterCache.getOrPut(bucketLabel) {
            createClusterBitmapDescriptor(clusterSize, bucketLabel)
        }
    }

    private fun clusterBucketLabel(size: Int): String = when {
        size < 20 -> size.toString()
        size < 50 -> "${(size / 5) * 5}+"
        size < 100 -> "${(size / 10) * 10}+"
        size < 500 -> "${(size / 25) * 25}+"
        size < 1000 -> "${(size / 50) * 50}+"
        else -> "1k+"
    }

    private fun dp(value: Float): Float = value * density

    private fun createSpotBitmapDescriptor(
        speciesCount: Int,
        isFavorite: Boolean
    ): BitmapDescriptor {
        val bgColor = when {
            isFavorite -> colorSunsetAmber
            speciesCount >= 8 -> colorPineGreen
            else -> colorLakeTeal
        }

        val countText = if (speciesCount > 0) speciesCount.toString() else ""
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = dp(11f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }

        val textWidth = if (countText.isNotEmpty()) textPaint.measureText(countText) else 0f
        val fishW = dp(15f)
        val fishH = dp(10f)
        val padH = dp(7f)
        val gap = if (countText.isNotEmpty()) dp(4f) else 0f
        val pillW = padH * 2f + fishW + gap + textWidth
        val pillH = dp(22f)
        val pointerH = dp(6f)
        val strokeW = dp(2f)
        val shadowPad = dp(2f)

        val totalW = (pillW + strokeW * 2f + shadowPad * 2f).roundToInt()
        val totalH = (pillH + pointerH + strokeW * 2f + shadowPad * 2f).roundToInt()

        val bitmap = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val left = shadowPad + strokeW
        val top = shadowPad + strokeW
        val right = left + pillW
        val bottom = top + pillH
        val radius = pillH / 2f
        val centerX = (left + right) / 2f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }

        // White border pill + pointer
        val outerRect = RectF(left - strokeW, top - strokeW, right + strokeW, bottom + strokeW)
        canvas.drawRoundRect(outerRect, radius + strokeW, radius + strokeW, borderPaint)

        val outerPointer = Path().apply {
            moveTo(centerX - dp(6f), bottom)
            lineTo(centerX + dp(6f), bottom)
            lineTo(centerX, bottom + pointerH + strokeW * 0.5f)
            close()
        }
        canvas.drawPath(outerPointer, borderPaint)

        // Inner colored pill + pointer
        val innerRect = RectF(left, top, right, bottom)
        canvas.drawRoundRect(innerRect, radius, radius, fillPaint)

        val innerPointer = Path().apply {
            moveTo(centerX - dp(4.2f), bottom - dp(0.5f))
            lineTo(centerX + dp(4.2f), bottom - dp(0.5f))
            lineTo(centerX, bottom + pointerH - dp(1f))
            close()
        }
        canvas.drawPath(innerPointer, fillPaint)

        // Draw crisp fish silhouette
        val fishLeft = left + padH
        val fishTop = top + (pillH - fishH) / 2f
        drawFishGlyph(canvas, fishLeft, fishTop, fishW, fishH, Color.WHITE)

        // Draw species count
        if (countText.isNotEmpty()) {
            val fm = textPaint.fontMetrics
            val textY = top + (pillH - (fm.descent + fm.ascent)) / 2f
            canvas.drawText(countText, fishLeft + fishW + gap, textY, textPaint)
        }

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun createClusterBitmapDescriptor(
        clusterSize: Int,
        label: String
    ): BitmapDescriptor {
        val diameterDp = when {
            clusterSize >= 100 -> 46f
            clusterSize >= 25 -> 42f
            else -> 38f
        }
        val bgColor = when {
            clusterSize >= 100 -> colorPineGreen
            clusterSize >= 25 -> colorMidPine
            else -> colorLakeTeal
        }

        val sizePx = dp(diameterDp).roundToInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        // Soft outer halo
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(64, Color.red(bgColor), Color.green(bgColor), Color.blue(bgColor))
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, cx, haloPaint)

        // Crisp white ring
        val innerRadius = cx - dp(4f)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, innerRadius, ringPaint)

        // Inner colored circle
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, innerRadius - dp(2f), fillPaint)

        // Small fish glyph near top
        val fishW = dp(13f)
        val fishH = dp(8f)
        drawFishGlyph(canvas, cx - fishW / 2f, cy - dp(10.5f), fishW, fishH, Color.argb(235, 255, 255, 255))

        // Count text below fish
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = dp(11f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = textPaint.fontMetrics
        val textY = cy + dp(5f) - (fm.descent + fm.ascent) / 2f
        canvas.drawText(label, cx, textY, textPaint)

        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun drawFishGlyph(
        canvas: Canvas,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        color: Int
    ) {
        val midY = top + h / 2f
        val path = Path().apply {
            // Tail fin
            moveTo(left, top + h * 0.15f)
            lineTo(left + w * 0.26f, midY)
            lineTo(left, top + h * 0.85f)
            lineTo(left + w * 0.10f, midY)
            close()

            // Streamlined fish body
            moveTo(left + w * 0.20f, midY)
            cubicTo(
                left + w * 0.38f, top + h * 0.02f,
                left + w * 0.78f, top + h * 0.04f,
                left + w, midY
            )
            cubicTo(
                left + w * 0.78f, top + h * 0.96f,
                left + w * 0.38f, top + h * 0.98f,
                left + w * 0.20f, midY
            )
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)

        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = colorFishEye
            style = Paint.Style.FILL
        }
        canvas.drawCircle(left + w * 0.78f, top + h * 0.42f, h * 0.11f, eyePaint)
    }
}
