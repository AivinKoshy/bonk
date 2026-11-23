package com.bonk.app.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bonk.app.detector.DetectedPlatform
import com.bonk.app.ui.neumorphic.NeumorphicButton
import com.bonk.app.ui.neumorphic.NeumorphicCard
import com.bonk.app.ui.neumorphic.NeumorphicStepper
import com.bonk.app.ui.theme.BonkTheme
import com.bonk.app.ui.theme.LocalNeumorphicColors

@Composable
fun TakeoverScreen(
    platform: DetectedPlatform,
    elapsedMinutes: Int,
    initialSnoozeMinutes: Int = 5,
    onSnooze: (Int) -> Unit,
    onExitApp: () -> Unit
) {
    var snoozeMinutes by remember { mutableIntStateOf(initialSnoozeMinutes) }

    BonkTheme(darkTheme = true) {
        val colors = LocalNeumorphicColors.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface.copy(alpha = 0.96f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            NeumorphicCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                elevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Header Badge
                    Text(
                        text = "BONK.",
                        color = colors.textPrimary,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Continuous Scroll Limit Reached",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Context description
                    Text(
                        text = "You've been scrolling ${platform.displayName} continuously for $elapsedMinutes minutes.",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Snooze interval stepper
                    Text(
                        text = "ALERT NEXT IN",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    NeumorphicStepper(
                        value = snoozeMinutes,
                        onValueChange = { snoozeMinutes = it },
                        step = 1,
                        min = 1,
                        max = 30,
                        unitLabel = "min"
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Snooze Button
                    NeumorphicButton(
                        onClick = { onSnooze(snoozeMinutes) },
                        modifier = Modifier.fillMaxWidth(0.9f),
                        cornerRadius = 16.dp,
                        elevation = 5.dp
                    ) {
                        Text(
                            text = "Snooze (+${snoozeMinutes}m)",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Primary Action: Exit App (Sends to Home)
                    NeumorphicButton(
                        onClick = onExitApp,
                        modifier = Modifier.fillMaxWidth(0.9f),
                        cornerRadius = 16.dp,
                        elevation = 6.dp
                    ) {
                        Text(
                            text = "Exit App (Home)",
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}
