package com.duraojnr.auren.ui.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.R
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One action on a list item. The same list feeds the long-press context menu
 * and the swipe actions, so both always offer the same things.
 */
data class RowAction(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    /** Shown as a swipe action (in addition to the context menu). */
    val swipe: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Tap to open, long-press for a context menu that springs from the item
 * itself (which lifts slightly while the menu is open). Destructive actions
 * sit last, in red, after a separator.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContextMenuArea(
    actions: List<RowAction>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role? = null,
    content: @Composable () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberReduceMotion()
    val lift by animateFloatAsState(if (open && !reduceMotion) 1.03f else 1f, label = "context-lift")
    val moreLabel = stringResource(R.string.more_options)

    Box(modifier) {
        Box(
            Modifier
                .graphicsLayer { scaleX = lift; scaleY = lift }
                .combinedClickable(
                    role = role,
                    onClick = onClick,
                    onLongClickLabel = if (actions.isEmpty()) null else moreLabel,
                    onLongClick = if (actions.isEmpty()) null else {
                        {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            open = true
                        }
                    },
                )
        ) { content() }

        if (actions.isNotEmpty()) {
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                shape = MaterialTheme.shapes.large,
                containerColor = AppColors.Surface,
            ) {
                val (regular, destructive) = actions.partition { !it.destructive }
                regular.forEach { MenuActionItem(it) { open = false } }
                if (destructive.isNotEmpty()) {
                    if (regular.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 4.dp), color = AppColors.Line)
                    destructive.forEach { MenuActionItem(it) { open = false } }
                }
            }
        }
    }
}

@Composable
private fun MenuActionItem(action: RowAction, close: () -> Unit) {
    val color = if (action.destructive) MaterialTheme.colorScheme.error else AppColors.TextPrimary
    DropdownMenuItem(
        text = { Text(action.label, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(action.icon, contentDescription = null) },
        colors = MenuDefaults.itemColors(textColor = color, leadingIconColor = if (action.destructive) color else AppColors.Muted),
        onClick = { close(); action.onClick() },
    )
}

private val SwipeActionWidth = 80.dp

/**
 * Swipe left to reveal [actions] behind the item (iOS trailing swipe actions);
 * a long swipe runs the last one. The actions are also exposed to TalkBack
 * as custom accessibility actions, since a swipe isn't discoverable.
 */
@Composable
fun SwipeActionsBox(
    actions: List<RowAction>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val swipeActions = actions.filter { it.swipe }
    if (swipeActions.isEmpty()) {
        Box(modifier) { content() }
        return
    }
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var widthPx by remember { mutableIntStateOf(0) }
    val revealPx = with(LocalDensity.current) { (SwipeActionWidth * swipeActions.size).toPx() }

    fun close() = scope.launch { offset.animateTo(0f) }

    Box(
        modifier
            .onSizeChanged { widthPx = it.width }
            .clip(MaterialTheme.shapes.medium)
            .semantics {
                customActions = swipeActions.map { action ->
                    CustomAccessibilityAction(action.label) { action.onClick(); true }
                }
            }
    ) {
        Row(Modifier.matchParentSize(), horizontalArrangement = Arrangement.End) {
            swipeActions.forEach { action ->
                Column(
                    Modifier
                        .width(SwipeActionWidth)
                        .fillMaxHeight()
                        .background(if (action.destructive) MaterialTheme.colorScheme.error else AppColors.SurfaceElevated)
                        .clickable { close(); action.onClick() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val tint = if (action.destructive) MaterialTheme.colorScheme.onError else AppColors.TextPrimary
                    Icon(action.icon, contentDescription = null, tint = tint)
                    Text(action.label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { offset.snapTo((offset.value + delta).coerceIn(-widthPx.toFloat(), 0f)) }
                    },
                    onDragStopped = { velocity ->
                        val travelled = -offset.value
                        when {
                            widthPx > 0 && travelled > widthPx * 0.6f -> {
                                offset.animateTo(-widthPx.toFloat())
                                swipeActions.last().onClick()
                                offset.snapTo(0f)
                            }
                            travelled > revealPx / 2 || velocity < -1200f -> offset.animateTo(-revealPx)
                            else -> offset.animateTo(0f)
                        }
                    },
                )
        ) { content() }
    }
}
