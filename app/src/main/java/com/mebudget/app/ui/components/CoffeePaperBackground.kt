package com.mebudget.app.ui.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntSize
import com.mebudget.app.ui.theme.CoffeeStainFiberLight
import com.mebudget.app.ui.theme.CoffeeStainRingDark
import com.mebudget.app.ui.theme.CoffeeStainRingLight
import com.mebudget.app.ui.theme.CoffeeStainWashDark
import com.mebudget.app.ui.theme.CoffeeStainWashLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Procedural off-white coffee-stained paper background.
 * Rasterizes all washes, stain rings, droplets, and fibers once into an offscreen
 * [ImageBitmap] per (viewport size, theme) so every frame is a single GPU blit.
 */
@Composable
fun CoffeePaperBackground(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable BoxScope.() -> Unit
) {
    val baseColor = MaterialTheme.colorScheme.background
    val washColor = if (isDark) CoffeeStainWashDark else CoffeeStainWashLight
    val ringColor = if (isDark) CoffeeStainRingDark else CoffeeStainRingLight
    val fiberColor = if (isDark) CoffeeStainRingDark else CoffeeStainFiberLight

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val widthPx = size.width.toInt()
                val heightPx = size.height.toInt()
                if (widthPx <= 0 || heightPx <= 0) {
                    return@drawWithCache onDrawBehind {
                        drawRect(color = baseColor)
                    }
                }

                val bitmap = ImageBitmap(
                    width = widthPx,
                    height = heightPx,
                    config = ImageBitmapConfig.Argb8888
                )
                val canvas = Canvas(bitmap)
                val drawScope = CanvasDrawScope()

                val w = size.width
                val h = size.height
                val ref = min(w, h)

                val topRightCenter = Offset(w * 0.90f, h * 0.11f)
                val topRightRadius = ref * 0.34f
                val topRightOuter = buildOrganicLoop(topRightCenter, topRightRadius, phase = 0.4f, wobble = 0.11f)
                val topRightInner = buildOrganicLoop(
                    Offset(topRightCenter.x - ref * 0.01f, topRightCenter.y + ref * 0.008f),
                    topRightRadius * 0.94f,
                    phase = 1.6f,
                    wobble = 0.08f
                )
                val topRightWash = Brush.radialGradient(
                    colors = listOf(
                        washColor.copy(alpha = if (isDark) 0.055f else 0.042f),
                        washColor.copy(alpha = if (isDark) 0.08f else 0.06f),
                        Color.Transparent
                    ),
                    center = topRightCenter,
                    radius = topRightRadius * 1.18f
                )

                val midLeftCenter = Offset(w * 0.06f, h * 0.46f)
                val midLeftRadius = ref * 0.25f
                val midLeftOuter = buildOrganicLoop(midLeftCenter, midLeftRadius, phase = 2.1f, wobble = 0.10f)
                val midLeftInner = buildOrganicLoop(
                    Offset(midLeftCenter.x + ref * 0.007f, midLeftCenter.y - ref * 0.005f),
                    midLeftRadius * 0.91f,
                    phase = 3.2f,
                    wobble = 0.07f
                )
                val midLeftWash = Brush.radialGradient(
                    colors = listOf(
                        washColor.copy(alpha = if (isDark) 0.045f else 0.032f),
                        washColor.copy(alpha = if (isDark) 0.065f else 0.05f),
                        Color.Transparent
                    ),
                    center = midLeftCenter,
                    radius = midLeftRadius * 1.15f
                )

                val bottomRightCenter = Offset(w * 0.82f, h * 0.81f)
                val bottomRightRadius = ref * 0.30f
                val bottomRightOuter = buildOrganicLoop(bottomRightCenter, bottomRightRadius, phase = 4.4f, wobble = 0.12f)
                val bottomRightWash = Brush.radialGradient(
                    colors = listOf(
                        washColor.copy(alpha = if (isDark) 0.05f else 0.038f),
                        washColor.copy(alpha = if (isDark) 0.075f else 0.055f),
                        Color.Transparent
                    ),
                    center = bottomRightCenter,
                    radius = bottomRightRadius * 1.2f
                )

                val droplets = listOf(
                    Triple(Offset(w * 0.72f, h * 0.22f), ref * 0.011f, 0.075f),
                    Triple(Offset(w * 0.68f, h * 0.245f), ref * 0.006f, 0.065f),
                    Triple(Offset(w * 0.76f, h * 0.26f), ref * 0.008f, 0.055f),
                    Triple(Offset(w * 0.21f, h * 0.56f), ref * 0.009f, 0.065f),
                    Triple(Offset(w * 0.16f, h * 0.60f), ref * 0.005f, 0.055f),
                    Triple(Offset(w * 0.58f, h * 0.78f), ref * 0.007f, 0.055f),
                    Triple(Offset(w * 0.14f, h * 0.14f), ref * 0.006f, 0.05f),
                    Triple(Offset(w * 0.88f, h * 0.59f), ref * 0.008f, 0.055f)
                )

                val fiberAlpha = if (isDark) 0.032f else 0.026f
                val fiberPaintColor = fiberColor.copy(alpha = fiberAlpha)

                drawScope.draw(
                    density = this,
                    layoutDirection = layoutDirection,
                    canvas = canvas,
                    size = size
                ) {
                    drawRect(color = baseColor)

                    drawPath(path = topRightOuter, brush = topRightWash)
                    drawPath(path = midLeftOuter, brush = midLeftWash)
                    drawPath(path = bottomRightOuter, brush = bottomRightWash)

                    drawPath(
                        path = topRightOuter,
                        color = ringColor.copy(alpha = if (isDark) 0.11f else 0.09f),
                        style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = topRightInner,
                        color = ringColor.copy(alpha = if (isDark) 0.06f else 0.048f),
                        style = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = midLeftOuter,
                        color = ringColor.copy(alpha = if (isDark) 0.095f else 0.075f),
                        style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = midLeftInner,
                        color = ringColor.copy(alpha = if (isDark) 0.05f else 0.04f),
                        style = Stroke(width = 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = bottomRightOuter,
                        color = ringColor.copy(alpha = if (isDark) 0.09f else 0.075f),
                        style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    for ((center, radius, alpha) in droplets) {
                        drawCircle(
                            color = ringColor.copy(alpha = if (isDark) alpha * 1.15f else alpha),
                            radius = radius,
                            center = center
                        )
                    }

                    for (idx in 0 until 38) {
                        val fx = ((idx * 97 + 31) % 100) / 100f * w
                        val fy = ((idx * 53 + 17) % 100) / 100f * h
                        val len = ref * (0.012f + (idx % 4) * 0.005f)
                        val angle = ((idx * 37) % 180).toFloat()
                        val origin = Offset(fx, fy)
                        rotate(degrees = angle, pivot = origin) {
                            drawLine(
                                color = fiberPaintColor,
                                start = origin,
                                end = Offset(fx + len, fy),
                                strokeWidth = 1f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                val dstSize = IntSize(widthPx, heightPx)
                onDrawBehind {
                    drawImage(image = bitmap, dstSize = dstSize)
                }
            }
    ) {
        content()
    }
}

private fun buildOrganicLoop(
    center: Offset,
    radius: Float,
    phase: Float,
    wobble: Float,
    segments: Int = 20
): Path {
    val points = List(segments) { i ->
        val angle = (2.0 * PI * i / segments).toFloat()
        val harmonic = 1f +
            wobble * sin(angle * 3f + phase) +
            (wobble * 0.45f) * cos(angle * 5f - phase * 1.3f)
        Offset(
            x = center.x + cos(angle) * radius * harmonic,
            y = center.y + sin(angle) * radius * harmonic
        )
    }

    return Path().apply {
        val firstMid = midpoint(points.last(), points.first())
        moveTo(firstMid.x, firstMid.y)
        for (i in points.indices) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            val mid = midpoint(current, next)
            quadraticTo(current.x, current.y, mid.x, mid.y)
        }
        close()
    }
}

private fun midpoint(a: Offset, b: Offset): Offset =
    Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
