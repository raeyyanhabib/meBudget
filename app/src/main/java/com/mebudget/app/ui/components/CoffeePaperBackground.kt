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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
 * Cached via [drawWithCache] so stains are built once per viewport size
 * with zero per-frame allocations and zero image asset bloat.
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
                val w = size.width
                val h = size.height
                val ref = min(w, h)

                // Three organic dried coffee stains placed softly near margins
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

                // Tiny dried coffee droplets scattered softly near edges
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

                // Subtle papery grain flecks (deterministic pseudo-random positions)
                val fibers = List(38) { idx ->
                    val fx = ((idx * 97 + 31) % 100) / 100f * w
                    val fy = ((idx * 53 + 17) % 100) / 100f * h
                    val len = ref * (0.012f + (idx % 4) * 0.005f)
                    val angle = ((idx * 37) % 180).toFloat()
                    Triple(Offset(fx, fy), len, angle)
                }

                onDrawBehind {
                    drawRect(color = baseColor)

                    // 1. Soft dried coffee interior washes
                    drawPath(path = topRightOuter, brush = topRightWash)
                    drawPath(path = midLeftOuter, brush = midLeftWash)
                    drawPath(path = bottomRightOuter, brush = bottomRightWash)

                    // 2. Capillary-dried perimeter coffee rings (sketchy double trace)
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

                    // 3. Dried coffee droplets
                    droplets.forEach { (center, radius, alpha) ->
                        drawCircle(
                            color = ringColor.copy(alpha = if (isDark) alpha * 1.15f else alpha),
                            radius = radius,
                            center = center
                        )
                    }

                    // 4. Ultra-faint sketchy paper fibers
                    val fiberAlpha = if (isDark) 0.032f else 0.026f
                    fibers.forEach { (origin, len, angle) ->
                        rotate(degrees = angle, pivot = origin) {
                            drawLine(
                                color = fiberColor.copy(alpha = fiberAlpha),
                                start = origin,
                                end = Offset(origin.x + len, origin.y),
                                strokeWidth = 1f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
    ) {
        content()
    }
}

/**
 * Generates a smooth, irregular closed loop mimicking a naturally dried coffee spill ring.
 */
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
