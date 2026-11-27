package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.R
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageUtils {

    private const val MAX_DIM_PX = 520
    private const val JPEG_QUALITY = 72

    fun compressUriToDataUri(context: Context, uri: Uri): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) return null

            var sampleSize = 1
            while ((origW / sampleSize) > MAX_DIM_PX * 2 || (origH / sampleSize) > MAX_DIM_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val scale = MAX_DIM_PX.toFloat() / max(decoded.width, decoded.height).toFloat()
            val finalBitmap = if (scale < 1f) {
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            finalBitmap.recycle()
            val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$base64"
        } catch (_: Exception) {
            null
        }
    }

    fun decodeBase64Bitmap(dataUri: String): Bitmap? {
        return try {
            val commaIdx = dataUri.indexOf(',')
            val pureBase64 = if (commaIdx >= 0) dataUri.substring(commaIdx + 1) else dataUri
            val bytes = Base64.decode(pureBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun resolveDrawableRes(imageUrl: String): Int? {
        return when (imageUrl) {
            "drawable://img_hero_editorial" -> R.drawable.img_hero_editorial
            "drawable://img_cat_men" -> R.drawable.img_cat_men
            "drawable://img_cat_women" -> R.drawable.img_cat_women
            "drawable://img_cat_kids" -> R.drawable.img_cat_kids
            else -> null
        }
    }
}
