package com.golda.veniceseedream.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golda.veniceseedream.ui.theme.OnVeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGold
import com.golda.veniceseedream.ui.theme.VeniceGoldContainer
import java.io.File

/**
 * Logo Venice: huruf V emas di dalam lingkaran gelap bertepi emas.
 * Dipakai di header, lingkaran API key, dan galeri kosong.
 */
@Composable
fun VeniceMark(size: Dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(VeniceGoldContainer, MaterialTheme.colorScheme.surface)
                )
            )
            .border(1.5.dp, VeniceGold.copy(alpha = 0.75f), CircleShape)
    ) {
        Text(
            text = "V",
            color = VeniceGold,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.52f).sp
        )
    }
}

/** Avatar lingkaran emas huruf V, seperti avatar inisial di BananaGen. */
@Composable
fun VeniceAvatar(size: Dp = 30.dp, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(VeniceGold)
    ) {
        Text(
            text = "V",
            color = OnVeniceGold,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.47f).sp
        )
    }
}

/** Tampilkan gambar dari file lokal; pinch-to-zoom saat [zoomable]. */
@Composable
fun LocalImage(
    file: File,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    zoomable: Boolean = false,
    contentScale: ContentScale = ContentScale.Fit,
    shape: Shape = RectangleShape
) {
    val bitmap = remember(file.absolutePath, file.lastModified()) {
        if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
    }
    if (bitmap == null) {
        Box(
            modifier = modifier
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        )
        return
    }
    var scale by remember(file.absolutePath) { mutableFloatStateOf(1f) }
    var offsetX by remember(file.absolutePath) { mutableFloatStateOf(0f) }
    var offsetY by remember(file.absolutePath) { mutableFloatStateOf(0f) }

    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
            .clip(shape)
            .then(if (zoomable) Modifier.clipToBounds() else Modifier)
            .then(
                if (zoomable) {
                    Modifier.graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offsetX,
                        translationY = offsetY
                    )
                } else {
                    Modifier
                }
            )
            .then(
                if (zoomable) {
                    Modifier.pointerInput(file.absolutePath) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            if (scale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    )
}
