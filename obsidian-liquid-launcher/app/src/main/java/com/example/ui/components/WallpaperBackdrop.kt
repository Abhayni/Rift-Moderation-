package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.model.WallpaperConfig
import com.example.core.model.WallpaperSourceType
import com.example.data.WallpaperCatalog

@Composable
fun WallpaperBackdrop(
    wallpaper: WallpaperConfig,
    modifier: Modifier = Modifier,
    extraBlurDp: Float = 0f,
    extraDimAlpha: Float = 0f,
    homeScaleMultiplier: Float = 1f
) {
    val totalBlurDp = (wallpaper.blurAmount * 28f + extraBlurDp).coerceIn(0f, 42f)
    val totalScale = (wallpaper.scale * homeScaleMultiplier).coerceIn(1f, 2.5f)
    val colorFilter = remember(wallpaper.contrast, wallpaper.brightness) {
        val c = wallpaper.contrast.coerceIn(0.5f, 1.8f)
        val t = (-0.5f * c + 0.5f) * 255f + (wallpaper.brightness - 1f) * 140f
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val blurMod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && totalBlurDp > 0.5f) {
        Modifier.blur(totalBlurDp.dp)
    } else {
        Modifier
    }

    val transformMod = Modifier.graphicsLayer {
        scaleX = totalScale
        scaleY = totalScale
        translationX = wallpaper.offsetX * size.width * 0.2f
        translationY = wallpaper.offsetY * size.height * 0.2f
    }

    val item = remember(wallpaper.selectedId) {
        WallpaperCatalog.items.firstOrNull { it.id == wallpaper.selectedId } ?: WallpaperCatalog.items.first()
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        when {
            wallpaper.sourceType == WallpaperSourceType.GALLERY_URI && !wallpaper.galleryUri.isNullOrBlank() -> {
                AsyncImage(
                    model = Uri.parse(wallpaper.galleryUri),
                    contentDescription = "Selected gallery wallpaper",
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(transformMod)
                        .then(blurMod)
                )
            }
            item.drawableResId != null -> {
                Image(
                    painter = painterResource(id = item.drawableResId),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(transformMod)
                        .then(blurMod)
                )
            }
            else -> {
                ProceduralWallpaperCanvas(
                    palette = item.proceduralPalette,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(transformMod)
                        .then(blurMod)
                )
            }
        }

        val fallbackBlurScrim = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && totalBlurDp > 0.5f) {
            (totalBlurDp / 42f) * 0.35f
        } else 0f
        val adaptiveDim = if (wallpaper.dimmingEnabled) 0.24f else 0f
        val dimAlpha = (wallpaper.darkening + extraDimAlpha + adaptiveDim + fallbackBlurScrim).coerceIn(0f, 0.90f)
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }
    }
}

@Composable
fun ProceduralWallpaperCanvas(
    palette: List<Int>,
    modifier: Modifier = Modifier
) {
    val c0 = Color(palette.getOrElse(0) { 0xFF000000.toInt() })
    val c1 = Color(palette.getOrElse(1) { 0xFF101113.toInt() })
    val c2 = Color(palette.getOrElse(2) { 0xFFD0D0D0.toInt() })

    Canvas(modifier = modifier.background(c0)) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c1.copy(alpha = 0.85f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.38f),
                radius = size.minDimension * 0.8f
            ),
            center = Offset(size.width * 0.5f, size.height * 0.38f),
            radius = size.minDimension * 0.8f
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c2.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.38f),
                radius = size.minDimension * 0.42f
            ),
            center = Offset(size.width * 0.5f, size.height * 0.38f),
            radius = size.minDimension * 0.42f
        )
    }
}
