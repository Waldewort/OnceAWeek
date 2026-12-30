package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalUiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class CropMode(val title: String, val outputWidth: Int, val outputHeight: Int, val aspectRatio: Float) {
    AVATAR_CIRCLE("Profilbild zuschneiden", 512, 512, 1f),
    GROUP_COVER_16_9("Gruppenbild zuschneiden", 960, 540, 16f / 9f)
}

@Composable
fun ImageCropDialog(
    sourceUri: Uri,
    mode: CropMode,
    onDismiss: () -> Unit,
    onCropped: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui = LocalUiStrings.current
    val appStrings = LocalAppStrings.current

    var sourceBitmap by remember(sourceUri) { mutableStateOf<Bitmap?>(null) }
    var loadFailed by remember(sourceUri) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var userScale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(sourceUri) {
        val loaded = withContext(Dispatchers.IO) {
            decodeOrientedBitmap(context, sourceUri, maxDimension = 1600)
        }
        if (loaded != null) {
            sourceBitmap = loaded
        } else {
            loadFailed = true
        }
    }

    val computeCropRect: (IntSize) -> Rect = { size ->
        val vw = size.width.toFloat()
        val vh = size.height.toFloat()
        val margin = vw * 0.08f
        val maxCropW = (vw - margin * 2f).coerceAtLeast(100f)
        val maxCropH = (vh - margin * 2f).coerceAtLeast(100f)
        val cropW: Float
        val cropH: Float
        if (maxCropW / maxCropH > mode.aspectRatio) {
            cropH = maxCropH
            cropW = cropH * mode.aspectRatio
        } else {
            cropW = maxCropW
            cropH = cropW / mode.aspectRatio
        }
        val left = (vw - cropW) / 2f
        val top = (vh - cropH) / 2f
        Rect(left, top, left + cropW, top + cropH)
    }

    val clampOffset: (Float, Float, Float, Bitmap, IntSize) -> Offset = { ox, oy, scale, bmp, vp ->
        if (vp.width == 0 || vp.height == 0) Offset.Zero
        else {
            val crop = computeCropRect(vp)
            val baseScale = max(crop.width / bmp.width, crop.height / bmp.height)
            val drawnW = bmp.width * baseScale * scale
            val drawnH = bmp.height * baseScale * scale
            val maxOx = ((drawnW - crop.width) / 2f).coerceAtLeast(0f)
            val maxOy = ((drawnH - crop.height) / 2f).coerceAtLeast(0f)
            Offset(ox.coerceIn(-maxOx, maxOx), oy.coerceIn(-maxOy, maxOy))
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (mode == CropMode.AVATAR_CIRCLE) ui.cropProfileTitle else ui.cropGroupTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, enabled = !isSaving) {
                        Icon(Icons.Rounded.Close, contentDescription = appStrings.close)
                    }
                }

                Text(
                    text = ui.cropHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141311))
                        .clipToBounds()
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(sourceBitmap, viewportSize) {
                            val bmp = sourceBitmap ?: return@pointerInput
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (userScale * zoom).coerceIn(1f, 3.5f)
                                val clamped = clampOffset(offsetX + pan.x, offsetY + pan.y, newScale, bmp, viewportSize)
                                userScale = newScale
                                offsetX = clamped.x
                                offsetY = clamped.y
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loadFailed -> Text(
                            text = ui.imageLoadFailed,
                            color = Color.White,
                            modifier = Modifier.padding(16.dp)
                        )
                        sourceBitmap == null -> CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary
                        )
                        else -> {
                            val bmp = sourceBitmap!!
                            val crop = if (viewportSize.width > 0 && viewportSize.height > 0) {
                                computeCropRect(viewportSize)
                            } else {
                                Rect(0f, 0f, 1f, 1f)
                            }
                            val baseScale = if (viewportSize.width > 0) {
                                max(crop.width / bmp.width, crop.height / bmp.height)
                            } else 1f
                            val imgBitmap = remember(bmp) { bmp.asImageBitmap() }

                            Image(
                                bitmap = imgBitmap,
                                contentDescription = ui.cropPreviewDesc,
                                contentScale = ContentScale.None,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = baseScale * userScale
                                        scaleY = baseScale * userScale
                                        translationX = offsetX
                                        translationY = offsetY
                                    }
                            )

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = computeCropRect(IntSize(size.width.roundToInt(), size.height.roundToInt()))
                                val overlayPath = Path().apply {
                                    fillType = PathFillType.EvenOdd
                                    addRect(Rect(Offset.Zero, Size(size.width, size.height)))
                                    if (mode == CropMode.AVATAR_CIRCLE) {
                                        addOval(r)
                                    } else {
                                        addRoundRect(
                                            RoundRect(
                                                rect = r,
                                                cornerRadius = CornerRadius(24f, 24f)
                                            )
                                        )
                                    }
                                }
                                drawPath(overlayPath, color = Color.Black.copy(alpha = 0.56f))

                                if (mode == CropMode.AVATAR_CIRCLE) {
                                    drawOval(
                                        color = Color.White.copy(alpha = 0.92f),
                                        topLeft = r.topLeft,
                                        size = r.size,
                                        style = Stroke(width = 3f)
                                    )
                                } else {
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.92f),
                                        topLeft = r.topLeft,
                                        size = r.size,
                                        cornerRadius = CornerRadius(24f, 24f),
                                        style = Stroke(width = 3f)
                                    )
                                    // Subtle rule-of-thirds guide
                                    val thirdW = r.width / 3f
                                    val thirdH = r.height / 3f
                                    drawLine(
                                        Color.White.copy(alpha = 0.25f),
                                        Offset(r.left + thirdW, r.top),
                                        Offset(r.left + thirdW, r.bottom),
                                        strokeWidth = 1f
                                    )
                                    drawLine(
                                        Color.White.copy(alpha = 0.25f),
                                        Offset(r.left + thirdW * 2f, r.top),
                                        Offset(r.left + thirdW * 2f, r.bottom),
                                        strokeWidth = 1f
                                    )
                                    drawLine(
                                        Color.White.copy(alpha = 0.25f),
                                        Offset(r.left, r.top + thirdH),
                                        Offset(r.right, r.top + thirdH),
                                        strokeWidth = 1f
                                    )
                                    drawLine(
                                        Color.White.copy(alpha = 0.25f),
                                        Offset(r.left, r.top + thirdH * 2f),
                                        Offset(r.right, r.top + thirdH * 2f),
                                        strokeWidth = 1f
                                    )
                                }
                            }
                        }
                    }
                }

                // Zoom slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomIn,
                        contentDescription = "Zoom",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = userScale,
                        onValueChange = { next ->
                            val bmp = sourceBitmap
                            userScale = next
                            if (bmp != null) {
                                val clamped = clampOffset(offsetX, offsetY, next, bmp, viewportSize)
                                offsetX = clamped.x
                                offsetY = clamped.y
                            }
                        },
                        valueRange = 1f..3.5f,
                        enabled = sourceBitmap != null && !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crop_zoom_slider")
                    )
                    Text(
                        text = String.format("%.1f×", userScale),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving
                    ) {
                        Text(appStrings.cancel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = sourceBitmap != null && !isSaving && viewportSize.width > 0,
                        onClick = {
                            val bmp = sourceBitmap ?: return@Button
                            isSaving = true
                            scope.launch {
                                val crop = computeCropRect(viewportSize)
                                val outUri = withContext(Dispatchers.IO) {
                                    saveCroppedBitmap(
                                        context = context,
                                        source = bmp,
                                        cropRect = crop,
                                        viewportSize = viewportSize,
                                        userScale = userScale,
                                        offsetX = offsetX,
                                        offsetY = offsetY,
                                        outWidth = mode.outputWidth,
                                        outHeight = mode.outputHeight
                                    )
                                }
                                isSaving = false
                                if (outUri != null) {
                                    onCropped(outUri)
                                } else {
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.testTag("crop_confirm_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text(ui.apply, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private fun decodeOrientedBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxDimension * 2 || bounds.outHeight / sample > maxDimension * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotation = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (rotation != 0f) {
            val matrix = Matrix().apply { postRotate(rotation) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        } else {
            raw
        }
    }.getOrNull()
}

private fun saveCroppedBitmap(
    context: Context,
    source: Bitmap,
    cropRect: Rect,
    viewportSize: IntSize,
    userScale: Float,
    offsetX: Float,
    offsetY: Float,
    outWidth: Int,
    outHeight: Int
): Uri? {
    return runCatching {
        val baseScale = max(cropRect.width / source.width, cropRect.height / source.height)
        val totalScale = baseScale * userScale
        val centerX = viewportSize.width / 2f + offsetX
        val centerY = viewportSize.height / 2f + offsetY
        val imgLeft = centerX - (source.width * totalScale) / 2f
        val imgTop = centerY - (source.height * totalScale) / 2f

        val srcLeft = ((cropRect.left - imgLeft) / totalScale).roundToInt().coerceIn(0, source.width - 1)
        val srcTop = ((cropRect.top - imgTop) / totalScale).roundToInt().coerceIn(0, source.height - 1)
        val srcRight = ((cropRect.right - imgLeft) / totalScale).roundToInt().coerceIn(srcLeft + 1, source.width)
        val srcBottom = ((cropRect.bottom - imgTop) / totalScale).roundToInt().coerceIn(srcTop + 1, source.height)

        val srcW = max(1, min(srcRight - srcLeft, source.width - srcLeft))
        val srcH = max(1, min(srcBottom - srcTop, source.height - srcTop))

        val cropped = Bitmap.createBitmap(source, srcLeft, srcTop, srcW, srcH)
        val scaled = Bitmap.createScaledBitmap(cropped, outWidth, outHeight, true)

        val file = File(context.cacheDir, "cropped_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        Uri.fromFile(file)
    }.getOrNull()
}
