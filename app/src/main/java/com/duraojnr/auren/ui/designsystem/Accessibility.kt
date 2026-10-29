package com.duraojnr.auren.ui.designsystem

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * True when the user turned animations off (Developer options / Accessibility
 * → "Remove animations"). Decorative motion — press scaling, pulsing
 * waveforms, expand transitions — should then be skipped.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/**
 * True when the user asked for more contrast (Android 14+ "Contrast" setting).
 * Translucent chrome should then become more opaque with a stronger edge.
 */
@Composable
fun rememberHighContrast(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            (context.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager).contrast > 0f
    }
}
