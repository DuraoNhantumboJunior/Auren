package com.duraojnr.auren.ui.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.R
import com.duraojnr.auren.ui.theme.AppColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/** Height of the floating top bar, below the status bar. */
val TopBarHeight = 56.dp

/**
 * Screen frame modelled on iOS navigation:
 *  • a floating top bar (back button and actions are glass capsules) over the content;
 *  • the screen's title lives IN the content as a large title ([largeTitle]) and
 *    reappears small, centred in the bar, once it has scrolled away ([collapsed]);
 *  • a soft scroll edge effect fades content under the bar — only while content
 *    actually sits beneath it.
 *
 * [content] receives the padding that keeps its first item clear of the bar.
 */
@Composable
fun ScreenScaffold(
    title: String,
    collapsed: Boolean,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val hazeState = remember { HazeState() }
    val reduceMotion = rememberReduceMotion()
    val collapse by animateFloatAsState(if (collapsed) 1f else 0f, label = "top-bar-collapse")
    val shown = if (reduceMotion) (if (collapsed) 1f else 0f) else collapse
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(modifier.fillMaxSize().background(AppColors.Bg)) {
        Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
            content(PaddingValues(top = statusTop + TopBarHeight))
        }

        // Efeito de borda: só quando há conteúdo a passar por baixo da barra
        Box(
            Modifier
                .fillMaxWidth()
                .height(statusTop + TopBarHeight + 24.dp)
                .graphicsLayer { alpha = shown }
                .background(Brush.verticalGradient(listOf(AppColors.Bg, AppColors.Bg.copy(alpha = 0.85f), AppColors.Bg.copy(alpha = 0f))))
        )

        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(TopBarHeight)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (onBack != null) {
                    GlassGroup(hazeState) {
                        GlassPiece(key = "back", cornerRadius = null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), tint = AppColors.TextPrimary)
                            }
                        }
                    }
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .graphicsLayer { alpha = shown },
            )
            Box(Modifier.height(48.dp), contentAlignment = Alignment.CenterEnd) {
                if (actions != null) {
                    // Ações relacionadas partilham uma só cápsula de vidro
                    GlassGroup(hazeState) {
                        GlassPiece(key = "actions", cornerRadius = null) {
                            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                        }
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }
        }
    }
}

/** The screen's title as the first item of its list — big, left-aligned, a heading for TalkBack. */
fun LazyListScope.largeTitle(title: String, subtitle: String? = null) {
    item(key = "large-title") {
        LargeTitle(title, subtitle)
    }
}

@Composable
fun LargeTitle(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Column(modifier.padding(top = 4.dp, bottom = 12.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            color = AppColors.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted)
        }
    }
}

/** True once the first item (the large title or header) has scrolled under the bar. */
@Composable
fun rememberCollapsed(state: LazyListState, threshold: Int = 48): Boolean {
    val collapsed by remember(state) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > threshold }
    }
    return collapsed
}

@Composable
fun rememberCollapsed(state: LazyGridState, threshold: Int = 48): Boolean {
    val collapsed by remember(state) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > threshold }
    }
    return collapsed
}

/** An icon action inside the top bar's glass capsule. */
@Composable
fun BarAction(icon: ImageVector, contentDescription: String, onClick: () -> Unit, tint: androidx.compose.ui.graphics.Color = AppColors.TextPrimary) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = contentDescription, tint = tint)
    }
}

/** Settings shortcut, always in the same spot of a tab's root bar. */
@Composable
fun SettingsAction(onClick: () -> Unit) {
    BarAction(Icons.Rounded.Settings, stringResource(R.string.nav_settings), onClick)
}
