package com.duraojnr.auren

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.duraojnr.auren.permissions.PermissionsGate
import com.duraojnr.auren.playback.PlaybackService
import com.duraojnr.auren.ui.AppShell
import com.duraojnr.auren.feature.discover.VideoPlaybackState
import com.duraojnr.auren.feature.onboarding.OnboardingScreen
import com.duraojnr.auren.feature.splash.SplashScreen
import com.duraojnr.auren.ui.theme.AudioAppTheme

private enum class Stage { SPLASH, ONBOARDING, MAIN }

private const val PREFS_NAME = "auren_prefs"
private const val KEY_ONBOARDING_DONE = "onboarding_done"

class MainActivity : ComponentActivity() {

    // Held at Activity level (not inside setContent) so onNewIntent can flip it
    // even while the Composable tree is already running.
    private val expandNowPlaying = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)

        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

        // Android 12+: entra em PiP automaticamente ao sair da app enquanto há um vídeo a tocar
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            lifecycleScope.launch {
                snapshotFlow { VideoPlaybackState.isActive.value }.collect { active ->
                    setPictureInPictureParams(pipParams(autoEnter = active))
                }
            }
        }

        setContent {
            AudioAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    // Splash e onboarding só no primeiro arranque
                    var stage by rememberSaveable {
                        mutableStateOf(if (prefs.getBoolean(KEY_ONBOARDING_DONE, false)) Stage.MAIN else Stage.SPLASH)
                    }
                    when (stage) {
                        Stage.SPLASH -> SplashScreen(onFinish = { stage = Stage.ONBOARDING })
                        Stage.ONBOARDING -> OnboardingScreen(onFinish = {
                            prefs.edit { putBoolean(KEY_ONBOARDING_DONE, true) }
                            stage = Stage.MAIN
                        })
                        Stage.MAIN -> PermissionsGate {
                            AppShell(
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
     * On Android 12+ auto-enter (see [pipParams]) handles this instead,
     * with a smoother system animation.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && VideoPlaybackState.isActive.value) {
            enterPictureInPictureMode(pipParams(autoEnter = false))
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        VideoPlaybackState.isInPip.value = isInPictureInPictureMode
    }

    private fun pipParams(autoEnter: Boolean): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setAutoEnterEnabled(autoEnter) }
            .build()
}