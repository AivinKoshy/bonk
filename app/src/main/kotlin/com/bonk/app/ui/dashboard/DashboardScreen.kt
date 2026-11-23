package com.bonk.app.ui.dashboard

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bonk.app.ui.neumorphic.NeumorphicButton
import com.bonk.app.ui.neumorphic.NeumorphicCard
import com.bonk.app.ui.neumorphic.NeumorphicShapeType
import com.bonk.app.ui.neumorphic.NeumorphicStepper
import com.bonk.app.ui.neumorphic.NeumorphicSwitch
import com.bonk.app.ui.neumorphic.neumorphic
import com.bonk.app.ui.theme.BonkTheme
import com.bonk.app.ui.theme.LocalNeumorphicColors

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel(),
    onRevisitOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val intervalMinutes by viewModel.intervalMinutes.collectAsState()
    val dayStartHour by viewModel.dayStartHour.collectAsState()
    val youtubeEnabled by viewModel.youtubeEnabled.collectAsState()
    val instagramEnabled by viewModel.instagramEnabled.collectAsState()
    val weeklyUsage by viewModel.weeklyUsage.collectAsState()

    var isAccessibilityGranted by remember { mutableStateOf(false) }
    var isOverlayGranted by remember { mutableStateOf(false) }
    var isBatteryUnrestricted by remember { mutableStateOf(false) }

    // Re-check permissions when returning to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityGranted = viewModel.isAccessibilityPermissionGranted(context)
                isOverlayGranted = viewModel.isOverlayPermissionGranted(context)
                isBatteryUnrestricted = viewModel.isBatteryOptimizationIgnored(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BonkTheme(darkTheme = true) {
        val colors = LocalNeumorphicColors.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Header
                Column(modifier = Modifier.padding(top = 16.dp, start = 4.dp)) {
                    Text(
                        text = "BONK.",
                        color = colors.textPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Monochromatic Short-Form Nudge",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp
                    )
                }

                // Card 1: System Permissions
                NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "PERMISSIONS",
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        // Accessibility Permission Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Accessibility Service",
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isAccessibilityGranted) "Active & Monitoring" else "Required to detect Shorts/Reels",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (isAccessibilityGranted) {
                                StatusBadge(label = "ACTIVE")
                            } else {
                                NeumorphicButton(
                                    onClick = {
                                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                        context.startActivity(intent)
                                    },
                                    cornerRadius = 12.dp,
                                    elevation = 3.dp
                                ) {
                                    Text(
                                        text = "Enable",
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Overlay Permission Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Display Over Other Apps",
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isOverlayGranted) "Active" else "Required for fullscreen takeover",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (isOverlayGranted) {
                                StatusBadge(label = "ACTIVE")
                            } else {
                                NeumorphicButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                    },
                                    cornerRadius = 12.dp,
                                    elevation = 3.dp
                                ) {
                                    Text(
                                        text = "Grant",
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Battery Optimization Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Battery Usage",
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isBatteryUnrestricted) "Unrestricted (Safe from Doze)" else "Optimized (May be slept)",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (isBatteryUnrestricted) {
                                StatusBadge(label = "ACTIVE")
                            } else {
                                NeumorphicButton(
                                    onClick = { viewModel.requestIgnoreBatteryOptimizations(context) },
                                    cornerRadius = 12.dp,
                                    elevation = 3.dp
                                ) {
                                    Text(
                                        text = "Unrestrict",
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Sideload Restricted Setting Helper (if accessibility not granted)
                        if (!isAccessibilityGranted) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Android 13+ showing 'Restricted setting'?",
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tap 'Open App Info' -> tap ⋮ (top-right) -> 'Allow restricted settings'.",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp
                                )
                                NeumorphicButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                    },
                                    cornerRadius = 8.dp,
                                    elevation = 2.dp
                                ) {
                                    Text(
                                        text = "Open App Info",
                                        color = colors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Card 2: Continuous Session Limit
                NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(
                                text = "CONTINUOUS WATCH LIMIT",
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        }

                        NeumorphicStepper(
                            value = intervalMinutes,
                            onValueChange = { viewModel.setIntervalMinutes(it) },
                            step = 1,
                            min = 1,
                            max = 60,
                            unitLabel = "min"
                        )

                        Text(
                            text = "Triggers a fullscreen takeover and bonk sound after $intervalMinutes unbroken minutes in Reels/Shorts. Automatically resets to 0 when you leave.",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Card 3: Custom Day Start / Rollover Time
                NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            Text(
                                text = "DAY ROLLOVER TIME",
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                        }

                        val dayStepperDisplay = when (dayStartHour) {
                            0 -> "12:00 AM"
                            12 -> "12:00 PM"
                            else -> "$dayStartHour:00 AM"
                        }

                        NeumorphicStepper(
                            value = dayStartHour,
                            onValueChange = { viewModel.setDayStartHour(it) },
                            step = 1,
                            min = 0,
                            max = 12,
                            unitLabel = "",
                            displayLabel = dayStepperDisplay
                        )

                        val description = if (dayStartHour == 0) {
                            "Days roll over at 12:00 AM (Midnight). Adjust if you stay up past midnight."
                        } else {
                            "Usage between 12:00 AM and $dayStepperDisplay counts toward the previous day's chart."
                        }

                        Text(
                            text = description,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Card 4: Platform Monitoring
                NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "MONITORED PLATFORMS",
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Instagram Reels",
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Ignores regular feed, stories & DMs",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            NeumorphicSwitch(
                                checked = instagramEnabled,
                                onCheckedChange = { viewModel.setInstagramEnabled(it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "YouTube Shorts",
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Ignores normal videos & search",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            NeumorphicSwitch(
                                checked = youtubeEnabled,
                                onCheckedChange = { viewModel.setYouTubeEnabled(it) }
                            )
                        }
                    }
                }

                // Card 4: 7-Day Weekly Usage (Replaces Testing thingy)
                WeeklyUsageCard(weeklyUsage = weeklyUsage)

                // Revisit Onboarding Button
                NeumorphicButton(
                    onClick = onRevisitOnboarding,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    elevation = 2.dp
                ) {
                    Text(
                        text = "Revisit Onboarding Guide",
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StatusBadge(label: String) {
    val colors = LocalNeumorphicColors.current

    Box(
        modifier = Modifier
            .neumorphic(
                lightShadowColor = colors.lightShadow,
                darkShadowColor = colors.darkShadow,
                surfaceColor = colors.surface,
                cornerRadius = 10.dp,
                elevation = 2.dp,
                shapeType = NeumorphicShapeType.PRESSED
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
    }
}
