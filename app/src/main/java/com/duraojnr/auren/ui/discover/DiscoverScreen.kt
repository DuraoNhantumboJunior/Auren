package com.duraojnr.auren.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
//import com.duraojnr.auren.ui.player.ScreenTopBar
import com.duraojnr.auren.ui.theme.AppColors

private data class VideoResult(val title: String, val channel: String, val views: String, val length: String)

private val results = listOf(
    VideoResult("Timbila — Sessão Acústica ao Vivo", "Estúdio Púngwè", "128 mil visualizações", "6:14"),
    VideoResult("As Melhores de Marrabenta 2026", "Rádio Moçambique", "402 mil visualizações", "58:03"),
    VideoResult("Entrevista: a nova geração da música moçambicana", "Canal Kanimambo", "31 mil visualizações", "14:27"),
)

@Composable
fun DiscoverScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize().background(AppColors.Bg)) {
//        ScreenTopBar(title = "Descobrir")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .background(AppColors.Surface, RoundedCornerShape(12.dp))
                .border(1.dp, AppColors.Line, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text("⌕", color = AppColors.MutedDim, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Text("Pesquisar vídeos, artistas…", color = AppColors.MutedDim, fontSize = 13.sp)
        }

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(results) { r -> VideoCard(r) }
        }
    }
}

@Composable
private fun VideoCard(r: VideoResult) {
    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(AppColors.SurfaceRaised, RoundedCornerShape(12.dp))
                .border(1.dp, AppColors.Line, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .border(1.dp, AppColors.ChannelB, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("▶", color = AppColors.ChannelB, fontSize = 12.sp)
            }
            Text(
                text = r.length,
                color = AppColors.TextPrimary,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(androidx.compose.ui.graphics.Color(0xAA000000), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(r.title, color = AppColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)
        Spacer(Modifier.height(2.dp))
        Text("${r.channel} · ${r.views}", color = AppColors.MutedDim, fontSize = 11.5.sp)
    }
}