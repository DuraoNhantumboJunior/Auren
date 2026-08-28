package com.duraojnr.auren

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.duraojnr.auren.permissions.PermissionsGate
import com.duraojnr.auren.playback.PlaybackService
import com.duraojnr.auren.ui.MainScaffold
import com.duraojnr.auren.ui.discover.VideoPlaybackState
import com.duraojnr.auren.ui.onboarding.OnboardingScreen
import com.duraojnr.auren.ui.splash.SplashScreen
import com.duraojnr.auren.ui.theme.AudioAppTheme

private enum class Stage { SPLASH, ONBOARDING, MAIN }

class MainActivity : ComponentActivity() {

    // Held at Activity level (not inside setContent) so onNewIntent can flip it
    // even while the Composable tree is already running.
    private val expandNowPlaying = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)

        setContent {
            AudioAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var stage by remember { mutableStateOf(Stage.SPLASH) }
                    when (stage) {
                        Stage.SPLASH -> SplashScreen(onFinish = { stage = Stage.ONBOARDING })
                        Stage.ONBOARDING -> OnboardingScreen(onFinish = { stage = Stage.MAIN })
                        Stage.MAIN -> PermissionsGate {
                            MainScaffold(
                                startWithNowPlaying = expandNowPlaying.value,
                                onNowPlayingConsumed = { expandNowPlaying.value = false },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == PlaybackService.ACTION_OPEN_NOW_PLAYING) {
            expandNowPlaying.value = true
        }
    }

    /**
     * Called right before the app goes to the background (user pressed
     * home/switched app/etc). If a YouTube video is loaded, this is what
     * lets it keep playing VISIBLY in a small floating window instead of
     * pausing or (worse) continuing hidden — which YouTube's ToS forbid.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (VideoPlaybackState.isActive.value) {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build(),
            )
        }
    }
}