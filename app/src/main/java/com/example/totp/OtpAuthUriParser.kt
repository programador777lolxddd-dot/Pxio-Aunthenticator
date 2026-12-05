package com.example.totp

import android.net.Uri
import java.net.URLDecoder
import java.net.URLEncoder

data class ParsedOtpAuth(
  val issuer: String,
  val accountName: String,
  val secret: String,
  val algorithm: TotpAlgorithm,
  val digits: Int,
  val period: Int,
)

sealed interface OtpAuthParseResult {
  data class Success(val data: ParsedOtpAuth) : OtpAuthParseResult
  data class Error(val message: String) : OtpAuthParseResult
}

object OtpAuthUriParser {

  fun parse(rawUri: String): OtpAuthParseResult {
    val trimmed = rawUri.trim()
    if (trimmed.isEmpty()) {
      return OtpAuthParseResult.Error("El código URI está vacío.")
    }
    if (trimmed.startsWith("otpauth-migration://", ignoreCase = true)) {
      return OtpAuthParseResult.Error(
        "Los códigos de migración por lotes de Google Authenticator aún no son compatibles; exporta cada cuenta individualmente o ingresa la clave."
      )
    }

    val uri = runCatching { Uri.parse(trimmed) }.getOrNull()
      ?: return OtpAuthParseResult.Error("Formato de URI inválido.")

    if (!uri.scheme.equals("otpauth", ignoreCase = true)) {
      return OtpAuthParseResult.Error("El código QR no corresponde a un token TOTP (otpauth://).")
    }

    if (!uri.host.equals("totp", ignoreCase = true)) {
      return OtpAuthParseResult.Error("Solo se admiten cuentas TOTP basadas en tiempo.")
    }

    val secretRaw = uri.getQueryParameter("secret")
    if (secretRaw.isNullOrBlank() || !Base32Codec.isValid(secretRaw)) {
      return OtpAuthParseResult.Error("La clave secreta Base32 no es válida o falta.")
    }
    val secret = Base32Codec.normalize(secretRaw)

    val rawPath = uri.encodedPath?.removePrefix("/") ?: ""
    val decodedLabel = runCatching { URLDecoder.decode(rawPath, "UTF-8") }.getOrDefault(rawPath)

    val labelParts = decodedLabel.split(":", limit = 2)
    val labelIssuer = if (labelParts.size == 2) labelParts[0].trim() else ""
    val accountName =
      if (labelParts.size == 2) labelParts[1].trim() else decodedLabel.trim()

    val paramIssuer = uri.getQueryParameter("issuer")?.trim().orEmpty()
    val resolvedIssuer = paramIssuer.ifBlank { labelIssuer }.ifBlank { "Servicio" }
    val resolvedAccount = accountName.ifBlank { "Cuenta" }

    val algorithm = TotpAlgorithm.fromString(uri.getQueryParameter("algorithm"))
    val digits = uri.getQueryParameter("digits")?.toIntOrNull()?.takeIf { it in 6..8 } ?: 6
    val period = uri.getQueryParameter("period")?.toIntOrNull()?.takeIf { it in 10..120 } ?: 30

    return OtpAuthParseResult.Success(
      ParsedOtpAuth(
        issuer = resolvedIssuer,
        accountName = resolvedAccount,
        secret = secret,
        algorithm = algorithm,
        digits = digits,
        period = period,
      )
    )
  }

  fun buildUri(
    issuer: String,
    accountName: String,
    secret: String,
    algorithm: TotpAlgorithm,
    digits: Int,
    period: Int,
  ): String {
    val cleanIssuer = issuer.trim().ifBlank { "Servicio" }
    val cleanAccount = accountName.trim().ifBlank { "Cuenta" }
    val encodedLabel = "${urlEncode(cleanIssuer)}:${urlEncode(cleanAccount)}"
    val encodedIssuer = urlEncode(cleanIssuer)
    val cleanSecret = Base32Codec.normalize(secret)
    return "otpauth://totp/$encodedLabel?secret=$cleanSecret&issuer=$encodedIssuer&algorithm=${algorithm.uriParam}&digits=$digits&period=$period"
  }

  private fun urlEncode(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
