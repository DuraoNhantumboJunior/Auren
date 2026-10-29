package com.duraojnr.auren.ui.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.toMinutesSeconds
import com.duraojnr.auren.ui.theme.AppColors

/** Leading visuals sit [ListRowInset] from the row edge; 48dp art in a 64dp row keeps that inset on all sides. */
val ListRowInset = 8.dp
const val ListRowLeadingSize = 48

/** Shape for a row's leading art: concentric with the row's medium (12dp) corners. */
val ListRowLeadingShape = concentricShape(parentRadius = 12.dp, inset = ListRowInset)

/**
 * The one list row used everywhere (songs, artists, playlists, pickers):
 * solid content surface, leading visual, title + subtitle, trailing slot.
 * [actions] appear on long-press (context menu) and, if marked `swipe`,
 * behind a left swipe — the same actions in both places.
 */
@Composable
fun ListRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    actions: List<RowAction> = emptyList(),
    role: Role? = null,
    leading: @Composable () -> Unit = {},
    trailing: @Composable RowScope.() -> Unit = {},
) {
    SwipeActionsBox(actions, modifier.fillMaxWidth()) {
        ContentCard(Modifier.fillMaxWidth()) {
            ContextMenuArea(actions = actions, onClick = onClick, role = role) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ListRowInset, end = 4.dp)
                        .heightIn(min = 64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leading()
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleSmall,
                            color = AppColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (subtitle != null) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    trailing()
                }
            }
        }
    }
}

/** A song: art, title, artist, then duration or the "playing" marker. */
@Composable
fun TrackRow(
    track: LocalTrack,
    isCurrent: Boolean,
    onClick: () -> Unit,
    actions: List<RowAction> = emptyList(),
    trailing: @Composable RowScope.() -> Unit = {},
) {
    ListRow(
        title = track.title,
        subtitle = track.artist,
        onClick = onClick,
        actions = actions,
        leading = { AlbumArt(uri = track.contentUri, sizeDp = ListRowLeadingSize, shape = ListRowLeadingShape) },
        trailing = {
            if (isCurrent) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = stringResource(R.string.now_playing_track_label),
                    tint = AppColors.Signal,
                    modifier = Modifier.padding(horizontal = 12.dp).size(20.dp),
                )
            } else if (track.durationMs > 0) {
                Text(
                    track.durationMs.toMinutesSeconds(),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.Muted,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
            trailing()
        },
    )
}

/** Play + Shuffle, side by side and equal width, at the top of any collection (Apple Music pattern). */
@Composable
fun PlayShuffleButtons(onPlay: () -> Unit, onShuffle: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PrimaryButton(stringResource(R.string.play), onPlay, Modifier.weight(1f), icon = Icons.Rounded.PlayArrow)
        SecondaryButton(stringResource(R.string.shuffle), onShuffle, Modifier.weight(1f), icon = Icons.Rounded.Shuffle)
    }
}

/** Section title with an optional action on the right. */
@Composable
fun SectionHeader(title: String, subtitle: String? = null, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = AppColors.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AppColors.Muted)
            }
        }
        action()
    }
}

@Composable
fun EmptyState(message: String, action: @Composable () -> Unit = {}) {
    Box(
        Modifier.fillMaxSize().padding(bottom = LocalFloatingBarsPadding.current).padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.Muted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.size(16.dp))
            action()
        }
    }
}
