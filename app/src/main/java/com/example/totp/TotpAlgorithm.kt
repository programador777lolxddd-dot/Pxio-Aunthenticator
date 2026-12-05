package com.example.totp

import kotlinx.serialization.Serializable

@Serializable
enum class TotpAlgorithm(
  val label: String,
  val hmacName: String,
  val uriParam: String,
) {
  SHA1(label = "SHA-1", hmacName = "HmacSHA1", uriParam = "SHA1"),
  SHA256(label = "SHA-256", hmacName = "HmacSHA256", uriParam = "SHA256"),
  SHA512(label = "SHA-512", hmacName = "HmacSHA512", uriParam = "SHA512");

  companion object {
    fun fromString(value: String?): TotpAlgorithm {
      if (value.isNullOrBlank()) return SHA1
      val normalized = value.trim().uppercase().replace("-", "")
      return entries.firstOrNull { it.uriParam == normalized } ?: SHA1
    }
  }
}
