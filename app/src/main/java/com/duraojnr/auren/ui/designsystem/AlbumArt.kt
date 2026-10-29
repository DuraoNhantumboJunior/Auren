package com.duraojnr.auren.ui.designsystem

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.duraojnr.auren.ui.theme.AppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shows the embedded album art for a track (via MediaStore's thumbnail
 * API, Android 10+), falling back to a plain tile while it loads or if
 * the file has no artwork.
 */
@Composable
fun AlbumArt(uri: Uri, sizeDp: Int = 44, modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.small) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value = loadThumbnail(context, uri, sizeDp)
    }

    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.size(sizeDp.dp).clip(shape),
        )
    } else {
        Box(modifier = modifier.size(sizeDp.dp).clip(shape).background(AppColors.SurfaceRaised))
    }
}

private suspend fun loadThumbnail(context: Context, uri: Uri, sizeDp: Int): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            context.contentResolver.loadThumbnail(uri, Size(sizeDp * 3, sizeDp * 3), null)
        } catch (e: Exception) {
            null
        }
    }