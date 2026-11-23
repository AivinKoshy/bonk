package com.bonk.app.ui.onboarding

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.bonk.app.ui.dashboard.DashboardViewModel
import com.bonk.app.ui.neumorphic.NeumorphicButton
import com.bonk.app.ui.neumorphic.NeumorphicCard
import com.bonk.app.ui.neumorphic.NeumorphicShapeType
import com.bonk.app.ui.neumorphic.neumorphic
import com.bonk.app.ui.theme.BonkTheme
import com.bonk.app.ui.theme.LocalNeumorphicColors

@Composable
fun OnboardingScreen(
    viewModel: DashboardViewModel = viewModel(),
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentStep by remember { mutableIntStateOf(0) }
    var isAccessibilityGranted by remember { mutableStateOf(false) }
    var isOverlayGranted by remember { mutableStateOf(false) }
    var isBatteryUnrestricted by remember { mutableStateOf(false) }

    // Re-check permissions dynamically when returning from system settings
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Top Brand & Step Indicator (Clean 2-Step Flow)
                Column(modifier = Modifier.padding(top = 16.dp, start = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BONK.",
                            color = colors.textPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 2.sp
                        )
                        StepIndicator(currentStep = currentStep, totalSteps = 2)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (currentStep) {
                            0 -> "Welcome & How It Works"
                            else -> "System Permissions"
                        },
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        letterSpacing = 1.sp
                    )
                }

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "OnboardingContent"
                ) { step ->
                    when (step) {
                        0 -> StepWelcome(
                            onNext = { currentStep = 1 }
                        )
                        else -> StepPermissions(
                            isAccessibilityGranted = isAccessibilityGranted,
                            isOverlayGranted = isOverlayGranted,
                            isBatteryUnrestricted = isBatteryUnrestricted,
                            onGrantOverlay = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            },
                            onEnableAccessibility = {
                                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                context.startActivity(intent)
                            },
                            onRequestBattery = {
                                viewModel.requestIgnoreBatteryOptimizations(context)
                            },
                            onOpenAppInfo = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            },
                            onBack = { currentStep = 0 },
                            onFinish = onFinish
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StepIndicator(currentStep: Int, totalSteps: Int) {
    val colors = LocalNeumorphicColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until totalSteps) {
            Box(
                modifier = Modifier
                    .width(if (i == currentStep) 28.dp else 12.dp)
                    .height(6.dp)
                    .neumorphic(
                        lightShadowColor = colors.lightShadow,
                        darkShadowColor = colors.darkShadow,
                        surfaceColor = colors.surface,
                        cornerRadius = 3.dp,
                        elevation = 1.dp,
                        shapeType = if (i == currentStep) NeumorphicShapeType.FLAT else NeumorphicShapeType.PRESSED
                    )
                    .background(if (i == currentStep) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
private fun StepWelcome(onNext: () -> Unit) {
    val colors = LocalNeumorphicColors.current

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "BREAK THE DOPAMINE LOOP",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    text = "Short-form video feeds are engineered for infinite scroll. Bonk interrupts the hypnosis so you can regain control of your attention.",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )

                FeatureItem(
                    title = "Live Floating Pill (⏱ mm:ss)",
                    desc = "A draggable, edge-snapping stopwatch appears automatically whenever you scroll Instagram Reels or YouTube Shorts."
                )

                FeatureItem(
                    title = "Strictly Continuous",
                    desc = "Only unbroken watch time is tracked. Leaving the video, opening a chat, or switching apps resets the timer to 0."
                )

                FeatureItem(
                    title = "The Monochromatic Takeover",
                    desc = "When you hit your target limit, Bonk covers the feed with a fullscreen takeover and a physical bonk sound."
                )

                FeatureItem(
                    title = "100% Private & On-Device",
                    desc = "Zero ads, zero telemetry, no user accounts. Everything is processed purely locally on your phone."
                )
            }
        }

        NeumorphicButton(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            elevation = 4.dp
        ) {
            Text(
                text = "Get Started ->",
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun StepPermissions(
    isAccessibilityGranted: Boolean,
    isOverlayGranted: Boolean,
    isBatteryUnrestricted: Boolean,
    onGrantOverlay: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onRequestBattery: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onBack: () -> Unit,
    onFinish: () -> Unit
) {
    val colors = LocalNeumorphicColors.current

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Overlay Permission Card
        NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "1. DISPLAY OVER APPS",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    StatusBadge(label = if (isOverlayGranted) "ACTIVE" else "REQUIRED")
                }

                Text(
                    text = "Allows Bonk to display the live draggable timer badge and the fullscreen takeover overlay over Reels and Shorts.",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                if (!isOverlayGranted) {
                    NeumorphicButton(
                        onClick = onGrantOverlay,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 10.dp,
                        elevation = 3.dp
                    ) {
                        Text(
                            text = "Grant Overlay Permission",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Accessibility Service Card
        NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "2. ACCESSIBILITY SERVICE",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    StatusBadge(label = if (isAccessibilityGranted) "ACTIVE" else "REQUIRED")
                }

                Text(
                    text = "Detects when you are actively inside Reels or Shorts players so the timer can run. DMs, chats, and home feeds are strictly ignored.",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                if (!isAccessibilityGranted) {
                    NeumorphicButton(
                        onClick = onEnableAccessibility,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 10.dp,
                        elevation = 3.dp
                    ) {
                        Text(
                            text = "Enable Accessibility Service",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Battery Unrestricted Card
        NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. UNRESTRICTED BATTERY",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    StatusBadge(label = if (isBatteryUnrestricted) "ACTIVE" else "RECOMMENDED")
                }

                Text(
                    text = "Prevents Android from putting Bonk's background detection to sleep during idle periods or Doze mode.",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                if (!isBatteryUnrestricted) {
                    NeumorphicButton(
                        onClick = onRequestBattery,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 10.dp,
                        elevation = 3.dp
                    ) {
                        Text(
                            text = "Allow Unrestricted Battery",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Android 13+ Sideload Restricted Setting Helper Card
        NeumorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ANDROID 13+ / 14 / 15 NOTICE",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                Text(
                    text = "If Android shows 'Restricted setting: For your security, this setting is currently unavailable':",
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "1. Tap 'Open App Info' below\n2. Tap the ⋮ (three dots) in top-right\n3. Select 'Allow restricted settings'\n4. Return here and tap 'Enable Accessibility Service'",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = FontFamily.Monospace
                )

                NeumorphicButton(
                    onClick = onOpenAppInfo,
                    cornerRadius = 10.dp,
                    elevation = 2.dp
                ) {
                    Text(
                        text = "Open App Info (If Restricted)",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Navigation Row: Leads directly to Dashboard
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeumorphicButton(
                onClick = onBack,
                modifier = Modifier.weight(1f),
                cornerRadius = 12.dp,
                elevation = 2.dp
            ) {
                Text(
                    text = "<- Back",
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            NeumorphicButton(
                onClick = onFinish,
                modifier = Modifier.weight(1.8f),
                cornerRadius = 12.dp,
                elevation = 4.dp
            ) {
                Text(
                    text = "Enter Dashboard ->",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun FeatureItem(title: String, desc: String) {
    val colors = LocalNeumorphicColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = desc,
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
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
