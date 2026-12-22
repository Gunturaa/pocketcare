package com.gunturaa.pocketcare.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import java.io.File

/**
 * Lightweight full-screen custom app background supporting JPG, PNG, WebP, and animated GIF/WebP.
 * Uses native Android ImageDecoder + AnimatedImageDrawable (API 28+) with Bitmap fallback (API 26-27)
 * so APK size stays tiny and RAM usage remains safe on 3GB devices.
 */
@Composable
fun CustomBackgroundLayer(
    filePath: String,
    opacity: Float,
    modifier: Modifier = Modifier
) {
    val colors = LocalPocketColors.current
    if (filePath.isBlank()) return
    val file = File(filePath)
    if (!file.exists() || !file.isFile) return

    val scrimAlpha = (1f - opacity.coerceIn(0.12f, 0.88f)).coerceIn(0.12f, 0.88f)

    Box(modifier = modifier.fillMaxSize()) {
        key(filePath, file.lastModified()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    }
                },
                update = { iv ->
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            val src = ImageDecoder.createSource(file)
                            val drawable = ImageDecoder.decodeDrawable(src) { decoder, info, _ ->
                                val maxDim = 1280
                                val w = info.size.width
                                val h = info.size.height
                                if (w > maxDim || h > maxDim) {
                                    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
                                    decoder.setTargetSize(
                                        (w * ratio).toInt().coerceAtLeast(1),
                                        (h * ratio).toInt().coerceAtLeast(1)
                                    )
                                }
                            }
                            iv.setImageDrawable(drawable)
                            if (drawable is AnimatedImageDrawable) {
                                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                                drawable.start()
                            }
                        } else {
                            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(file.absolutePath, opts)
                            val maxSide = maxOf(opts.outWidth, opts.outHeight)
                            val sample = if (maxSide > 1280) (maxSide / 1280).coerceAtLeast(1) else 1
                            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                            val bmp = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                            if (bmp != null) iv.setImageBitmap(bmp)
                        }
                    } catch (_: Throwable) {
                    }
                }
            )
        }
        // Theme-matched readability scrim so text & editorial cards remain legible over any image/GIF
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg.copy(alpha = scrimAlpha))
        )
    }
}
