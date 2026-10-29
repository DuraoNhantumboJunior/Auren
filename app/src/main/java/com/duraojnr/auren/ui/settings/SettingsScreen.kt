package com.duraojnr.auren.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.R
import com.duraojnr.auren.playback.AudioOutput
import com.duraojnr.auren.ui.components.ContentCard
import com.duraojnr.auren.ui.components.ScreenTopBar
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun SettingsScreen(
    outputs: List<AudioOutput>,
    selectedOutput: AudioOutput?,
    onSelectOutput: (AudioOutput) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
    ) {
        ScreenTopBar(title = stringResource(R.string.nav_settings), onBack = onBack)

        Column(Modifier.padding(horizontal = 20.dp)) {
            // Título da secção
            Text(
                text = stringResource(R.string.settings_output_section),
                style = MaterialTheme.typography.labelLarge,
                color = AppColors.Muted,
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            )

            // Lista de saídas de áudio
            ContentCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 4.dp)) {
                    outputs.forEachIndexed { index, output ->
                        val active = output == selectedOutput

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = active, role = Role.RadioButton) { onSelectOutput(output) }
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = output.label,
                                style = if (active) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                                color = if (active) AppColors.TextPrimary else AppColors.Muted,
                                modifier = Modifier.weight(1f)
                            )
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = AppColors.TextPrimary,
                                )
                            }
                        }

                        // Linha divisória entre os itens (exceto no último)
                        if (index < outputs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                thickness = 0.5.dp,
                                color = AppColors.MutedDim.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        }
    }
}
