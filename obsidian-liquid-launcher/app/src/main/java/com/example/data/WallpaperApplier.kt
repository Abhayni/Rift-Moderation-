package com.example.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.core.model.WallpaperConfig
import com.example.core.model.WallpaperSourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH
}

data class BundledWallpaperItem(
    val id: String,
    val title: String,
    val category: String,
    val sourceType: WallpaperSourceType,
    val drawableResId: Int? = null,
    val proceduralPalette: List<Int> = emptyList()
)

object WallpaperCatalog {
    val items: List<BundledWallpaperItem> = listOf(
        BundledWallpaperItem(
            id = "foggy_forest",
            title = "Foggy Pine Ridge",
            category = "Nature",
            sourceType = WallpaperSourceType.BUNDLED,
            drawableResId = R.drawable.img_wall_foggy_forest
        ),
        BundledWallpaperItem(
            id = "moon_peaks",
            title = "Silver Moon Peaks",
            category = "Dark",
            sourceType = WallpaperSourceType.BUNDLED,
            drawableResId = R.drawable.img_wall_moon_peaks
        ),
        BundledWallpaperItem(
            id = "ridge_silhouette",
            title = "Lone Summit Mist",
            category = "Nature",
            sourceType = WallpaperSourceType.BUNDLED,
            drawableResId = R.drawable.img_wall_ridge_silhouette
        ),
        BundledWallpaperItem(
            id = "obsidian_waves",
            title = "Liquid Obsidian",
            category = "Abstract",
            sourceType = WallpaperSourceType.BUNDLED,
            drawableResId = R.drawable.img_wall_obsidian_waves
        ),
        BundledWallpaperItem(
            id = "amoled_eclipse",
            title = "AMOLED Eclipse",
            category = "AMOLED",
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralPalette = listOf(0xFF000000.toInt(), 0xFF101113.toInt(), 0xFFD0D0D0.toInt())
        ),
        BundledWallpaperItem(
            id = "deep_nebula",
            title = "Obsidian Nebula",
            category = "Space",
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralPalette = listOf(0xFF040508.toInt(), 0xFF1A1D26.toInt(), 0xFFD6DAE2.toInt())
        ),
        BundledWallpaperItem(
            id = "monochrome_slate",
            title = "Monochrome Horizon",
            category = "Monochrome",
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralPalette = listOf(0xFF0A0B0DL.toInt(), 0xFF23262CL.toInt(), 0xFF8A8E96L.toInt())
        ),
        BundledWallpaperItem(
            id = "minimal_obsidian",
            title = "Minimal Charcoal Silk",
            category = "Minimal",
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralPalette = listOf(0xFF08090BL.toInt(), 0xFF101113L.toInt(), 0xFFD0D0D0L.toInt())
        ),
        BundledWallpaperItem(
            id = "galaxy_aurora",
            title = "Deep Obsidian Mist",
            category = "Galaxy",
            sourceType = WallpaperSourceType.PROCEDURAL,
            proceduralPalette = listOf(0xFF000000L.toInt(), 0xFF141518L.toInt(), 0xFFE8E8E8L.toInt())
        )
    )
}

class WallpaperApplier(private val context: Context) {

    suspend fun applyWallpaper(config: WallpaperConfig, target: WallpaperTarget): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseBitmap = loadSourceBitmap(config)
                    ?: error("Could not decode wallpaper source image")
                val processed = applyAdjustments(baseBitmap, config)
                val wm = WallpaperManager.getInstance(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    val flag = when (target) {
                        WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                        WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                        WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                    }
                    wm.setBitmap(processed, null, true, flag)
                } else {
                    wm.setBitmap(processed)
                }
                if (processed !== baseBitmap) processed.recycle()
                baseBitmap.recycle()
                when (target) {
                    WallpaperTarget.HOME -> "Applied to Home Screen"
                    WallpaperTarget.LOCK -> "Applied to Lock Screen"
                    WallpaperTarget.BOTH -> "Applied to Home & Lock Screen"
                }
            }
        }

    private fun loadSourceBitmap(config: WallpaperConfig): Bitmap? {
        if (config.sourceType == WallpaperSourceType.GALLERY_URI && !config.galleryUri.isNullOrBlank()) {
            val uri = Uri.parse(config.galleryUri)
            return context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
        val item = WallpaperCatalog.items.firstOrNull { it.id == config.selectedId }
            ?: WallpaperCatalog.items.first()
        if (item.drawableResId != null) {
            return BitmapFactory.decodeResource(context.resources, item.drawableResId)
        }
        return renderProceduralBitmap(item.proceduralPalette)
    }

    private fun renderProceduralBitmap(palette: List<Int>): Bitmap {
        val w = 1080
        val h = 2400
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val base = palette.getOrElse(0) { 0xFF000000.toInt() }
        val mid = palette.getOrElse(1) { 0xFF101113.toInt() }
        val accent = palette.getOrElse(2) { 0xFFD0D0D0.toInt() }
        canvas.drawColor(base)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = ColorUtils.setAlphaComponent(mid, 140)
        canvas.drawCircle(w * 0.5f, h * 0.36f, w * 0.55f, paint)
        paint.color = ColorUtils.setAlphaComponent(accent, 42)
        canvas.drawCircle(w * 0.5f, h * 0.36f, w * 0.28f, paint)
        return bmp
    }

    private fun applyAdjustments(src: Bitmap, config: WallpaperConfig): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = ColorMatrix()
        val contrast = config.contrast.coerceIn(0.5f, 1.8f)
        val translate = (-0.5f * contrast + 0.5f) * 255f + (config.brightness - 1f) * 140f
        cm.set(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.save()
        val scale = config.scale.coerceIn(1f, 2f)
        canvas.scale(scale, scale, src.width / 2f, src.height / 2f)
        canvas.translate(config.offsetX * src.width * 0.25f, config.offsetY * src.height * 0.25f)
        canvas.drawBitmap(src, 0f, 0f, paint)
        canvas.restore()

        val dimAlpha = (config.darkening.coerceIn(0f, 0.85f) * 255).toInt()
        if (dimAlpha > 0) {
            canvas.drawColor(android.graphics.Color.argb(dimAlpha, 0, 0, 0))
        }
        return out
    }
}
