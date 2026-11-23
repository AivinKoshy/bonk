package com.bonk.app.ui.neumorphic

import android.graphics.BlurMaskFilter
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class NeumorphicShapeType {
    FLAT,
    CONVEX,
    PRESSED
}

fun Modifier.neumorphic(
    lightShadowColor: Color,
    darkShadowColor: Color,
    surfaceColor: Color,
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 6.dp,
    shapeType: NeumorphicShapeType = NeumorphicShapeType.FLAT
): Modifier = this.drawBehind {
    val cornerRadiusPx = cornerRadius.toPx()
    val elevationPx = elevation.toPx()
    val blurRadius = (elevationPx * 1.5f).coerceAtLeast(1f)

    if (shapeType == NeumorphicShapeType.PRESSED) {
        // Pressed / Inset effect: slightly recessed surface with subtle inset border
        val recessedColor = if (surfaceColor.luminance() > 0.5f) {
            surfaceColor.copy(
                red = (surfaceColor.red * 0.94f).coerceAtLeast(0f),
                green = (surfaceColor.green * 0.94f).coerceAtLeast(0f),
                blue = (surfaceColor.blue * 0.94f).coerceAtLeast(0f)
            )
        } else {
            surfaceColor.copy(
                red = (surfaceColor.red * 0.85f).coerceAtLeast(0f),
                green = (surfaceColor.green * 0.85f).coerceAtLeast(0f),
                blue = (surfaceColor.blue * 0.85f).coerceAtLeast(0f)
            )
        }

        drawRoundRect(
            color = recessedColor,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            size = size
        )

        // Inset shadow outline
        drawRoundRect(
            color = darkShadowColor.copy(alpha = 0.45f),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            size = size,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
    } else {
        // Elevated state: Top-left light highlight & bottom-right ambient shadow
        drawIntoCanvas { canvas ->
            // 1. Dark Shadow (Bottom-Right)
            val darkPaint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = darkShadowColor.toArgb()
                maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(
                elevationPx,
                elevationPx,
                size.width + elevationPx,
                size.height + elevationPx,
                cornerRadiusPx,
                cornerRadiusPx,
                darkPaint
            )

            // 2. Light Shadow (Top-Left)
            val lightPaint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = lightShadowColor.toArgb()
                maskFilter = BlurMaskFilter(blurRadius, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(
                -elevationPx * 0.75f,
                -elevationPx * 0.75f,
                size.width - elevationPx * 0.75f,
                size.height - elevationPx * 0.75f,
                cornerRadiusPx,
                cornerRadiusPx,
                lightPaint
            )
        }

        // 3. Draw base surface
        drawRoundRect(
            color = surfaceColor,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            size = size
        )

        // 4. Subtle top-left specular bevel
        drawRoundRect(
            color = lightShadowColor.copy(alpha = 0.25f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(size.width - 1f, size.height - 1f),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
        )
    }
}

private fun Color.luminance(): Float {
    return (0.299f * red + 0.587f * green + 0.114f * blue)
}
