package com.bootcreator.studio.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bootcreator.studio.ui.theme.BasColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AnimationThumbnail(
    thumbnailPath: String?,
    bytes: ByteArray? = null,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = produceState<ImageBitmap?>(initialValue = null, thumbnailPath, bytes) {
        value = withContext(Dispatchers.IO) {
            val decoded = when {
                bytes != null && bytes.isNotEmpty() -> BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                !thumbnailPath.isNullOrBlank() && File(thumbnailPath).isFile -> BitmapFactory.decodeFile(thumbnailPath)
                else -> null
            }
            decoded?.asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(BasColors.BgDeep),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = imageBitmap.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = BasColors.Muted,
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color = BasColors.Accent,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format("%.1f MB", mb)
}

fun formatKilobytes(kb: Long): String = formatBytes(kb * 1024L)
