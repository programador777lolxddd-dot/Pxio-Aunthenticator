package com.example.totp

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.nio.ByteBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object QrCodeDecoder {

  private val decodeHints = mapOf(
    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    DecodeHintType.TRY_HARDER to true,
  )

  fun decodeFromYPlane(
    yBuffer: ByteBuffer,
    width: Int,
    height: Int,
    rowStride: Int,
  ): String? {
    if (width <= 0 || height <= 0 || rowStride < width) return null

    val remaining = yBuffer.remaining()
    val requiredBytes = (height - 1) * rowStride + width
    if (remaining < requiredBytes) return null

    val data = ByteArray(remaining)
    yBuffer.get(data)

    // ZXing PlanarYUVLuminanceSource expects matching dataWidth = rowStride
    val source = PlanarYUVLuminanceSource(
      data,
      rowStride,
      height,
      0,
      0,
      width,
      height,
      false,
    )
    return decodeSource(source)
  }

  suspend fun decodeFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    val bitmap = loadScaledBitmap(context, uri, maxDimension = 1280) ?: return@withContext null
    try {
      decodeFromBitmap(bitmap)
    } finally {
      bitmap.recycle()
    }
  }

  fun decodeFromBitmap(bitmap: Bitmap): String? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null

    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val source = RGBLuminanceSource(width, height, pixels)
    return decodeSource(source)
  }

  private fun decodeSource(source: com.google.zxing.LuminanceSource): String? {
    val reader = MultiFormatReader().apply { setHints(decodeHints) }
    val primaryBitmap = BinaryBitmap(HybridBinarizer(source))
    return runCatching { reader.decodeWithState(primaryBitmap).text }
      .getOrElse {
        reader.reset()
        val invertedBitmap = BinaryBitmap(HybridBinarizer(source.invert()))
        runCatching { reader.decodeWithState(invertedBitmap).text }.getOrNull()
      }
  }

  private fun loadScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          val w = info.size.width
          val h = info.size.height
          val largest = maxOf(w, h)
          if (largest > maxDimension) {
            val scale = maxDimension.toFloat() / largest.toFloat()
            decoder.setTargetSize(
              (w * scale).toInt().coerceAtLeast(1),
              (h * scale).toInt().coerceAtLeast(1),
            )
          }
        }
      } else {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
          BitmapFactory.decodeStream(it, null, boundsOptions)
        }
        var sampleSize = 1
        val largest = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
        while (largest / sampleSize > maxDimension) {
          sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
          inSampleSize = sampleSize
          inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use {
          BitmapFactory.decodeStream(it, null, decodeOptions)
        }
      }
    }.getOrNull()
  }
}
