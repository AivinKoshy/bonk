package com.bonk.app.ui.neumorphic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bonk.app.ui.theme.LocalNeumorphicColors

@Composable
fun NeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 6.dp,
    shapeType: NeumorphicShapeType = NeumorphicShapeType.FLAT,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalNeumorphicColors.current

    Box(
        modifier = modifier
            .neumorphic(
                lightShadowColor = colors.lightShadow,
                darkShadowColor = colors.darkShadow,
                surfaceColor = colors.surface,
                cornerRadius = cornerRadius,
                elevation = elevation,
                shapeType = shapeType
            )
            .padding(16.dp),
        content = content
    )
}

@Composable
fun NeumorphicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 5.dp,
    enabled: Boolean = true,
    contentColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalNeumorphicColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val shapeType = if (isPressed) NeumorphicShapeType.PRESSED else NeumorphicShapeType.FLAT
    val effectiveElevation = if (isPressed) 2.dp else elevation

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .neumorphic(
                lightShadowColor = colors.lightShadow,
                darkShadowColor = colors.darkShadow,
                surfaceColor = colors.surface,
                cornerRadius = cornerRadius,
                elevation = effectiveElevation,
                shapeType = shapeType
            )
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun NeumorphicIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    elevation: Dp = 4.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalNeumorphicColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val shapeType = if (isPressed) NeumorphicShapeType.PRESSED else NeumorphicShapeType.FLAT

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .neumorphic(
                lightShadowColor = colors.lightShadow,
                darkShadowColor = colors.darkShadow,
                surfaceColor = colors.surface,
                cornerRadius = cornerRadius,
                elevation = if (isPressed) 1.dp else elevation,
                shapeType = shapeType
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Generic alarm-style snoozer stepper UI: "[-]  X mins  [+]"
 */
@Composable
fun NeumorphicStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
    min: Int = 1,
    max: Int = 60,
    unitLabel: String = "min",
    displayLabel: String? = null
) {
    val colors = LocalNeumorphicColors.current

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Decrement Button [-]
        NeumorphicIconButton(
            onClick = {
                val next = (value - step).coerceAtLeast(min)
                onValueChange(next)
            },
            size = 46.dp,
            cornerRadius = 14.dp
        ) {
            Text(
                text = "−",
                color = colors.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Center Recessed Display
        Box(
            modifier = Modifier
                .width(140.dp)
                .height(46.dp)
                .neumorphic(
                    lightShadowColor = colors.lightShadow,
                    darkShadowColor = colors.darkShadow,
                    surfaceColor = colors.surface,
                    cornerRadius = 14.dp,
                    elevation = 3.dp,
                    shapeType = NeumorphicShapeType.PRESSED
                ),
            contentAlignment = Alignment.Center
        ) {
            val textToDisplay = displayLabel ?: run {
                val pluralSuffix = if (value > 1 && unitLabel.isNotEmpty()) "s" else ""
                "$value $unitLabel$pluralSuffix".trim()
            }
            Text(
                text = textToDisplay,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Increment Button [+]
        NeumorphicIconButton(
            onClick = {
                val next = (value + step).coerceAtMost(max)
                onValueChange(next)
            },
            size = 46.dp,
            cornerRadius = 14.dp
        ) {
            Text(
                text = "+",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * High-contrast, tactile monochromatic toggle switch
 */
@Composable
fun NeumorphicSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNeumorphicColors.current
    val trackWidth = 56.dp
    val trackHeight = 32.dp
    val thumbSize = 24.dp

    // High-contrast monochromatic states:
    // When ON: Active deep-slate track (#272D37) with pure bright white thumb (#FFFFFF)
    // When OFF: Dark recessed track (#111215) with distinct visible slate thumb (#64748B)
    val activeTrackColor = Color(0xFF272D37)
    val inactiveTrackColor = Color(0xFF111215)
    val activeThumbColor = Color(0xFFFFFFFF)
    val inactiveThumbColor = Color(0xFF64748B)

    Box(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .neumorphic(
                lightShadowColor = if (checked) Color(0xFF333B48) else colors.lightShadow,
                darkShadowColor = colors.darkShadow,
                surfaceColor = if (checked) activeTrackColor else inactiveTrackColor,
                cornerRadius = 16.dp,
                elevation = 3.dp,
                shapeType = NeumorphicShapeType.PRESSED
            )
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        // High-contrast tactile thumb
        Box(
            modifier = Modifier
                .size(thumbSize)
                .neumorphic(
                    lightShadowColor = if (checked) Color(0xFFFFFFFF) else Color(0xFF7E8B9B),
                    darkShadowColor = Color(0xFF000000),
                    surfaceColor = if (checked) activeThumbColor else inactiveThumbColor,
                    cornerRadius = 12.dp,
                    elevation = 3.dp,
                    shapeType = NeumorphicShapeType.FLAT
                )
        )
    }
}
