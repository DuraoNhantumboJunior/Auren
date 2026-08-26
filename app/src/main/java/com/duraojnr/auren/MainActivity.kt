package com.duraojnr.auren

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.duraojnr.auren.permissions.PermissionsGate
import com.duraojnr.auren.ui.MainScaffold
import com.duraojnr.auren.ui.onboarding.OnboardingScreen
import com.duraojnr.auren.ui.splash.SplashScreen
import com.duraojnr.auren.ui.theme.AudioAppTheme

private enum class Stage { SPLASH, ONBOARDING, MAIN }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AudioAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var stage by remember { mutableStateOf(Stage.SPLASH) }
                    when (stage) {
                        Stage.SPLASH -> SplashScreen(onFinish = { stage = Stage.ONBOARDING })
                        Stage.ONBOARDING -> OnboardingScreen(onFinish = { stage = Stage.MAIN })
                        Stage.MAIN -> PermissionsGate { MainScaffold() }
                    }
                }
            }
        }
    }
}