package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class SavedPhotoFiles(
    val imagePath: String,
    val thumbPath: String,
    val fileName: String,
)

class ImageStorageManager(private val context: Context) {

    private val vaultDir: File
        get() = File(context.filesDir, "vault_photos").apply {
            if (!exists()) mkdirs()
        }

    suspend fun importFromUri(photoId: String, uri: Uri): SavedPhotoFiles? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(uri) ?: "image.jpg"

        val exifOrientation = try {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_FULL_DIM)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null

        val oriented = applyExifOrientation(decoded, exifOrientation)
        val fullBitmap = scaleDownIfNeeded(oriented, MAX_FULL_DIM)

        val stamp = System.currentTimeMillis()
        val origFile = File(vaultDir, "orig_${photoId}_$stamp.jpg")
        val thumbFile = File(vaultDir, "thumb_${photoId}_$stamp.jpg")

        saveBitmapJpeg(fullBitmap, origFile, 92)
        val thumbBitmap = scaleDownIfNeeded(fullBitmap, MAX_THUMB_DIM)
        saveBitmapJpeg(thumbBitmap, thumbFile, 76)

        if (thumbBitmap !== fullBitmap) thumbBitmap.recycle()
        fullBitmap.recycle()

        SavedPhotoFiles(
            imagePath = origFile.absolutePath,
            thumbPath = thumbFile.absolutePath,
            fileName = displayName,
        )
    }

    suspend fun renderStrokesAndSave(
        photoId: String,
        oldImagePath: String,
        oldThumbPath: String,
        strokes: List<PenStroke>,
        displayViewportWidthPx: Float,
    ): SavedPhotoFiles? = withContext(Dispatchers.IO) {
        if (strokes.isEmpty()) return@withContext null
        val source = BitmapFactory.decodeFile(oldImagePath) ?: return@withContext null
        val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
        if (source !== mutable) source.recycle()

        val canvas = Canvas(mutable)
        val width = mutable.width.toFloat()
        val height = mutable.height.toFloat()
        val widthRatio = if (displayViewportWidthPx > 1f) {
            width / displayViewportWidthPx
        } else {
            width / 400f
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            val strokePx = max(2f, stroke.strokeWidthDp * widthRatio)
            paint.color = stroke.color.toArgb()
            paint.strokeWidth = strokePx

            if (stroke.points.size == 1) {
                paint.style = Paint.Style.FILL
                val p = stroke.points.first()
                canvas.drawCircle(p.x * width, p.y * height, strokePx / 2f, paint)
            } else {
                paint.style = Paint.Style.STROKE
                val path = Path()
                val first = stroke.points.first()
                var prevX = first.x * width
                var prevY = first.y * height
                path.moveTo(prevX, prevY)

                for (i in 1 until stroke.points.size) {
                    val cur = stroke.points[i]
                    val cx = cur.x * width
                    val cy = cur.y * height
                    val midX = (prevX + cx) / 2f
                    val midY = (prevY + cy) / 2f
                    path.quadTo(prevX, prevY, midX, midY)
                    prevX = cx
                    prevY = cy
                }
                path.lineTo(prevX, prevY)
                canvas.drawPath(path, paint)
            }
        }

        val stamp = System.currentTimeMillis()
        val newOrig = File(vaultDir, "orig_${photoId}_$stamp.jpg")
        val newThumb = File(vaultDir, "thumb_${photoId}_$stamp.jpg")

        saveBitmapJpeg(mutable, newOrig, 92)
        val thumbBitmap = scaleDownIfNeeded(mutable, MAX_THUMB_DIM)
        saveBitmapJpeg(thumbBitmap, newThumb, 76)

        if (thumbBitmap !== mutable) thumbBitmap.recycle()
        mutable.recycle()

        deleteFiles(listOf(oldImagePath, oldThumbPath))

        SavedPhotoFiles(
            imagePath = newOrig.absolutePath,
            thumbPath = newThumb.absolutePath,
            fileName = "",
        )
    }

    suspend fun deleteFiles(paths: List<String>) = withContext(Dispatchers.IO) {
        for (path in paths) {
            if (path.isBlank()) continue
            runCatching { File(path).delete() }
        }
    }

    suspend fun calculateTotalStorageBytes(): Long = withContext(Dispatchers.IO) {
        val photosBytes = vaultDir.listFiles()?.sumOf { it.length() } ?: 0L
        val dbFile = context.getDatabasePath("ma3rady_vault_db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        photosBytes + dbBytes
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun saveBitmapJpeg(bitmap: Bitmap, file: File, quality: Int) {
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var w = width
        var h = height
        while (max(w, h) / 2 >= maxDim) {
            inSampleSize *= 2
            w /= 2
            h /= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val targetW = max(1, (bitmap.width * ratio).roundToInt())
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    companion object {
        private const val MAX_FULL_DIM = 2400
        private const val MAX_THUMB_DIM = 360
    }
}
