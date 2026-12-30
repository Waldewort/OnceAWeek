package com.example.data.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.DateScheduleUtils
import com.example.data.local.MomentPostEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a high-resolution Polaroid collage PNG for a group or year and shares it via FileProvider.
 */
object CollageExporter {
    suspend fun createAndShareCollage(
        context: Context,
        title: String,
        subtitle: String,
        posts: List<MomentPostEntity>,
        mediaStorage: MediaStorageManager
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val imagePosts = posts
                .mapNotNull { post ->
                    val file = runCatching {
                        if (post.mediaType == "VIDEO") {
                            post.thumbFileName?.let { mediaStorage.getThumbFile(it) }
                        } else {
                            mediaStorage.getMediaFile(post.mediaType, post.mediaFileName)
                        }
                    }.getOrNull()?.takeIf { it.exists() }
                    file?.let { post to it }
                }
                .take(9)

            require(imagePosts.isNotEmpty()) { "Keine Fotos für die Collage vorhanden." }

            val width = 1440
            val height = 1920
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // Warm Polaroid paper backdrop
            canvas.drawColor(Color.parseColor("#FAF6EE"))

            // Subtle header stripe
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2A221C")
                textSize = 68f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6E5F52")
                textSize = 34f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(title.take(28), width / 2f, 130f, titlePaint)
            canvas.drawText(subtitle, width / 2f, 185f, subPaint)

            val cols = when {
                imagePosts.size <= 1 -> 1
                imagePosts.size <= 4 -> 2
                else -> 3
            }
            val rows = (imagePosts.size + cols - 1) / cols

            val marginX = 72f
            val topStart = 250f
            val bottomMargin = 140f
            val gap = 34f
            val cellW = (width - marginX * 2f - gap * (cols - 1)) / cols
            val cellH = (height - topStart - bottomMargin - gap * (rows - 1)) / rows

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(38, 42, 34, 28)
            }
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E8DFD1")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#473C33")
                textSize = if (cols == 3) 22f else 28f
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                textAlign = Paint.Align.CENTER
            }
            val tilts = floatArrayOf(-2.4f, 1.8f, -1.2f, 2.1f, -1.6f, 1.4f, -2.0f, 1.7f, -0.9f)

            imagePosts.forEachIndexed { idx, (post, file) ->
                val r = idx / cols
                val c = idx % cols
                val left = marginX + c * (cellW + gap)
                val top = topStart + r * (cellH + gap)
                val cardW = cellW
                val cardH = minOf(cellH, cardW * 1.18f)
                val cx = left + cardW / 2f
                val cy = top + cardH / 2f

                canvas.save()
                canvas.rotate(tilts[idx % tilts.size], cx, cy)

                val cardRect = RectF(left, top, left + cardW, top + cardH)
                val shadowRect = RectF(left + 6f, top + 12f, left + cardW + 6f, top + cardH + 12f)
                canvas.drawRoundRect(shadowRect, 14f, 14f, shadowPaint)
                canvas.drawRoundRect(cardRect, 14f, 14f, cardPaint)
                canvas.drawRoundRect(cardRect, 14f, 14f, borderPaint)

                val innerPad = 18f
                val photoBottom = top + cardH - (if (cols == 3) 68f else 84f)
                val photoRect = RectF(left + innerPad, top + innerPad, left + cardW - innerPad, photoBottom)

                val photo = decodeSampled(file, 720)
                if (photo != null) {
                    val srcRect = centerCropSrc(photo.width, photo.height, photoRect.width() / photoRect.height())
                    canvas.drawBitmap(photo, srcRect, photoRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    photo.recycle()
                }

                val label = post.caption.ifBlank {
                    DateScheduleUtils.formatShortDate(post.cycleDateEpochDay)
                }.take(if (cols == 3) 18 else 26)
                canvas.drawText(label, cx, photoBottom + (if (cols == 3) 40f else 52f), captionPaint)

                canvas.restore()
            }

            // Footer watermark
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8D7E70")
                textSize = 28f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("OnceAWeek · Private Polaroid-Collage", width / 2f, height - 66f, footerPaint)

            val outDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
            val outFile = File(outDir, "onceaweek_collage_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title – $subtitle")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(
                    Intent.createChooser(shareIntent, "Collage teilen").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            outFile
        }
    }

    private fun decodeSampled(file: File, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) sample *= 2
        return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun centerCropSrc(srcW: Int, srcH: Int, targetRatio: Float): Rect {
        val srcRatio = srcW.toFloat() / srcH.toFloat()
        return if (srcRatio > targetRatio) {
            val newW = (srcH * targetRatio).toInt()
            val x = (srcW - newW) / 2
            Rect(x, 0, x + newW, srcH)
        } else {
            val newH = (srcW / targetRatio).toInt()
            val y = (srcH - newH) / 2
            Rect(0, y, srcW, y + newH)
        }
    }
}
