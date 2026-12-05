package com.example.totp

import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

object TotpGenerator {

  fun generateCode(
    secret: String,
    timeMillis: Long = System.currentTimeMillis(),
    periodSeconds: Int = 30,
    digits: Int = 6,
    algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
  ): String {
    val safePeriod = periodSeconds.coerceAtLeast(1)
    val safeDigits = digits.coerceIn(6, 8)
    val counter = (timeMillis / 1000L) / safePeriod.toLong()
    return generateAtCounter(
      secret = secret,
      counter = counter,
      digits = safeDigits,
      algorithm = algorithm,
    )
  }

  fun generateNextCode(
    secret: String,
    timeMillis: Long = System.currentTimeMillis(),
    periodSeconds: Int = 30,
    digits: Int = 6,
    algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
  ): String {
    val safePeriod = periodSeconds.coerceAtLeast(1)
    val safeDigits = digits.coerceIn(6, 8)
    val counter = ((timeMillis / 1000L) / safePeriod.toLong()) + 1L
    return generateAtCounter(
      secret = secret,
      counter = counter,
      digits = safeDigits,
      algorithm = algorithm,
    )
  }

  fun generateAtCounter(
    secret: String,
    counter: Long,
    digits: Int = 6,
    algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
  ): String {
    val keyBytes = Base32Codec.decode(secret)
    val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()

    val mac = Mac.getInstance(algorithm.hmacName)
    mac.init(SecretKeySpec(keyBytes, algorithm.hmacName))
    val hash = mac.doFinal(counterBytes)

    val offset = hash.last().toInt() and 0x0F
    val binary =
      ((hash[offset].toInt() and 0x7F) shl 24) or
        ((hash[offset + 1].toInt() and 0xFF) shl 16) or
        ((hash[offset + 2].toInt() and 0xFF) shl 8) or
        (hash[offset + 3].toInt() and 0xFF)

    val modulo = 10.0.pow(digits.toDouble()).toInt()
    val otp = binary % modulo
    return otp.toString().padStart(digits, '0')
  }

  fun remainingSeconds(
    timeMillis: Long = System.currentTimeMillis(),
    periodSeconds: Int = 30,
  ): Int {
    val safePeriod = periodSeconds.coerceAtLeast(1)
    val epochSeconds = timeMillis / 1000L
    val elapsed = (epochSeconds % safePeriod).toInt()
    return safePeriod - elapsed
  }

  fun progressFraction(
    timeMillis: Long = System.currentTimeMillis(),
    periodSeconds: Int = 30,
  ): Float {
    val safePeriod = periodSeconds.coerceAtLeast(1)
    val periodMillis = safePeriod * 1000L
    val elapsedMillis = timeMillis % periodMillis
    return (1f - (elapsedMillis.toFloat() / periodMillis.toFloat())).coerceIn(0f, 1f)
  }

  fun formatCode(code: String): String {
    return when (code.length) {
      6 -> "${code.substring(0, 3)} ${code.substring(3, 6)}"
      8 -> "${code.substring(0, 4)} ${code.substring(4, 8)}"
      7 -> "${code.substring(0, 3)} ${code.substring(3, 7)}"
      else -> code
    }
  }
}
