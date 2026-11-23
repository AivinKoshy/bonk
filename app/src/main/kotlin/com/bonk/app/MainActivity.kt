package com.bonk.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.bonk.app.ui.dashboard.DashboardScreen
import com.bonk.app.ui.dashboard.DashboardViewModel
import com.bonk.app.ui.onboarding.OnboardingScreen
import com.bonk.app.ui.theme.BonkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BonkTheme(darkTheme = true) {
                val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()

                if (onboardingCompleted == false) {
                    OnboardingScreen(
                        viewModel = viewModel,
                        onFinish = {
                            viewModel.setOnboardingCompleted(true)
                        }
                    )
                } else if (onboardingCompleted == true) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onRevisitOnboarding = {
                            viewModel.setOnboardingCompleted(false)
                        }
                    )
                }
            }
        }
    }
}
