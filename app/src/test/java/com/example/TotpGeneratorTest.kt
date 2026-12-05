package com.example

import com.example.totp.Base32Codec
import com.example.totp.TotpAlgorithm
import com.example.totp.TotpGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpGeneratorTest {

  // RFC 6238 Appendix B test secret: "12345678901234567890" -> Base32: GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ
  private val rfcSecretSha1 = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"

  @Test
  fun base32ValidationWorks() {
    assertTrue(Base32Codec.isValid("JBSWY3DPEHPK3PXP"))
    assertTrue(Base32Codec.isValid("jbsw y3dp-ehpk 3pxp"))
    assertFalse(Base32Codec.isValid(""))
    assertFalse(Base32Codec.isValid("INVALID_CHAR_189"))
  }

  @Test
  fun rfc6238Sha1VectorAt59SecondsMatches() {
    val code = TotpGenerator.generateCode(
      secret = rfcSecretSha1,
      timeMillis = 59_000L,
      periodSeconds = 30,
      digits = 8,
      algorithm = TotpAlgorithm.SHA1,
    )
    assertEquals("94287082", code)
  }

  @Test
  fun rfc6238Sha1VectorAt1111111109SecondsMatches() {
    val code = TotpGenerator.generateCode(
      secret = rfcSecretSha1,
      timeMillis = 1_111_111_109_000L,
      periodSeconds = 30,
      digits = 8,
      algorithm = TotpAlgorithm.SHA1,
    )
    assertEquals("07081804", code)
  }

  @Test
  fun formatCodeSplitsSixAndEightDigits() {
    assertEquals("482 917", TotpGenerator.formatCode("482917"))
    assertEquals("4829 1730", TotpGenerator.formatCode("48291730"))
  }

  @Test
  fun remainingSecondsAlwaysWithinPeriod() {
    assertEquals(30, TotpGenerator.remainingSeconds(0L, 30))
    assertEquals(1, TotpGenerator.remainingSeconds(29_500L, 30))
    assertEquals(30, TotpGenerator.remainingSeconds(30_000L, 30))
  }
}
