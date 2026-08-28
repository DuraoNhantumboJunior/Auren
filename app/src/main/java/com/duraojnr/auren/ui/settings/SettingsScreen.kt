package com.duraojnr.auren.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
    Column(modifier.fillMaxSize().background(AppColors.Bg).padding(horizontal = 20.dp)) {
        Column(Modifier.padding(top = 44.dp, bottom = 20.dp)) {
            Text(stringResource(R.string.channel_label), color = AppColors.MutedDim, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(stringResource(R.string.nav_settings), color = AppColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }

        Text(
            text = stringResource(R.string.settings_output_section),
            color = AppColors.MutedDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(6.dp)) {
                outputs.forEach { output ->
                    val active = output == selectedOutput
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOutput(output) }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(output.label, color = AppColors.TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        if (active) {
                            Box(
                                modifier = Modifier
                                    .background(AppColors.Signal, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text("✓", color = Color(0xFF161206), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}