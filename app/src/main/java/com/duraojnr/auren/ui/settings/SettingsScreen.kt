package com.duraojnr.auren.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duraojnr.auren.R
import com.duraojnr.auren.playback.AudioOutput
import com.duraojnr.auren.ui.components.GlassCard
import com.duraojnr.auren.ui.theme.AppColors

@Composable
fun SettingsScreen(
    outputs: List<AudioOutput>,
    selectedOutput: AudioOutput?,
    onSelectOutput: (AudioOutput) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .padding(horizontal = 20.dp)
    ) {
        // TopBar / Cabeçalho
        Column(Modifier.padding(top = 44.dp, bottom = 20.dp)) {
            Text(
                text = stringResource(R.string.channel_label),
                color = AppColors.MutedDim,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
            Text(
                text = stringResource(R.string.nav_settings),
                color = AppColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Título da secção
        Text(
            text = stringResource(R.string.settings_output_section),
            color = AppColors.MutedDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        // Lista de saídas de áudio
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 4.dp)) {
                outputs.forEachIndexed { index, output ->
                    val active = output == selectedOutput

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOutput(output) }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = output.label,
                            color = if (active) AppColors.TextPrimary else AppColors.Muted,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .background(AppColors.Signal, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "✓",
                                    color = Color(0xFF161206),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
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