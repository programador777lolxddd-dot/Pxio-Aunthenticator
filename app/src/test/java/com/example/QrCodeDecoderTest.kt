package com.example

import com.example.totp.QrCodeDecoder
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrCodeDecoderTest {

  @Test
  fun decodeFromYPlane_decodesGeneratedOtpAuthQrWithRowStridePadding() {
    val uri = "otpauth://totp/Pxio:user@example.com?secret=JBSWY3DPEHPK3PXP&issuer=Pxio"
    val hints = mapOf(
      EncodeHintType.MARGIN to 2,
      EncodeHintType.CHARACTER_SET to "UTF-8",
    )
    val matrix = QRCodeWriter().encode(uri, BarcodeFormat.QR_CODE, 256, 256, hints)
    val width = matrix.width
    val height = matrix.height
    val rowStride = width + 32

    // Simulate CameraX Y-plane where last row has only `width` valid bytes
    val yData = ByteArray((height - 1) * rowStride + width) { 0xFF.toByte() }
    for (y in 0 until height) {
      val rowOffset = y * rowStride
      for (x in 0 until width) {
        yData[rowOffset + x] = if (matrix[x, y]) 0x00.toByte() else 0xFF.toByte()
      }
    }

    val decoded = QrCodeDecoder.decodeFromYPlane(
      yBuffer = ByteBuffer.wrap(yData),
      width = width,
      height = height,
      rowStride = rowStride,
    )

    assertEquals(uri, decoded)
  }

  @Test
  fun decodeFromYPlane_returnsNullForTruncatedBuffer() {
    val buffer = ByteBuffer.wrap(ByteArray(100))
    val decoded = QrCodeDecoder.decodeFromYPlane(
      yBuffer = buffer,
      width = 64,
      height = 64,
      rowStride = 64,
    )
    assertNull(decoded)
  }
}
