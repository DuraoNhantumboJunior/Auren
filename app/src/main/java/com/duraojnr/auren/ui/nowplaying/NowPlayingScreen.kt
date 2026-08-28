package com.duraojnr.auren.ui.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duraojnr.auren.R
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.toMinutesSeconds
import com.duraojnr.auren.playback.AudioOutput
import com.duraojnr.auren.ui.components.AlbumArt
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun NowPlayingScreen(
    track: LocalTrack?,
    queue: List<LocalTrack>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    outputs: List<AudioOutput>,
    selectedOutput: AudioOutput?,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectOutput: (AudioOutput) -> Unit,
    onSelectFromQueue: (LocalTrack) -> Unit,
    onMinimize: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(AppColors.Bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 44.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⌄", color = AppColors.TextPrimary, fontSize = 22.sp, modifier = Modifier.clickable { onMinimize() }.padding(6.dp))
            Text(stringResource(R.string.now_playing_label), color = AppColors.MutedDim, fontSize = 11.sp, letterSpacing = 1.sp)
            Spacer(Modifier.width(28.dp))
        }

        if (track == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.nothing_playing), color = AppColors.MutedDim)
            }
            return
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AlbumArt(uri = track.contentUri, sizeDp = 240)
            Spacer(Modifier.height(22.dp))
            Text(track.title, color = AppColors.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text("${track.artist} · ${track.album}", color = AppColors.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(18.dp))

        Column(Modifier.padding(horizontal = 24.dp)) {
            val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
            Slider(
                value = progress,
                onValueChange = { onSeek((it * durationMs).toLong()) },
                colors = SliderDefaults.colors(thumbColor = AppColors.Signal, activeTrackColor = AppColors.Signal, inactiveTrackColor = AppColors.SurfaceRaised),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(positionMs.toMinutesSeconds(), color = AppColors.MutedDim, fontSize = 11.sp)
                Text(durationMs.toMinutesSeconds(), color = AppColors.MutedDim, fontSize = 11.sp)
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⏮", fontSize = 24.sp, color = AppColors.TextPrimary, modifier = Modifier.clickable { onPrevious() }.padding(20.dp))
            com.duraojnr.auren.ui.components.NeumorphicButton(
                onClick = onTogglePlay,
                modifier = Modifier.size(72.dp),
            ) {
                Text(if (isPlaying) "⏸" else "▶", fontSize = 26.sp, color = AppColors.Signal)
            }
            Text("⏭", fontSize = 24.sp, color = AppColors.TextPrimary, modifier = Modifier.clickable { onNext() }.padding(20.dp))
        }

        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            outputs.forEach { output ->
                val active = output == selectedOutput
                if (active) {
                    Box(
                        modifier = Modifier.background(AppColors.ChannelB, RoundedCornerShape(10.dp))
                            .clickable { onSelectOutput(output) }.padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(output.label, color = androidx.compose.ui.graphics.Color(0xFF06211D), fontSize = 11.sp)
                    }
                } else {
                    com.duraojnr.auren.ui.components.GlassCard(cornerRadius = 10.dp) {
                        Text(
                            output.label,
                            color = AppColors.Muted,
                            fontSize = 11.sp,
                            modifier = Modifier.clickable { onSelectOutput(output) }.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(stringResource(R.string.up_next_label), color = AppColors.MutedDim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 20.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(queue, key = { it.id }) { queuedTrack ->
                val active = queuedTrack.id == track.id
                Row(
                    Modifier.fillMaxWidth().clickable { onSelectFromQueue(queuedTrack) }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (active) "▶" else " ", color = AppColors.Signal, fontSize = 11.sp, modifier = Modifier.width(18.dp))
                    Column {
                        Text(queuedTrack.title, color = if (active) AppColors.TextPrimary else AppColors.Muted, fontSize = 12.5.sp)
                        Text(queuedTrack.artist, color = AppColors.MutedDim, fontSize = 10.5.sp)
                    }
                }
            }
        }
    }
}