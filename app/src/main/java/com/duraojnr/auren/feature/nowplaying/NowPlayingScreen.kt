package com.duraojnr.auren.feature.nowplaying

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.R
import com.duraojnr.auren.ui.designsystem.GlassSlider
import com.duraojnr.auren.ui.designsystem.SelectChip
import com.duraojnr.auren.data.LocalTrack
import com.duraojnr.auren.data.toMinutesSeconds
import com.duraojnr.auren.playback.AudioOutput
import com.duraojnr.auren.ui.designsystem.AlbumArt
import com.duraojnr.auren.ui.designsystem.ContentCard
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
    sleepMinutes: Int?,
    /** Shared-element hook so the cover grows out of the mini-player. */
    artModifier: Modifier = Modifier,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectOutput: (AudioOutput) -> Unit,
    onSelectFromQueue: (LocalTrack) -> Unit,
    onSetTimer: (Int) -> Unit,
    onCancelTimer: () -> Unit,
    onMinimize: () -> Unit,
) {
    var showQueue by remember { mutableStateOf(false) }
    val context = LocalContext.current

    // Voltar do sistema: fecha a fila, depois minimiza o ecrã
    BackHandler { if (showQueue) showQueue = false else onMinimize() }

    // Fundo 100% OPACO para tapar totalmente o conteúdo de fundo
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            // A sheet já começa abaixo da barra de estado (ver AppShell)
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. Drag Handle + Top Bar (Estilo Apple Music)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(AppColors.MutedDim.copy(alpha = 0.4f))
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMinimize) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.minimize),
                        tint = AppColors.TextPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.now_playing_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.Muted,
                    )
                    if (sleepMinutes != null) {
                        Text(
                            text = stringResource(R.string.sleep_timer_remaining, sleepMinutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.TextPrimary,
                        )
                    }
                }
                SleepTimerAction(sleepMinutes, onSetTimer, onCancelTimer)
            }
        }

        if (track == null) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.nothing_playing), style = MaterialTheme.typography.bodyMedium, color = AppColors.Muted)
            }
            return
        }

        // Alternância visual entre Fila (Up Next) e Capa do Álbum
        val artOrQueue: @Composable (Modifier) -> Unit = { m ->
            if (showQueue) {
                Column(modifier = m.padding(vertical = 12.dp)) {
                    Text(
                        text = stringResource(R.string.up_next_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    ContentCard(
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(queue, key = { it.id }) { queuedTrack ->
                                val active = queuedTrack.id == track.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small) // concêntrico: 16 do cartão − 8 de margem
                                        .background(if (active) AppColors.SurfaceRaised else Color.Transparent)
                                        .clickable { onSelectFromQueue(queuedTrack) }
                                        .heightIn(min = 52.dp)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(R.string.now_playing_track_label),
                                            tint = AppColors.TextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = queuedTrack.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AppColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = queuedTrack.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = AppColors.Muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 2. Capa do Álbum: o maior quadrado que cabe no espaço disponível,
                // por isso nunca empurra os controlos para fora do ecrã
                Box(m.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .then(artModifier)
                            .shadow(
                                elevation = 20.dp,
                                shape = MaterialTheme.shapes.extraLarge,
                                spotColor = Color.Black.copy(alpha = 0.5f)
                            )
                            .clip(MaterialTheme.shapes.extraLarge)
                    ) {
                        AlbumArt(uri = track.contentUri, sizeDp = 320, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }

        // 3. Informações da Música, Controlo de Saída, Slider e Controlos Principais
        val controls: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = AppColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${track.artist} • ${track.album}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Seleção de Saída de Áudio (Chips compactos)
                if (outputs.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        outputs.forEach { output ->
                            SelectChip(
                                label = output.label,
                                selected = output == selectedOutput,
                                onClick = { onSelectOutput(output) },
                                role = Role.RadioButton,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Barra de progresso: engrossa ao arrastar; o salto acontece só ao soltar
                val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
                var scrubbing by remember { mutableStateOf<Float?>(null) }
                GlassSlider(
                    value = progress,
                    onValueChange = { scrubbing = it },
                    onValueChangeFinished = { onSeek((it * durationMs).toLong()) },
                )
                val shownMs = scrubbing?.let { (it * durationMs).toLong() } ?: positionMs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(shownMs.toMinutesSeconds(), style = MaterialTheme.typography.bodySmall, color = AppColors.Muted)
                    // Tempo restante, como no Apple Music
                    Text("−" + (durationMs - shownMs).coerceAtLeast(0).toMinutesSeconds(), style = MaterialTheme.typography.bodySmall, color = AppColors.Muted)
                }

                Spacer(Modifier.height(12.dp))

                // 4. Controlos Principais (Anterior, Play Grande Central, Seguinte)
                val playPauseLabel = stringResource(if (isPlaying) R.string.pause else R.string.play)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.previous_track),
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(AppColors.Signal)
                            .clickable(role = Role.Button) { onTogglePlay() }
                            .semantics { contentDescription = playPauseLabel },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = AppColors.OnSignal,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.next_track),
                            tint = AppColors.TextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
        }

        // 5. Ações secundárias: volume e fila
        val secondaryActions: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    // Abre o painel de volume do sistema
                    (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).adjustStreamVolume(
                        AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI,
                    )
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(R.string.volume),
                        tint = AppColors.Muted
                    )
                }
                IconButton(onClick = { showQueue = !showQueue }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(R.string.queue),
                        tint = if (showQueue) AppColors.TextPrimary else AppColors.Muted
                    )
                }
            }
        }

        // Ecrãs largos e deitados: capa/fila à esquerda, controlos à direita
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val sideBySide = maxWidth > maxHeight && maxWidth >= 560.dp
            if (sideBySide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    artOrQueue(Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(1f)) {
                        controls()
                        secondaryActions()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    artOrQueue(Modifier.weight(1f).fillMaxWidth())
                    controls()
                    secondaryActions()
                }
            }
        }
    }
}

/** Sleep timer lives where playback is controlled, not in the library. */
@Composable
private fun SleepTimerAction(sleepMinutes: Int?, onSetTimer: (Int) -> Unit, onCancelTimer: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menuOpen = true }) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = stringResource(R.string.sleep_timer_button),
                tint = AppColors.TextPrimary,
            )
        }
        // Menu nasce do próprio botão; uma coluna de ícones por secção (durações / cancelar)
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            shape = MaterialTheme.shapes.large,
            containerColor = AppColors.Surface,
        ) {
            listOf(15, 30, 45, 60).forEachIndexed { index, minutes ->
                val selected = sleepMinutes == minutes
                DropdownMenuItem(
                    text = {
                        Text(
                            pluralStringResource(R.plurals.sleep_timer_minutes_option, minutes, minutes),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    // O símbolo apresenta o grupo uma só vez; o texto carrega o resto
                    leadingIcon = {
                        if (index == 0) Icon(Icons.Rounded.Timer, contentDescription = null) else Spacer(Modifier.size(24.dp))
                    },
                    trailingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null) }
                    } else null,
                    colors = MenuDefaults.itemColors(
                        textColor = AppColors.TextPrimary,
                        leadingIconColor = AppColors.Muted,
                        trailingIconColor = AppColors.TextPrimary,
                    ),
                    onClick = { onSetTimer(minutes); menuOpen = false },
                )
            }
            if (sleepMinutes != null) {
                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = AppColors.Line)
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sleep_timer_cancel), style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(Icons.Rounded.TimerOff, contentDescription = null) },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error,
                    ),
                    onClick = { onCancelTimer(); menuOpen = false }
                )
            }
        }
    }
}
