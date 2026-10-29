package com.duraojnr.auren.ui.navigation

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.duraojnr.auren.ui.designsystem.rememberReduceMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** One entry on screen: which tab, how deep, which route. Depth makes repeated routes distinct. */
private data class Entry(val tab: AppTab, val depth: Int, val route: Route) {
    val key: String get() = "${tab.name}/$depth/${route.encode()}"
}

/**
 * Renders the current tab's stack with iOS-like motion:
 *  • push: the new screen slides in from the trailing edge while the old one
 *    drifts a third of the way back;
 *  • pop: the reverse;
 *  • tab switch: a quick cross-fade.
 * The Android 14+ predictive back gesture drags the top screen away and
 * reveals the previous one underneath, like the iOS edge swipe. Each
 * screen's scroll position and state survive while it's in a stack.
 */
@Composable
fun NavHost(
    navigator: Navigator,
    modifier: Modifier = Modifier,
    content: @Composable (Route) -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }
    var gestureActive by remember { mutableStateOf(false) }
    var skipNextAnimation by remember { mutableStateOf(false) }

    val stack = navigator.stack
    val top = Entry(navigator.tab, stack.lastIndex, stack.last())
    val previous = if (stack.size > 1) Entry(navigator.tab, stack.lastIndex - 1, stack[stack.lastIndex - 1]) else null

    PredictiveBackHandler(enabled = navigator.canPop) { events ->
        gestureActive = true
        try {
            events.collect { backProgress.snapTo(it.progress) }
            // Gesto concluído: termina de deslizar e retira o ecrã sem outra animação
            if (!reduceMotion) backProgress.animateTo(1f, tween(150))
            skipNextAnimation = true
            gestureActive = false
            navigator.pop()
        } catch (e: CancellationException) {
            scope.launch { backProgress.animateTo(0f); gestureActive = false }
            throw e
        } finally {
            backProgress.snapTo(0f)
        }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }

        // Durante o gesto, o ecrã anterior aparece por baixo, a regressar ao lugar
        if (gestureActive && previous != null) {
            Box(Modifier.fillMaxSize().graphicsLayer { translationX = -widthPx * 0.3f * (1f - backProgress.value) }) {
                holder.SaveableStateProvider(previous.key) { content(previous.route) }
            }
        }

        AnimatedContent(
            targetState = top,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { if (gestureActive) translationX = widthPx * backProgress.value },
            contentKey = { it.key },
            transitionSpec = {
                when {
                    reduceMotion || skipNextAnimation -> EnterTransition.None togetherWith ExitTransition.None
                    initialState.tab != targetState.tab -> fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                    targetState.depth > initialState.depth -> pushTransition()
                    else -> popTransition()
                }
            },
            label = "nav-host",
        ) { entry ->
            holder.SaveableStateProvider(entry.key) { content(entry.route) }
        }
    }

    LaunchedEffect(top.key) { skipNextAnimation = false }

    // Esquece o estado dos ecrãs que saíram da pilha (já não se pode voltar a eles)
    val knownKeys = remember { mutableMapOf<AppTab, List<String>>() }
    val liveKeys = stack.mapIndexed { i, route -> Entry(navigator.tab, i, route).key }
    LaunchedEffect(liveKeys) {
        knownKeys[navigator.tab].orEmpty().filter { it !in liveKeys }.forEach(holder::removeState)
        knownKeys[navigator.tab] = liveKeys
    }
}

private fun pushTransition(): ContentTransform =
    (slideInHorizontally(tween(320)) { it } togetherWith
        slideOutHorizontally(tween(320)) { -it / 3 } + fadeOut(tween(320), targetAlpha = 0.6f))
        .apply { targetContentZIndex = 1f }

private fun popTransition(): ContentTransform =
    (slideInHorizontally(tween(320)) { -it / 3 } + fadeIn(tween(320), initialAlpha = 0.6f) togetherWith
        slideOutHorizontally(tween(320)) { it })
        .apply { targetContentZIndex = -1f }
